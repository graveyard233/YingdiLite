package com.graveyard.feature.community.viewmodel.postDetail

import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.CommunityPostResult
import com.graveyard.core.data.repository.CommunityRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.community.CommunityPostDetail
import com.graveyard.core.model.community.CommunityPostViewer
import com.graveyard.core.model.post.PostVote
import com.graveyard.feature.community.navigation.CommunityPostAuthAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal const val CommunityPostVoteCooldownMillis = 5_000

internal data class CommunityPostInteractionState(
    val viewer: CommunityPostViewer? = null,
    /** Keep the last confirmed presentation after a failure, but re-read before another mutation. */
    val isSynchronized: Boolean = false,
    val likeNum: Int? = null,
    val isBusy: Boolean = false,
    val isVoteCoolingDown: Boolean = false,
    val updateListLikeCount: Boolean = false,
)

internal sealed interface CommunityPostInteractionFeedback {
    data class AlreadyVoted(val vote: PostVote) : CommunityPostInteractionFeedback
    data class LoginRequired(val action: CommunityPostAuthAction) : CommunityPostInteractionFeedback
    data object SyncFailed : CommunityPostInteractionFeedback
    data class WriteFailed(val error: DataError) : CommunityPostInteractionFeedback
}

/** Called on Main. Shares confirmed state and in-flight protection across entries for the same post. */
internal class CommunityPostInteractions(
    private val posts: CommunityRepository,
    private val auth: AuthRepository,
) {
    private data class Account(
        val userId: Long? = null,
        val identity: Any = Any(),
        val previousIdentity: Any? = null,
        val posts: Map<Long, CommunityPostInteractionState> = emptyMap(),
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val account = MutableStateFlow(Account())
    private val visiblePosts = combine(auth.state, account) { authState, snapshot ->
        val userId = (authState as? AuthState.Authenticated)?.userId
        snapshot.posts.takeIf { userId != null && userId == snapshot.userId }.orEmpty()
    }

    val listLikeCounts = visiblePosts.map { states ->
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

    fun observe(postId: Long) = visiblePosts.map { it[postId] ?: CommunityPostInteractionState() }
        .distinctUntilChanged()

    fun isGuest(): Boolean = auth.state.value == AuthState.Guest

    fun isCurrentUser(userId: Long): Boolean = (auth.state.value as? AuthState.Authenticated)?.userId == userId

    fun canSubmit(postId: Long, userId: Long): Boolean {
        val current = updateAccount()
        return current.userId == userId && current.posts[postId]?.isBusy != true
    }

    suspend fun loadPost(postId: Long): CommunityPostResult {
        val start = updateAccount()
        val before = start.posts[postId]
        val result = posts.getPostDetail(postId)
        val post = (result as? CommunityPostResult.Content)?.post
        val viewer = post?.viewer
        val now = updateAccount()
        // A response started before another entry wrote the post cannot replace confirmed state.
        if (post != null && viewer != null && viewer.userId == start.userId && isCurrent(start) &&
            before === now.posts[postId] && before?.isBusy != true) {
            applyRead(post, postId)
        }
        return result
    }

    suspend fun interact(
        postId: Long,
        userId: Long,
        action: CommunityPostAuthAction? = null,
        canWrite: () -> Boolean = { true },
    ): CommunityPostInteractionFeedback? {
        val start = updateAccount()
        val initial = stateFor(postId)
        if (start.userId != userId || initial.isBusy) return null
        if (action is CommunityPostAuthAction.SetVote && initial.isVoteCoolingDown) return null
        if (action == null && initial.isSynchronized) return null

        updatePost(postId) { it.copy(isBusy = true) }
        var writeUnconfirmed = false
        try {
            if (!initial.isSynchronized) {
                when (val synced = readInteraction(postId, start)) {
                    is DataResult.Failure -> return loginFeedback(synced.error, action, start)
                        ?: CommunityPostInteractionFeedback.SyncFailed.takeIf { isCurrent(start) }
                    is DataResult.Success -> {
                        if (!isCurrent(start)) return null
                        applyRead(synced.data, postId)
                    }
                }
            }
            if (action == null || !isCurrent(start) || !canWrite()) return null
            val before = stateFor(postId)
            val viewer = before.viewer ?: return CommunityPostInteractionFeedback.SyncFailed
            val current = viewer.interaction

            when (action) {
                is CommunityPostAuthAction.SetVote -> if (current.vote == action.vote) {
                    return CommunityPostInteractionFeedback.AlreadyVoted(action.vote)
                }
                is CommunityPostAuthAction.SetCollected -> if (current.collected == action.collected) return null
            }

            writeUnconfirmed = true
            val result = when (action) {
                is CommunityPostAuthAction.SetVote -> {
                    startVoteCooldown(postId, start)
                    posts.setPostVote(postId, action.vote, userId)
                }
                is CommunityPostAuthAction.SetCollected -> posts.togglePostCollection(postId, userId)
            }
            if (result is DataResult.Failure) return loginFeedback(result.error, action, start)
                ?: CommunityPostInteractionFeedback.WriteFailed(result.error).takeIf { isCurrent(start) }
            if (!isCurrent(start)) return null

            updatePost(postId) { latest ->
                when (action) {
                    is CommunityPostAuthAction.SetVote -> {
                        val delta = (if (action.vote == PostVote.Like) 1 else 0) -
                            (if (current.vote == PostVote.Like) 1 else 0)
                        latest.copy(
                            viewer = viewer.copy(interaction = current.copy(vote = action.vote)),
                            likeNum = before.likeNum?.let { (it.toLong() + delta).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt() },
                            updateListLikeCount = true,
                        )
                    }
                    is CommunityPostAuthAction.SetCollected -> latest.copy(
                        viewer = viewer.copy(interaction = current.copy(collected = action.collected)),
                    )
                }
            }
            writeUnconfirmed = false
            return null
        } finally {
            if (isCurrent(start)) updatePost(postId) {
                // The server might have applied a write before a timeout or cancellation.
                it.copy(isBusy = false, isSynchronized = it.isSynchronized && !writeUnconfirmed)
            }
        }
    }

    private fun applyRead(post: CommunityPostDetail, postId: Long) {
        updatePost(postId) { current ->
            val previousVote = current.viewer?.interaction?.vote
            val syncedVote = post.viewer?.interaction?.vote
            current.copy(
                viewer = post.viewer,
                likeNum = post.likeNum,
                isSynchronized = post.viewer != null,
                updateListLikeCount = current.updateListLikeCount ||
                    (previousVote != null && syncedVote != null && previousVote != syncedVote),
            )
        }
    }

    private suspend fun readInteraction(postId: Long, start: Account): DataResult<CommunityPostDetail> {
        suspend fun read(): DataResult<CommunityPostDetail> = when (val result = posts.getPostDetail(postId)) {
            is CommunityPostResult.Content -> DataResult.Success(result.post)
            is CommunityPostResult.Failure -> DataResult.Failure(result.error)
            is CommunityPostResult.Unavailable -> DataResult.Failure(DataError.Parsing)
        }
        val first = read()
        if (first is DataResult.Failure) return first
        if (first is DataResult.Success && first.data.viewer?.userId == start.userId) return first
        if (!isCurrent(start)) return DataResult.Failure(DataError.Parsing)
        // Expired cookies can produce a guest HTML response without an auth error.
        val validation = auth.refreshCurrentUser()
        if (validation is DataResult.Failure) return validation
        if (!isCurrent(start)) return DataResult.Failure(DataError.Parsing)
        return when (val retry = read()) {
            is DataResult.Failure -> retry
            is DataResult.Success -> retry.takeIf { it.data.viewer?.userId == start.userId }
                ?: DataResult.Failure(DataError.Parsing)
        }
    }

    private suspend fun loginFeedback(
        error: DataError,
        action: CommunityPostAuthAction?,
        start: Account,
    ): CommunityPostInteractionFeedback.LoginRequired? {
        val code = (error as? DataError.Business)?.retCode
        if (action == null || (code != "200002" && code != "200022")) return null
        if (code == "200022") {
            withTimeoutOrNull(1_000L) {
                auth.state.first { (it as? AuthState.Authenticated)?.userId != start.userId }
            }
        }
        val current = updateAccount()
        return CommunityPostInteractionFeedback.LoginRequired(action)
            .takeIf { isGuest() && current.previousIdentity === start.identity }
    }

    private fun startVoteCooldown(postId: Long, start: Account) {
        updatePost(postId) { it.copy(isVoteCoolingDown = true) }
        scope.launch {
            delay(CommunityPostVoteCooldownMillis.toLong())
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

    private fun stateFor(postId: Long): CommunityPostInteractionState =
        account.value.posts[postId] ?: CommunityPostInteractionState()

    private fun updatePost(postId: Long, change: (CommunityPostInteractionState) -> CommunityPostInteractionState) {
        val current = account.value
        account.value = current.copy(posts = current.posts + (postId to change(stateFor(postId))))
    }
}
