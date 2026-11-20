package com.graveyard.core.data.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.graveyard.core.data.auth.AuthSession
import com.graveyard.core.data.auth.AuthUser
import com.graveyard.core.data.repository.LocalBlocklistSnapshot
import com.graveyard.core.data.repository.LocalBlocklistState
import com.graveyard.core.model.news.TagInfo
import com.graveyard.core.model.user.LocalBlockedUser
import com.graveyard.core.utils.logging.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

internal class DefaultUserSettings(
    private val dataStore: DataStore<Preferences>,
    private val json: Json,
    private val scope: CoroutineScope,
) : UserSettings {

    // 整份偏好的最近一次快照；null 表示磁盘值尚未加载完成，同步读取此时回退默认值。
    private val cached = MutableStateFlow<Preferences?>(null)
    private val cachedTags = MutableStateFlow<TagSettingsSnapshot?>(null)
    private val writeMutex = Mutex()
    private val localBlocklistRetry = MutableStateFlow(0L)

    init {
        scope.launch {
            // 兜底：读盘异常（路径/权限/未知损坏）不能让后台协程带着未捕获异常杀掉进程；
            // 此时缓存保持 null，所有同步 get 继续回退默认值。
            try {
                dataStore.data.collect { cached.value = it }
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                Logger.e(TAG, "预热用户设置失败，同步读取将回退默认值", t)
            }
        }
    }

    override val language: Flow<String> =
        dataStore.data.map { preferences -> preferences[LANGUAGE_KEY] ?: DEFAULT_LANGUAGE }
            .distinctUntilChanged()

    override fun getLanguage(): String =
        cached.value?.get(LANGUAGE_KEY) ?: DEFAULT_LANGUAGE

    override suspend fun setLanguage(value: String) {
        writeMutex.withLock {
            cached.value = dataStore.edit { preferences ->
                preferences[LANGUAGE_KEY] = value
            }
        }
    }

    override val session: Flow<AuthSession?> = dataStore.data.map { preferences ->
        val loginToken = preferences[LOGIN_TOKEN_KEY]
        val refreshToken = preferences[REFRESH_TOKEN_KEY]
        val userId = preferences[USER_ID_KEY]
        if (loginToken.isNullOrBlank() || refreshToken.isNullOrBlank() || userId == null) {
            null
        } else {
            AuthSession(loginToken, refreshToken, userId, preferences.getJsonOrNull(USER_PROFILE_KEY, json))
        }
    }.distinctUntilChanged()

    override suspend fun saveSession(session: AuthSession) {
        writeMutex.withLock {
            cached.value = dataStore.edit { preferences ->
                preferences[LOGIN_TOKEN_KEY] = session.loginToken
                preferences[REFRESH_TOKEN_KEY] = session.refreshToken
                preferences[USER_ID_KEY] = session.userId
                if (session.user == null) preferences.remove(USER_PROFILE_KEY)
                else preferences.setJson(USER_PROFILE_KEY, session.user, json)
            }
        }
    }

    override suspend fun updateLoginToken(loginToken: String) {
        writeMutex.withLock {
            cached.value = dataStore.edit { it[LOGIN_TOKEN_KEY] = loginToken }
        }
    }

    override suspend fun saveUserProfile(user: AuthUser) {
        writeMutex.withLock {
            cached.value = dataStore.edit { it.setJson(USER_PROFILE_KEY, user, json) }
        }
    }

    override suspend fun clearSession() {
        writeMutex.withLock {
            cached.value = dataStore.edit { preferences ->
                preferences.remove(LOGIN_TOKEN_KEY)
                preferences.remove(REFRESH_TOKEN_KEY)
                preferences.remove(USER_ID_KEY)
                preferences.remove(USER_PROFILE_KEY)
            }
        }
    }

    override val readPostIds: Flow<List<String>> = dataStore.data
        .distinctUntilChangedBy { it[READ_POST_IDS_KEY] }
        .map { it.readPostIds() }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    override suspend fun markPostRead(postId: String) {
        updateReadPostIds { current -> sequenceOf(postId) + current.asSequence() }
    }

    override suspend fun mergeReadPostIds(postIds: List<String>) {
        updateReadPostIds { current -> current.asSequence() + postIds.asSequence() }
    }

    private suspend fun updateReadPostIds(order: (List<String>) -> Sequence<String>) {
        writeMutex.withLock {
            dataStore.edit { preferences ->
                val current = preferences.readPostIds()
                val updated = order(current)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(MAX_READ_POST_IDS)
                    .toList()
                if (updated != current) {
                    preferences.setJson(READ_POST_IDS_KEY, updated, json)
                }
            }
        }
    }

    private fun Preferences.readPostIds(): List<String> =
        getJson(READ_POST_IDS_KEY, json, emptyList())

    private val tagResults = dataStore.data
        .map { it.storedTags() }
        // 语言等无关偏好变化不重复解码、校验或分组。
        .distinctUntilChanged()
        .map { stored ->
            Result.success(stored.decode(cachedTags.value).also(::cacheSnapshot))
        }
        .retryWhen { cause, _ ->
            if (cause is CancellationException) throw cause
            Logger.e(TAG, "读取标签设置失败，保留最近一次快照", cause)
            emit(Result.failure(cause))
            delay(1_000L)
            true
        }
        .flowOn(Dispatchers.Default)
        .shareIn(scope, SharingStarted.Eagerly, replay = 1)

    override val tagSettings: Flow<TagSettingsSnapshot> = tagResults.map { it.getOrThrow() }

    override val userTagList: Flow<List<TagInfo>> =
        tagResults.map { it.getOrNull()?.userTags ?: getUserTagList() }
            .distinctUntilChanged().flowOn(Dispatchers.Default)

    override fun getUserTagList(): List<TagInfo> = cachedTags.value?.userTags ?: DefaultTagInfos

    override val allTagList: Flow<List<TagInfo>> =
        tagResults.map { it.getOrNull()?.allTags ?: getAllTagList() }
            .distinctUntilChanged().flowOn(Dispatchers.Default)

    override fun getAllTagList(): List<TagInfo> = cachedTags.value?.allTags ?: DefaultTagInfos

    override suspend fun setUserTagList(tags: List<TagInfo>): TagSettingsSnapshot =
        writeTags(tags, replaceCatalog = false)

    override suspend fun setAllTagList(tags: List<TagInfo>): TagSettingsSnapshot =
        writeTags(tags, replaceCatalog = true)

    private suspend fun writeTags(
        tags: List<TagInfo>,
        replaceCatalog: Boolean,
    ): TagSettingsSnapshot = withContext(Dispatchers.Default) {
        requireValidTagInfos(tags)
        writeMutex.withLock {
            var committed: TagSettingsSnapshot? = null
            dataStore.edit { preferences ->
                // 在事务内读取最新订阅，避免网络请求期间的增删/排序被旧快照覆盖。
                // 包括 JSON 编解码在内的事务变换也显式放到后台。
                withContext(Dispatchers.Default) {
                    val previous = preferences.storedTags().decode(cachedTags.value)
                    val snapshot = reconcileTagSettings(
                        userTags = if (replaceCatalog) previous.userTags else tags,
                        allTags = if (replaceCatalog) tags else previous.allTags,
                        hasCachedCatalog = replaceCatalog || previous.hasCachedCatalog,
                        hasRemoteCatalog = replaceCatalog || previous.hasRemoteCatalog,
                        revision = previous.revision + 1,
                        previous = previous,
                    )
                    preferences.setJson(TAGS_USER_KEY, snapshot.userTags, json)
                    if (replaceCatalog) {
                        preferences.setJson(TAGS_ALL_KEY, snapshot.allTags, json)
                        preferences[TAGS_REMOTE_KEY] = true
                    }
                    preferences[TAGS_REVISION_KEY] = snapshot.revision
                    committed = snapshot
                }
            }
            // edit 成功落盘后才返回，失败不改变编辑器的回滚基线。
            checkNotNull(committed).also(::cacheSnapshot)
        }
    }

    private fun cacheSnapshot(snapshot: TagSettingsSnapshot) {
        cachedTags.update { previous ->
            if (previous == null || snapshot.revision >= previous.revision) snapshot else previous
        }
    }

    private fun Preferences.storedTags() = StoredTags(
        user = this[TAGS_USER_KEY],
        all = this[TAGS_ALL_KEY],
        remote = this[TAGS_REMOTE_KEY] == true,
        revision = this[TAGS_REVISION_KEY] ?: 0,
    )

    private fun StoredTags.decode(previous: TagSettingsSnapshot? = null): TagSettingsSnapshot {
        fun decodeList(raw: String?): List<TagInfo>? {
            if (raw == null) return null
            return try {
                json.decodeFromString<List<TagInfo>>(raw).takeIf { tags ->
                    isValidTagInfos(tags).also { valid ->
                        if (!valid) Logger.e(TAG, "标签偏好不合法，回退默认标签")
                    }
                }
            } catch (exception: Exception) {
                Logger.e(TAG, "标签偏好解码失败，回退默认标签", exception)
                null
            }
        }
        val userTags = decodeList(user) ?: DefaultTagInfos
        val catalog = decodeList(all)
        // 兼容旧缓存；未标记来源的默认列表仍需要自动刷新。
        val hasCache = catalog != null && (remote || catalog != DefaultTagInfos)
        return reconcileTagSettings(
            userTags = userTags,
            allTags = catalog ?: DefaultTagInfos,
            hasCachedCatalog = hasCache,
            hasRemoteCatalog = remote && catalog != null,
            revision = revision,
            previous = previous,
        )
    }

    private data class StoredTags(
        val user: String?,
        val all: String?,
        val remote: Boolean,
        val revision: Long,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    override val localBlocklistState: StateFlow<LocalBlocklistState> = localBlocklistRetry
        .flatMapLatest {
            dataStore.data
                .map { it[LOCAL_BLOCKED_USERS_KEY] }
                // 凭证、语言等无关字段变化时，不重复解析名单。
                .distinctUntilChanged()
                .map { raw ->
                    try {
                        Result.success(LocalBlocklistSnapshot(decodeLocalBlockedUsers(raw)))
                    } catch (exception: Exception) {
                        if (exception is CancellationException) throw exception
                        Logger.e(TAG, "解析本地黑名单失败，保留最近一次快照", exception)
                        Result.failure(exception)
                    }
                }
                .retryWhen { cause, _ ->
                    if (cause is CancellationException || cause !is Exception) throw cause
                    Logger.e(TAG, "读取本地黑名单失败，保留最近一次快照", cause)
                    emit(Result.failure(cause))
                    delay(1_000L)
                    true
                }
        }
        .runningFold(LocalBlocklistState()) { previous, result ->
            result.fold(
                onSuccess = { LocalBlocklistState(snapshot = it) },
                onFailure = { previous.copy(error = it) },
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(scope, SharingStarted.Eagerly, LocalBlocklistState())

    override val localBlockedUsers: Flow<List<LocalBlockedUser>> = localBlocklistState
        .map { it.snapshot?.users }
        .filterNotNull()
        .distinctUntilChanged()

    override fun retryLocalBlocklist() {
        localBlocklistRetry.update { it + 1L }
    }

    @OptIn(ExperimentalTime::class)
    override suspend fun blockUser(userId: Long, username: String, avatarUrl: String) {
        require(userId > 0L) { "A local block requires a positive user ID." }
        updateLocalBlockedUsers { users ->
            val existing = users.firstOrNull { it.userId == userId }
            val updated = LocalBlockedUser(
                userId = userId,
                username = username.ifBlank { existing?.username.orEmpty() },
                avatarUrl = avatarUrl.ifBlank { existing?.avatarUrl.orEmpty() },
                blockedAt = existing?.blockedAt ?: Clock.System.now().toEpochMilliseconds(),
            )
            if (existing == null) listOf(updated) + users
            else users.map { if (it.userId == userId) updated else it }
        }
    }

    override suspend fun unblockUser(userId: Long) {
        require(userId > 0L) { "A local unblock requires a positive user ID." }
        updateLocalBlockedUsers { users -> users.filterNot { it.userId == userId } }
    }

    private suspend fun updateLocalBlockedUsers(
        transform: (List<LocalBlockedUser>) -> List<LocalBlockedUser>,
    ) {
        withContext(Dispatchers.Default) {
            writeMutex.withLock {
                dataStore.edit { preferences ->
                    withContext(Dispatchers.Default) {
                        // 必须在事务内读取最新版本；损坏数据直接失败，不能当作空名单覆盖。
                        val previous = decodeLocalBlockedUsers(preferences[LOCAL_BLOCKED_USERS_KEY])
                        val updated = transform(previous)
                        if (updated != previous) {
                            preferences.setJson(LOCAL_BLOCKED_USERS_KEY, updated, json)
                        }
                    }
                }
            }
        }
    }

    private fun decodeLocalBlockedUsers(raw: String?): List<LocalBlockedUser> {
        if (raw == null) return emptyList()
        val users = json.decodeFromString<List<LocalBlockedUser>>(raw)
        require(users.all { it.userId > 0L && it.blockedAt >= 0L }) {
            "Stored local blocks must have positive IDs and nonnegative timestamps."
        }
        return users.distinctBy { it.userId }
    }


    private companion object {
        const val TAG = "UserSettings"
        const val DEFAULT_LANGUAGE = "zh"
        const val MAX_READ_POST_IDS = 100
        val LANGUAGE_KEY = stringPreferencesKey("language")
        val LOGIN_TOKEN_KEY = stringPreferencesKey("login_token")
        val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
        val USER_ID_KEY = longPreferencesKey("user_id")
        val USER_PROFILE_KEY = stringPreferencesKey("auth_user_profile")
        val READ_POST_IDS_KEY = stringPreferencesKey("read_post_ids")
        val LOCAL_BLOCKED_USERS_KEY = stringPreferencesKey("local_blocked_users")
        val TAGS_USER_KEY = stringPreferencesKey("tags_user_tags")
        val TAGS_ALL_KEY = stringPreferencesKey("tags_all_tags")
        val TAGS_REMOTE_KEY = booleanPreferencesKey("tags_catalog_remote")
        val TAGS_REVISION_KEY = longPreferencesKey("tags_revision")
    }
}
