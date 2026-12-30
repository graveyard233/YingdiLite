package com.graveyard.core.data.post

import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.repository.ArticleContent
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.CommunityPostResult
import com.graveyard.core.data.repository.CommunityRepository
import com.graveyard.core.data.repository.NewsRepository
import com.graveyard.core.data.repository.PostInteractionWriter
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.data.result.isSessionExpired
import com.graveyard.core.data.result.requiresLogin
import com.graveyard.core.model.community.CommunityPostDetail
import com.graveyard.core.model.post.PostVote
import com.graveyard.core.model.post.PostVoteCooldownMillis
import com.graveyard.core.model.post.PostViewer
import com.graveyard.core.model.post.hateDelta
import com.graveyard.core.model.post.likeDelta
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.qualifier.Qualifier
import org.koin.core.qualifier.named

/** 新闻文章和社区帖子各用一个 [PostInteractions] 实例，避免两边的帖子 ID 互相覆盖。 */
enum class PostKind {
    News, Community;

    val qualifier: Qualifier get() = named("postInteractions.$name")
}

data class PostInteractionState(
    val viewer: PostViewer? = null,
    /** 超时后保留上次确认的显示，只有对应操作需要在下次写入前回查。 */
    val isVoteSynchronized: Boolean = false,
    val isCollectSynchronized: Boolean = false,
    val likeNum: Int? = null,
    val hateNum: Int? = null,
    val isVoteBusy: Boolean = false,
    val isCollectBusy: Boolean = false,
    val isVoteCoolingDown: Boolean = false,
    /** 本地写入过点火数，列表在下一次分页刷新前用 [likeNum] 覆盖摘要里的旧值。 */
    val updateListLikeCount: Boolean = false,
) {
    val canVote: Boolean get() = !isVoteBusy && !isVoteCoolingDown
    val canCollect: Boolean get() = !isCollectBusy
    internal val hasPendingInteraction: Boolean get() = isVoteBusy || isCollectBusy

    internal fun canStart(intent: PostInteractionIntent?): Boolean = when (intent) {
        is PostInteractionIntent.SetVote -> canVote
        is PostInteractionIntent.SetCollected -> canCollect
        null -> !hasPendingInteraction && (!isVoteSynchronized || !isCollectSynchronized)
    }

    // 仅全量同步同时占用两个操作。单项请求结束时保留另一项的进行中状态。
    internal fun withBusy(intent: PostInteractionIntent?, busy: Boolean): PostInteractionState = when (intent) {
        is PostInteractionIntent.SetVote -> copy(isVoteBusy = busy)
        is PostInteractionIntent.SetCollected -> copy(isCollectBusy = busy)
        null -> copy(isVoteBusy = busy, isCollectBusy = busy)
    }
}

/** 目标状态，而不是一次点击：登录续接后按新账号的真实状态比较。 */
sealed interface PostInteractionIntent {
    val postId: Long

    data class SetVote(override val postId: Long, val vote: PostVote) : PostInteractionIntent
    data class SetCollected(override val postId: Long, val collected: Boolean) : PostInteractionIntent
}

sealed interface PostInteractionFeedback {
    data class AlreadyVoted(val vote: PostVote) : PostInteractionFeedback
    data class LoginRequired(val intent: PostInteractionIntent) : PostInteractionFeedback
    data object SyncFailed : PostInteractionFeedback
    data class WriteFailed(val error: DataError) : PostInteractionFeedback
}

/** 详情页里与互动相关的部分。[viewer] 必须已与请求使用的登录账号核对过。 */
data class PostInteractionSnapshot(
    val viewer: PostViewer?,
    val likeNum: Int?,
    val hateNum: Int? = null,
)

fun ArticleContent.interactionSnapshot() = PostInteractionSnapshot(
    viewer = viewer?.viewer,
    likeNum = likeNum.toIntOrNull(),
    hateNum = hateNum.toIntOrNull(),
)

fun CommunityPostDetail.interactionSnapshot() = PostInteractionSnapshot(viewer = viewer, likeNum = likeNum)

/** 重新读取一次详情，用于写入前确认服务端状态。 */
internal fun interface PostInteractionReader {
    suspend fun read(postId: Long): DataResult<PostInteractionSnapshot>
}

internal fun newsPostReader(news: NewsRepository) = PostInteractionReader { postId ->
    when (val result = news.getArticleContent(postId)) {
        is DataResult.Success -> DataResult.Success(result.data.interactionSnapshot())
        is DataResult.Failure -> result
    }
}

internal fun communityPostReader(community: CommunityRepository) = PostInteractionReader { postId ->
    when (val result = community.getPostDetail(postId)) {
        is CommunityPostResult.Content -> DataResult.Success(result.post.interactionSnapshot())
        is CommunityPostResult.Failure -> DataResult.Failure(result.error)
        is CommunityPostResult.Unavailable -> DataResult.Failure(DataError.Parsing)
    }
}

/**
 * 在主线程调用。按账号和帖子 ID 共享已确认的点火、点踩、收藏状态，
 * 同一帖子从不同入口打开时共用写入保护和冷却。
 */
class PostInteractions internal constructor(
    private val reader: PostInteractionReader,
    private val writer: PostInteractionWriter,
    private val auth: AuthRepository,
) {
    private data class Account(
        val userId: Long? = null,
        val identity: Any = Any(),
        val previousIdentity: Any? = null,
        val posts: Map<Long, PostInteractionState> = emptyMap(),
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val account = MutableStateFlow(Account())
    private val visiblePosts = combine(auth.state, account) { authState, snapshot ->
        val userId = (authState as? AuthState.Authenticated)?.userId
        snapshot.posts.takeIf { userId != null && userId == snapshot.userId }.orEmpty()
    }

    /** 帖子 ID 到本地确认的点火数，只包含写入过、且列表尚未重新加载的帖子。 */
    val listLikeCounts: Flow<Map<Long, Int>> = visiblePosts.map { states ->
        buildMap {
            for ((postId, state) in states) {
                val likeNum = state.likeNum ?: continue
                if (state.updateListLikeCount && state.viewer != null) put(postId, likeNum)
            }
        }
    }.distinctUntilChanged()

    init {
        scope.launch {
            auth.state.map { (it as? AuthState.Authenticated)?.userId }.distinctUntilChanged().collect {
                updateAccount()
            }
        }
    }

    fun close() = scope.cancel()

    fun observe(postId: Long): Flow<PostInteractionState> =
        visiblePosts.map { it[postId] ?: PostInteractionState() }.distinctUntilChanged()

    fun isGuest(): Boolean = auth.state.value == AuthState.Guest

    fun isCurrentUser(userId: Long): Boolean = (auth.state.value as? AuthState.Authenticated)?.userId == userId

    fun canSubmit(postId: Long, userId: Long, intent: PostInteractionIntent? = null): Boolean =
        updateAccount().canSubmit(postId, userId, intent)

    private fun Account.canSubmit(postId: Long, userId: Long, intent: PostInteractionIntent?): Boolean =
        this.userId == userId && (intent == null || intent.postId == postId) &&
            (posts[postId] ?: PostInteractionState()).canStart(intent)

    /** 列表分页重新从服务端取到该帖子后，返回的计数比本地覆盖更新。 */
    fun discardListLikeCount(postId: Long) {
        if (account.value.posts[postId]?.updateListLikeCount != true) return
        updatePost(postId) { it.copy(updateListLikeCount = false) }
    }

    /**
     * 页面加载详情时顺带提供本人状态。请求期间若其他入口写入过该帖子，
     * 较早发出的响应不能覆盖已确认的状态。
     */
    suspend fun <T> load(postId: Long, fetch: suspend () -> T, snapshotOf: (T) -> PostInteractionSnapshot?): T {
        val start = updateAccount()
        val before = start.posts[postId]
        val result = fetch()
        val snapshot = snapshotOf(result)
        val now = updateAccount()
        if (snapshot?.viewer != null && snapshot.viewer.userId == start.userId && isCurrent(start) &&
            before === now.posts[postId] && before?.hasPendingInteraction != true) {
            applyRead(snapshot, postId)
        }
        return result
    }

    /** [intent] 为 null 时只同步状态；已同步则不发请求。 */
    suspend fun interact(
        postId: Long,
        userId: Long,
        intent: PostInteractionIntent? = null,
        canWrite: () -> Boolean = { true },
    ): PostInteractionFeedback? {
        val start = updateAccount()
        if (!start.canSubmit(postId, userId, intent)) return null
        val initial = stateFor(postId)
        val needsRead = when (intent) {
            // 同向点击先静默回查，回查后仍同向才提示。
            is PostInteractionIntent.SetVote ->
                !initial.isVoteSynchronized || initial.viewer?.interaction?.vote == intent.vote
            is PostInteractionIntent.SetCollected -> !initial.isCollectSynchronized
            null -> true
        }

        updatePost(postId) { it.withBusy(intent, true) }
        var writeUnconfirmed = false
        try {
            if (needsRead) {
                when (val synced = readInteraction(postId, start)) {
                    is DataResult.Failure -> return loginFeedback(synced.error, intent, start)
                        ?: PostInteractionFeedback.SyncFailed.takeIf { isCurrent(start) }
                    is DataResult.Success -> {
                        if (!isCurrent(start)) return null
                        applyRead(synced.data, postId, intent)
                    }
                }
            }
            if (intent == null || !isCurrent(start) || !canWrite()) return null
            val current = stateFor(postId).viewer?.interaction ?: return PostInteractionFeedback.SyncFailed

            when (intent) {
                is PostInteractionIntent.SetVote -> if (current.vote == intent.vote) {
                    return PostInteractionFeedback.AlreadyVoted(intent.vote)
                }
                is PostInteractionIntent.SetCollected -> if (current.collected == intent.collected) return null
            }

            writeUnconfirmed = true
            val result = when (intent) {
                is PostInteractionIntent.SetVote -> {
                    startVoteCooldown(postId, start)
                    writer.setVote(postId, intent.vote, userId)
                }
                is PostInteractionIntent.SetCollected -> writer.toggleCollection(postId, userId)
            }
            if (result is DataResult.Failure) return loginFeedback(result.error, intent, start)
                ?: PostInteractionFeedback.WriteFailed(result.error).takeIf { isCurrent(start) }
            if (!isCurrent(start)) return null

            updatePost(postId) { latest ->
                // 网络请求期间另一项可能已提交，始终在最新的本人状态上合并。
                val viewer = checkNotNull(latest.viewer)
                when (intent) {
                    is PostInteractionIntent.SetVote -> latest.copy(
                        viewer = viewer.copy(interaction = viewer.interaction.copy(vote = intent.vote)),
                        likeNum = latest.likeNum?.plusCount(intent.vote.likeDelta(current.vote)),
                        hateNum = latest.hateNum?.plusCount(intent.vote.hateDelta(current.vote)),
                        updateListLikeCount = true,
                    )
                    is PostInteractionIntent.SetCollected -> latest.copy(
                        viewer = viewer.copy(interaction = viewer.interaction.copy(collected = intent.collected)),
                    )
                }
            }
            writeUnconfirmed = false
            return null
        } finally {
            if (isCurrent(start)) updatePost(postId) { latest ->
                // 超时或取消前服务端可能已经写入。
                val released = latest.withBusy(intent, false)
                when {
                    !writeUnconfirmed -> released
                    intent is PostInteractionIntent.SetVote -> released.copy(isVoteSynchronized = false)
                    else -> released.copy(isCollectSynchronized = false)
                }
            }
        }
    }

    private fun applyRead(snapshot: PostInteractionSnapshot, postId: Long, intent: PostInteractionIntent? = null) {
        val viewer = snapshot.viewer ?: return
        updatePost(postId) { current ->
            // 首次读取和全量同步可接收两项。单项回查须保留另一项的并发写入及同步状态。
            val previous = current.viewer?.interaction
            val readVote = previous == null || intent !is PostInteractionIntent.SetCollected
            val readCollect = previous == null || intent !is PostInteractionIntent.SetVote
            val merged = when {
                previous == null || intent == null -> viewer.interaction
                intent is PostInteractionIntent.SetVote -> previous.copy(vote = viewer.interaction.vote)
                else -> previous.copy(collected = viewer.interaction.collected)
            }
            current.copy(
                viewer = viewer.copy(interaction = merged),
                likeNum = if (readVote) snapshot.likeNum else current.likeNum,
                hateNum = if (readVote) snapshot.hateNum else current.hateNum,
                isVoteSynchronized = readVote || current.isVoteSynchronized,
                isCollectSynchronized = readCollect || current.isCollectSynchronized,
                updateListLikeCount = current.updateListLikeCount ||
                    (previous != null && previous.vote != merged.vote),
            )
        }
    }

    private suspend fun readInteraction(postId: Long, start: Account): DataResult<PostInteractionSnapshot> {
        val first = reader.read(postId)
        if (first is DataResult.Failure) return first
        if (first is DataResult.Success && first.data.viewer?.userId == start.userId) return first
        if (!isCurrent(start)) return DataResult.Failure(DataError.Parsing)
        // Cookie 过期时 SSR 会静默返回游客页，不带登录错误。
        val validation = auth.refreshCurrentUser()
        if (validation is DataResult.Failure) return validation
        if (!isCurrent(start)) return DataResult.Failure(DataError.Parsing)
        return when (val retry = reader.read(postId)) {
            is DataResult.Failure -> retry
            is DataResult.Success -> retry.takeIf { it.data.viewer?.userId == start.userId }
                ?: DataResult.Failure(DataError.Parsing)
        }
    }

    private suspend fun loginFeedback(
        error: DataError,
        intent: PostInteractionIntent?,
        start: Account,
    ): PostInteractionFeedback.LoginRequired? {
        if (intent == null || !error.requiresLogin()) return null
        if (error.isSessionExpired()) {
            withTimeoutOrNull(1_000L) {
                auth.state.first { (it as? AuthState.Authenticated)?.userId != start.userId }
            }
        }
        val current = updateAccount()
        return PostInteractionFeedback.LoginRequired(intent)
            .takeIf { isGuest() && current.previousIdentity === start.identity }
    }

    private fun startVoteCooldown(postId: Long, start: Account) {
        updatePost(postId) { it.copy(isVoteCoolingDown = true) }
        scope.launch {
            delay(PostVoteCooldownMillis.toLong())
            if (isCurrent(start)) updatePost(postId) { it.copy(isVoteCoolingDown = false) }
        }
    }

    private fun updateAccount(): Account {
        val userId = (auth.state.value as? AuthState.Authenticated)?.userId
        val previous = account.value
        if (userId == previous.userId) return previous
        return Account(userId, previousIdentity = previous.identity).also { account.value = it }
    }

    private fun isCurrent(start: Account): Boolean = updateAccount().identity === start.identity

    private fun stateFor(postId: Long): PostInteractionState =
        account.value.posts[postId] ?: PostInteractionState()

    private fun updatePost(postId: Long, change: (PostInteractionState) -> PostInteractionState) {
        val current = account.value
        account.value = current.copy(posts = current.posts + (postId to change(stateFor(postId))))
    }
}

private fun Int.plusCount(delta: Int): Int = (toLong() + delta).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
