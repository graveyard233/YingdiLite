package com.graveyard.core.data.comment

import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentVote
import com.graveyard.core.model.comment.CommentVoteAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

internal data class CommentVoteKey(val userId: Long, val commentId: Long)

data class CommentVoteUiState(
    val vote: CommentVote,
    val likeNum: Int,
    val hateNum: Int,
    val isPending: Boolean = false,
    val cooldownUntilMillis: Long = 0L,
) {
    @OptIn(ExperimentalTime::class)
    val isCoolingDown: Boolean get() = cooldownUntilMillis > nowMillis()
}

data class CommentVoteFeedback(val id: Long, val userId: Long, val error: DataError)

/** Shared by readers of one post. Only comments that have been acted on need overrides. */
class CommentVoteCoordinator(
    private val postId: Long,
    private val scope: CoroutineScope,
    private val repository: CommentRepository,
    private val authRepository: AuthRepository,
) {
    private val mutableStates = MutableStateFlow<Map<CommentVoteKey, CommentVoteUiState>>(emptyMap())
    private val mutableFeedback = MutableStateFlow<List<CommentVoteFeedback>>(emptyList())
    val feedback = mutableFeedback.asStateFlow()
    private val requestJobs = mutableMapOf<CommentVoteKey, Job>()
    private val cooldownJobs = mutableMapOf<CommentVoteKey, Job>()
    private var feedbackId = 0L

    fun observe(userId: Long?): Flow<Map<Long, CommentVoteUiState>> =
        mutableStates.map { all ->
            if (userId == null) emptyMap() else all
                .filterKeys { it.userId == userId }
                .mapKeys { it.key.commentId }
        }

    fun acceptRemoteComments(userId: Long, comments: List<Comment>) {
        mutableStates.update { states ->
            if (states.isEmpty()) return@update states
            val updated = states.toMutableMap()
            for (comment in comments) {
                val key = CommentVoteKey(userId, comment.id)
                val before = states[key] ?: continue
                if (!before.isPending) {
                    updated[key] = comment.voteState().copy(cooldownUntilMillis = before.cooldownUntilMillis)
                }
            }
            updated
        }
    }

    fun consumeFeedback(id: Long): CommentVoteFeedback? =
        mutableFeedback.getAndUpdate { items -> items.filterNot { it.id == id } }.firstOrNull { it.id == id }

    /** Toggle a button press. Login continuations can use setVote to preserve the original intent. */
    fun vote(
        userId: Long,
        comment: Comment,
        target: CommentVote,
        onFailure: ((DataError) -> Unit)? = null,
    ) {
        if (target == CommentVote.None) return
        val current = mutableStates.value[CommentVoteKey(userId, comment.id)]?.vote ?: comment.action
        setVote(userId, comment, if (current == target) CommentVote.None else target, onFailure)
    }

    @OptIn(ExperimentalTime::class)
    fun setVote(
        userId: Long,
        comment: Comment,
        desired: CommentVote,
        onFailure: ((DataError) -> Unit)? = null,
    ) {
        if (postId <= 0L || userId <= 0L || !comment.canVote()) return
        val key = CommentVoteKey(userId, comment.id)
        val current = mutableStates.value[key] ?: comment.voteState()
        if (current.isCoolingDown || current.isPending || requestJobs[key]?.isActive == true) return
        val action = current.vote.actionTo(desired) ?: return
        mutableStates.update { it + (key to current.copy(isPending = true)) }
        // Register before starting, including when the repository completes without suspension.
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                if ((authRepository.state.value as? AuthState.Authenticated)?.userId != userId) return@launch
                val result = repository.setCommentVote(postId, comment.id, action, userId)
                currentCoroutineContext().ensureActive()
                if ((authRepository.state.value as? AuthState.Authenticated)?.userId != userId) {
                    mutableStates.update { it - key }
                    return@launch
                }
                when (result) {
                    is DataResult.Success -> {
                        val (vote, likeDelta, hateDelta) = when (action) {
                            CommentVoteAction.Like -> Triple(CommentVote.Like, 1, 0)
                            CommentVoteAction.CancelLike -> Triple(CommentVote.None, -1, 0)
                            CommentVoteAction.Dislike -> Triple(CommentVote.Dislike, 0, 1)
                            CommentVoteAction.CancelDislike -> Triple(CommentVote.None, 0, -1)
                        }
                        val deadline = nowMillis() + COOLDOWN_MILLIS
                        mutableStates.update { states ->
                            val before = states[key] ?: current
                            states + (key to before.copy(
                                vote = vote,
                                likeNum = (before.likeNum + likeDelta).coerceAtLeast(0),
                                hateNum = (before.hateNum + hateDelta).coerceAtLeast(0),
                                isPending = false,
                                cooldownUntilMillis = deadline,
                            ))
                        }
                        cooldownJobs.remove(key)?.cancel()
                        cooldownJobs[key] = scope.launch {
                            try {
                                delay(COOLDOWN_MILLIS)
                                mutableStates.update { states ->
                                    val state = states[key]
                                    if (state?.cooldownUntilMillis == deadline) {
                                        states + (key to state.copy(cooldownUntilMillis = 0L))
                                    } else states
                                }
                            } finally {
                                cooldownJobs.remove(key)
                            }
                        }
                    }
                    is DataResult.Failure -> {
                        if (onFailure != null) {
                            onFailure(result.error)
                        } else {
                            val item = CommentVoteFeedback(++feedbackId, userId, result.error)
                            mutableFeedback.update { it + item }
                        }
                    }
                }
            } finally {
                requestJobs.remove(key)
                mutableStates.update { states ->
                    val before = states[key]
                    if (before != null) states + (key to before.copy(isPending = false)) else states
                }
            }
        }
        requestJobs[key] = job
        job.start()
    }

    fun close() {
        requestJobs.values.toList().forEach { it.cancel() }
        cooldownJobs.values.toList().forEach { it.cancel() }
        requestJobs.clear()
        cooldownJobs.clear()
        mutableStates.value = emptyMap()
        mutableFeedback.value = emptyList()
    }

    private companion object {
        const val COOLDOWN_MILLIS = 2_000L
    }
}

@OptIn(ExperimentalTime::class)
private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

private fun Comment.canVote() = id > 0L && isVisible && !authorDelete

private fun Comment.voteState() = CommentVoteUiState(
    vote = action,
    likeNum = likeNum.coerceAtLeast(0),
    hateNum = hateNum.coerceAtLeast(0),
)

private fun CommentVote.actionTo(desired: CommentVote): CommentVoteAction? = when (this) {
    CommentVote.None -> when (desired) {
        CommentVote.Like -> CommentVoteAction.Like
        CommentVote.Dislike -> CommentVoteAction.Dislike
        CommentVote.None -> null
    }
    CommentVote.Like -> if (desired == CommentVote.None) CommentVoteAction.CancelLike else null
    CommentVote.Dislike -> if (desired == CommentVote.None) CommentVoteAction.CancelDislike else null
}
