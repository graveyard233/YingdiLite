package com.graveyard.feature.news.viewmodel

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

internal data class CommentVoteFeedback(val id: Long, val userId: Long, val error: DataError)

/** Confirmed comment votes shared within one article reading session. */
internal class CommentVoteCoordinator(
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

    /** Accept only fresh network results; cached rows must never overwrite confirmed votes. */
    fun acceptRemoteComments(userId: Long, comments: List<Comment>) {
        mutableStates.update { states ->
            val updated = states.toMutableMap()
            comments.forEach { comment ->
                val key = CommentVoteKey(userId, comment.id)
                val before = states[key]
                if (before != null && !before.isPending) {
                    updated[key] = before.copy(
                        vote = comment.action,
                        likeNum = comment.likeNum,
                        hateNum = comment.hateNum,
                    )
                }
            }
            updated
        }
    }

    fun consumeFeedback(id: Long): CommentVoteFeedback? =
        mutableFeedback.getAndUpdate { items -> items.filterNot { it.id == id } }.firstOrNull { it.id == id }

    @OptIn(ExperimentalTime::class)
    fun vote(userId: Long, comment: Comment, target: CommentVote) {
        if (postId <= 0L || userId <= 0L || comment.id <= 0L ||
            !comment.isVisible || comment.authorDelete || target == CommentVote.None
        ) return
        val key = CommentVoteKey(userId, comment.id)
        if (requestJobs[key]?.isActive == true) return
        val current = mutableStates.value[key] ?: CommentVoteUiState(
            vote = comment.action,
            likeNum = comment.likeNum.coerceAtLeast(0),
            hateNum = comment.hateNum.coerceAtLeast(0),
        )
        if (current.isCoolingDown || current.isPending) return
        val action = when (target) {
            CommentVote.Like -> when (current.vote) {
                CommentVote.None -> CommentVoteAction.Like
                CommentVote.Like -> CommentVoteAction.CancelLike
                CommentVote.Dislike -> return
            }
            CommentVote.Dislike -> when (current.vote) {
                CommentVote.None -> CommentVoteAction.Dislike
                CommentVote.Dislike -> CommentVoteAction.CancelDislike
                CommentVote.Like -> return
            }
            CommentVote.None -> return
        }
        mutableStates.update { it + (key to current.copy(isPending = true)) }
        // Register before starting, including when the repository completes without suspension.
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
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
                        val item = CommentVoteFeedback(++feedbackId, userId, result.error)
                        mutableFeedback.update { it + item }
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
