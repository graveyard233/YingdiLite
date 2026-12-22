package com.graveyard.core.data.comment

import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentThread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A confirmed deletion belongs to the post, even if the viewer subsequently changes. */
data class CommentDeletions(
    val deletedIds: Set<Long> = emptySet(),
    val pendingIds: Set<Long> = emptySet(),
) {
    fun applyComment(comment: Comment): Comment =
        if (comment.id in deletedIds) comment.copy(authorDelete = true, content = "", imageUrls = emptyList())
        else comment

    fun applyThread(thread: CommentThread): CommentThread {
        if (thread.mainComment.id !in deletedIds && thread.replies.none { it.id in deletedIds }) return thread
        return thread.copy(mainComment = applyComment(thread.mainComment), replies = thread.replies.map(::applyComment))
    }
}

/** Runs on the same main scope as PostVotes. A dismissed sheet does not cancel a confirmed request. */
class CommentDeletionStore internal constructor(
    private val scope: CoroutineScope,
    private val repository: CommentRepository,
    private val auth: AuthRepository,
) {
    private val requests = mutableMapOf<Long, Job>()
    private val mutableState = MutableStateFlow(CommentDeletions())
    val state = mutableState.asStateFlow()

    internal fun delete(id: Long, userId: Long, onResult: (DataError?) -> Unit) {
        if (id in requests || id in state.value.deletedIds || !current(userId)) return
        val job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                val result = repository.deleteComment(id, userId)
                ensureActive()
                if (!current(userId)) return@launch
                when (result) {
                    is DataResult.Success -> {
                        mutableState.update { it.copy(deletedIds = it.deletedIds + id) }
                        onResult(null)
                    }
                    is DataResult.Failure -> onResult(result.error)
                }
            } finally {
                if (requests[id] === coroutineContext[Job]) {
                    requests.remove(id)
                    mutableState.update { it.copy(pendingIds = it.pendingIds - id) }
                }
            }
        }
        requests[id] = job
        mutableState.update { it.copy(pendingIds = it.pendingIds + id) }
        job.start()
    }

    internal fun cancelPending() {
        val old = requests.values.toList()
        requests.clear()
        old.forEach { it.cancel() }
        mutableState.update { it.copy(pendingIds = emptySet()) }
    }

    private fun current(userId: Long) = (auth.state.value as? AuthState.Authenticated)?.userId == userId
}
