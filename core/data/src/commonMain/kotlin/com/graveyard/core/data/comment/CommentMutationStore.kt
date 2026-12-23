package com.graveyard.core.data.comment

import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentThread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet

/** Confirmed comment writes shared by the active destinations for one post and account. */
data class CommentMutationState(
    val newComments: List<CommentThread> = emptyList(),
    val newReplies: Map<Long, List<Comment>> = emptyMap(),
    val replyCounts: Map<Long, Int> = emptyMap(),
    val postReplyCount: Long? = null,
    val deletions: CommentDeletions = CommentDeletions(),
) {
    fun applyComment(comment: Comment): Comment = deletions.applyComment(
        comment.copy(replyNum = maxOf(comment.replyNum, replyCounts[comment.id] ?: 0)),
    )

    fun applyThread(thread: CommentThread): CommentThread {
        // 楼中楼和主列表的加载进度不同，只用当前预览去重。
        val added = newReplies[thread.mainComment.id].orEmpty().filter { local ->
            thread.replies.none { it.id == local.id }
        }
        return thread.copy(
            mainComment = applyComment(thread.mainComment),
            replies = (added + thread.replies).map(::applyComment),
        )
    }
}

class CommentMutationStore(
    private val onPostReplyCountChanged: (Long) -> Unit = {},
) {
    private val mutableState = MutableStateFlow(CommentMutationState())
    val state = mutableState.asStateFlow()

    fun recordRoot(comment: Comment) = mutableState.update { current ->
        val known = current.replyCounts[comment.id]
        if (known != null && known >= comment.replyNum) current
        else current.copy(replyCounts = current.replyCounts + (comment.id to comment.replyNum.coerceAtLeast(0)))
    }

    fun created(rootCommentId: Long?, comment: Comment) {
        if (!comment.isVisible) return
        val updated = mutableState.updateAndGet { current ->
            if (current.newComments.any { it.mainComment.id == comment.id } ||
                current.newReplies.values.any { replies -> replies.any { it.id == comment.id } }
            ) return

            val postCount = current.postReplyCount?.plus(1)
            if (rootCommentId == null) {
                current.copy(
                    newComments = listOf(CommentThread(comment, emptyList(), false)) + current.newComments,
                    replyCounts = current.replyCounts + (comment.id to comment.replyNum),
                    postReplyCount = postCount,
                )
            } else {
                val replies = listOf(comment) + current.newReplies[rootCommentId].orEmpty()
                val rootCount = current.replyCounts[rootCommentId]
                current.copy(
                    newReplies = current.newReplies + (rootCommentId to replies),
                    replyCounts = if (rootCount == null) {
                        current.replyCounts
                    } else {
                        current.replyCounts + (rootCommentId to (rootCount + 1))
                    },
                    postReplyCount = postCount,
                )
            }
        }
        // 只在确认新增后通知列表。读取详情、分页和重复回执都不产生列表覆盖。
        updated.postReplyCount?.let(onPostReplyCountChanged)
    }

    fun recordPostReplyCount(count: Long) = mutableState.update { it.copy(postReplyCount = count) }
    fun clear() { mutableState.value = CommentMutationState() }
}
