package com.graveyard.core.data.repository

import com.graveyard.core.data.auth.AuthSession
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.auth.AuthUser
import com.graveyard.core.data.auth.LoginTrace
import com.graveyard.core.data.crypto.YingdiSignProfile
import com.graveyard.core.data.local.preferences.UserSettings
import com.graveyard.core.data.mapper.toReadHistoryEntry
import com.graveyard.core.data.mapper.toUserInfo
import com.graveyard.core.data.network.YingdiApiExecutor
import com.graveyard.core.data.network.model.DailyTaskInfoResponse
import com.graveyard.core.data.network.model.FollowListResponse
import com.graveyard.core.data.network.model.ReadRecordListResponse
import com.graveyard.core.data.network.model.UserDetailResponse
import com.graveyard.core.data.network.model.UserInfoResponse
import com.graveyard.core.data.network.networkData.YingdiAuthRemoteData
import com.graveyard.core.data.network.sign.YingdiSignedForm
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.data.result.toDataException
import com.graveyard.core.model.user.DailyTask
import com.graveyard.core.model.user.DailyTaskKind
import com.graveyard.core.model.user.FollowList
import com.graveyard.core.model.user.FollowRelationType
import com.graveyard.core.model.user.FollowUser
import com.graveyard.core.model.user.ReadRecord
import com.graveyard.core.model.user.ReadRecordAuthor
import com.graveyard.core.model.user.ReadRecordPost
import com.graveyard.core.model.user.RelationshipAction
import com.graveyard.core.model.user.UserInfo
import com.graveyard.core.utils.logging.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal class DefaultAuthRepository(
    private val remote: YingdiAuthRemoteData,
    private val requests: YingdiApiExecutor,
    private val settings: UserSettings,
    private val scope: CoroutineScope,
) : AuthRepository {
    private val mutableState = MutableStateFlow<AuthState>(AuthState.Restoring)
    override val state = mutableState.asStateFlow()

    init {
        scope.launch {
            try {
                val restored = settings.session.first()
                mutableState.value = restored.toAuthState()
                if (restored != null) {
                    scope.launch {
                        refreshCurrentUser()
                        syncRecentReadRecords(restored.userId)
                    }
                }
                settings.session.collect { mutableState.value = it.toAuthState() }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                mutableState.value = AuthState.Guest
                Logger.e("AuthRepository", "读取本地会话失败", exception)
            }
        }
    }

    override suspend fun loginWithPhone(countryCode: String, phone: String, password: String): DataResult<Unit> =
        login(countryCode.trim().removePrefix("+") + "_" + phone.trim(), password)

    override suspend fun loginWithAccount(account: String, password: String): DataResult<Unit> =
        login(account.trim(), password)

    private suspend fun login(username: String, password: String): DataResult<Unit> = dataResult {
        val trace = currentCoroutineContext()[LoginTrace]
        trace?.stage("repository_entered")
        val response = remote.login(username, password)
        if (response.loginToken.isBlank() || response.refreshToken.isBlank() || response.userID <= 0L) {
            throw DataException(DataError.Parsing)
        }
        val session = AuthSession(response.loginToken, response.refreshToken, response.userID)
        trace?.stage("session_saving")
        settings.saveSession(session)
        trace?.stage("session_saved")
        mutableState.value = session.toAuthState()
        trace?.stage("auth_published")
        scope.launch {
            refreshCurrentUser()
            syncRecentReadRecords(session.userId)
        }
    }

    override suspend fun logout(): DataResult<Unit> = dataResult {
        settings.clearSession()
        mutableState.value = AuthState.Guest
    }

    override suspend fun refreshCurrentUser(): DataResult<AuthUser> = dataResult {
        val session = settings.session.first()
            ?: throw DataException(DataError.Business(null, "请先登录"))
        val response = requests.post<UserDetailResponse>(
            "/mweb/user/info",
            YingdiSignedForm.of(profile = YingdiSignProfile.Mweb),
        )
        val currentSession = settings.session.first()
        if (currentSession == null || currentSession.userId != session.userId || response.userId != session.userId) {
            throw DataException(DataError.Parsing)
        }
        val user = AuthUser(
            userId = response.userId,
            nickname = response.nickname,
            avatar = response.avatar,
            backgroundImage = response.backgroundImage,
            personalRemark = response.personalRemark,
            creditsScore = response.creditsScore,
            fireCoin = response.fireCoin,
            postTotal = response.postTotal,
            follower = response.follower,
            following = response.following,
            likeTotal = response.likeTotal,
            ipHome = response.ipHome,
        )
        settings.saveUserProfile(user)
        user
    }

    override suspend fun getDailyTasks(): DataResult<List<DailyTask>> = dataResult {
        val session = settings.session.first()
            ?: throw DataException(DataError.Business(null, "请先登录"))
        // 每日任务走 PC 签名；默认 profile 即 Pc，token 与过期刷新由 YingdiApiExecutor 处理。
        val response = requests.post<DailyTaskInfoResponse>("/web/user/center-info", YingdiSignedForm.of())
        // 请求期间登出或换号时丢弃结果，避免把上一个账号的任务显示给当前账号。
        if (settings.session.first()?.userId != session.userId) throw DataException(DataError.Parsing)
        response.taskInfo
            .filter { it.id > 0 }
            .sortedBy { it.id }
            .map { task ->
                DailyTask(
                    id = task.id,
                    kind = DailyTaskKind.fromId(task.id),
                    // 「收益-每日任务（每日签到）」→「每日签到」；没有括号时保留原文。
                    title = task.title.substringAfter('（').substringBefore('）').trim(),
                    credits = task.credits,
                    campfire = task.campfire,
                    completed = task.completed,
                )
            }
    }

    override suspend fun getReadRecordPage(
        userId: Long,
        page: Int,
        size: Int,
    ): DataResult<List<ReadRecord>> = dataResult {
        val response = requests.post<ReadRecordListResponse>(
            "/web/user/read-record-list",
            YingdiSignedForm.of(
                "page" to page.toString(),
                "size" to size.toString(),
                "user_id" to userId.toString(),
            ),
            expectedArrayField = "data",
            allowNullArray = true,
        )
        response.data.orEmpty().map { record ->
            val author = record.author
            val post = record.post
            ReadRecord(
                author = ReadRecordAuthor(
                    userId = author.userId,
                    nickname = author.nickname,
                    avatar = author.avatar,
                    creditsScore = author.creditsScore,
                    badges = author.inUseMedals.badges,
                    avatarBorder = author.inUseMedals.border,
                    nameColor = author.inUseMedals.nameColor,
                ),
                post = ReadRecordPost(
                    id = post.id,
                    type = post.type,
                    title = post.title,
                    summary = post.simpleContent,
                    cover = post.cover,
                    images = post.imgs,
                    videoUrl = post.videoUrl,
                    url = post.url,
                    replyCount = post.replyNum,
                    likeCount = post.likeNum,
                    publishedAt = post.showTime,
                ),
                readAt = record.createdAt,
            )
        }
    }

    private suspend fun syncRecentReadRecords(userId: Long) {
        when (val result = getReadRecordPage(userId, page = 1, size = READ_RECORD_SYNC_PAGE_SIZE)) {
            is DataResult.Success -> {
                settings.mergeReadHistory(result.data.map(ReadRecord::toReadHistoryEntry))
            }
            is DataResult.Failure -> Unit
        }
    }

    override suspend fun getUserInfo(targetUserId: Long, userId: Long): DataResult<UserInfo> = dataResult {
        checkAccount(userId)
        // user-info 返回平铺对象，不设置 expectedArrayField。
        val response = requests.post<UserInfoResponse>(
            "/web/user/user-info",
            YingdiSignedForm.of("user_id" to targetUserId.toString()),
            expectedUserId = userId,
        )
        checkAccount(userId)
        response.toUserInfo()
    }

    override suspend fun getFollowList(
        userId: Long,
        relationType: FollowRelationType,
        page: Int,
        size: Int,
    ): DataResult<FollowList> = dataResult {
        val relationValue = when (relationType) {
            FollowRelationType.Following -> "following"
            FollowRelationType.Follower -> "follower"
        }
        val response = requests.post<FollowListResponse>(
            "/web/user/follow-list",
            YingdiSignedForm.of(
                "user_id" to userId.toString(),
                "relation_type" to relationValue,
                "page" to page.toString(),
                "size" to size.toString(),
            ),
            expectedArrayField = "list",
            allowNullArray = true,
        )
        FollowList(
            total = response.total,
            users = response.list.orEmpty().map { user ->
                FollowUser(
                    userId = user.userId,
                    nickname = user.nickname,
                    avatar = user.avatar,
                    creditsScore = user.creditsScore,
                    badges = user.inUseMedals.badges,
                    avatarBorder = user.inUseMedals.border,
                    nameColor = user.inUseMedals.nameColor,
                    mutualFollow = user.mutualFollow,
                )
            },
        )
    }

    override suspend fun operateRelationship(
        targetUserId: Long,
        action: RelationshipAction,
        userId: Long,
    ): DataResult<Unit> = dataResult {
        checkAccount(userId)
        val actionValue = when (action) {
            RelationshipAction.Follow -> "follow"
            RelationshipAction.Unfollow -> "unfollow"
            RelationshipAction.Block -> "block"
            RelationshipAction.Unblock -> "unblock"
        }
        requests.postNoContent(
            "/web/user/operate-relationship",
            YingdiSignedForm.of(
                "target_user_id" to targetUserId.toString(),
                "action" to actionValue,
            ),
            expectedUserId = userId,
        )
        checkAccount(userId)
        if (action == RelationshipAction.Follow || action == RelationshipAction.Unfollow) scope.launch {
            if ((state.value as? AuthState.Authenticated)?.userId == userId) {
                refreshCurrentUser()
            }
        }
        Unit
    }

    private suspend fun checkAccount(userId: Long) {
        currentCoroutineContext().ensureActive()
        if ((state.value as? AuthState.Authenticated)?.userId != userId) {
            throw CancellationException("Relationship account changed")
        }
    }

    private fun AuthSession?.toAuthState(): AuthState =
        if (this == null) AuthState.Guest else AuthState.Authenticated(userId, user)

    private companion object {
        const val READ_RECORD_SYNC_PAGE_SIZE = 10
    }

    private suspend fun <T> dataResult(block: suspend () -> T): DataResult<T> = try {
        DataResult.Success(block())
    } catch (exception: CancellationException) {
        currentCoroutineContext()[LoginTrace]?.warning(
            "repository_cancelled",
            "exception=${exception::class.simpleName} cause=${exception.cause?.let { it::class.simpleName }}",
        )
        throw exception
    } catch (exception: Exception) {
        currentCoroutineContext()[LoginTrace]?.warning(
            "repository_exception",
            "exception=${exception::class.simpleName} cause=${exception.cause?.let { it::class.simpleName }}",
        )
        DataResult.Failure(exception.toDataException().error)
    }
}
