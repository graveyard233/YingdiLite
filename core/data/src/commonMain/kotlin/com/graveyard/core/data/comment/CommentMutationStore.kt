package com.graveyard.core.data.comment

import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentThread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Confirmed comment writes shared by the active destinations for one post and account. */
data class CommentMutationState(
    val newComments: List<CommentThread> = emptyList(),
    val newReplies: Map<Long, List<Comment>> = emptyMap(),
    val replyCounts: Map<Long, Int> = emptyMap(),
    val postReplyCount: Long? = null,
    val deletions: CommentDeletions = CommentDeletions(),
    val remoteIds: Set<Long> = emptySet(),
) {
    val articleCount: Long? get() = postReplyCount
    fun applyComment(comment: Comment): Comment = deletions.applyComment(
        comment.copy(replyNum = maxOf(comment.replyNum, replyCounts[comment.id] ?: 0)),
    )

    fun applyThread(thread: CommentThread): CommentThread {
        val knownRemoteIds = thread.replies.mapTo(remoteIds.toMutableSet()) { it.id }
        val added = newReplies[thread.mainComment.id].orEmpty().filter { it.id !in knownRemoteIds }
        return thread.copy(
            mainComment = applyComment(thread.mainComment),
            replies = (added + thread.replies).map(::applyComment),
        )
    }
}

class CommentMutationStore {
    private val mutableState = MutableStateFlow(CommentMutationState())
    val state = mutableState.asStateFlow()

    fun recordRoot(comment: Comment) = mutableState.update { current ->
        current.copy(replyCounts = current.replyCounts +
            (comment.id to maxOf(current.replyCounts[comment.id] ?: 0, comment.replyNum)))
    }

    fun recordRemote(comment: Comment) = mutableState.update { current ->
        current.copy(remoteIds = current.remoteIds + comment.id)
    }

    fun recordRemoteThread(thread: CommentThread) = mutableState.update { current ->
        current.copy(
            remoteIds = current.remoteIds + thread.mainComment.id + thread.replies.map { it.id },
            replyCounts = current.replyCounts + (thread.mainComment.id to
                maxOf(current.replyCounts[thread.mainComment.id] ?: 0, thread.mainComment.replyNum)),
        )
    }

    fun created(rootCommentId: Long?, comment: Comment, countPostReply: Boolean = true) = mutableState.update { current ->
        if (rootCommentId == null) {
            val alreadyAdded = comment.id in current.remoteIds || current.newComments.any { it.mainComment.id == comment.id }
            if (alreadyAdded) current else current.copy(
                newComments = listOf(CommentThread(comment, emptyList(), false)) + current.newComments,
                postReplyCount = current.postReplyCount?.plus(1),
            )
        } else {
            val previous = current.newReplies[rootCommentId].orEmpty()
            if (comment.id in current.remoteIds || previous.any { it.id == comment.id }) current else current.copy(
                newReplies = current.newReplies + (rootCommentId to (listOf(comment) + previous)),
                replyCounts = current.replyCounts + (rootCommentId to ((current.replyCounts[rootCommentId] ?: 0) + 1)),
                postReplyCount = if (countPostReply) current.postReplyCount?.plus(1) else current.postReplyCount,
            )
        }
    }

    fun recordPostReplyCount(count: Long) = mutableState.update { it.copy(postReplyCount = count) }
    fun recordArticleCount(count: Long) = recordPostReplyCount(count)
    fun clear() { mutableState.value = CommentMutationState() }
}
