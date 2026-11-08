package com.graveyard.feature.news.viewmodel

import com.graveyard.core.model.news.ArticleComment
import com.graveyard.core.model.news.ArticleCommentThread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Confirmed writes shared by the article and reply destinations; Paging keeps its own cursors. */
data class CommentMutationState(
    val newComments: List<ArticleCommentThread> = emptyList(),
    val newReplies: Map<Long, List<ArticleComment>> = emptyMap(),
    val deletedIds: Set<Long> = emptySet(),
    val replyCounts: Map<Long, Int> = emptyMap(),
    val articleCount: Long? = null,
) {
    fun applyComment(comment: ArticleComment): ArticleComment {
        val updated = comment.copy(replyNum = maxOf(comment.replyNum, replyCounts[comment.id] ?: 0))
        return if (comment.id in deletedIds) {
            updated.copy(authorDelete = true, content = "", imageUrls = emptyList())
        } else updated
    }

    fun applyThread(thread: ArticleCommentThread): ArticleCommentThread {
        val remoteIds = thread.replies.mapTo(mutableSetOf()) { it.id }
        val added = newReplies[thread.mainComment.id].orEmpty().filter { it.id !in remoteIds }
        return thread.copy(
            mainComment = applyComment(thread.mainComment),
            replies = (added + thread.replies).map(::applyComment),
        )
    }
}

internal class CommentMutationStore {
    private val mutableState = MutableStateFlow(CommentMutationState())
    val state = mutableState.asStateFlow()

    fun recordArticleCount(count: Long) = mutableState.update { state ->
        state.copy(articleCount = maxOf(state.articleCount ?: 0L, count))
    }

    fun recordRoot(comment: ArticleComment) = mutableState.update { state ->
        state.copy(replyCounts = state.replyCounts +
            (comment.id to maxOf(state.replyCounts[comment.id] ?: 0, comment.replyNum)))
    }

    fun created(rootCommentId: Long?, comment: ArticleComment) = mutableState.update { state ->
        if (rootCommentId == null) {
            state.copy(
                newComments = listOf(ArticleCommentThread(comment, emptyList(), false)) + state.newComments,
                articleCount = state.articleCount?.plus(1),
            )
        } else {
            state.copy(
                newReplies = state.newReplies +
                    (rootCommentId to (listOf(comment) + state.newReplies[rootCommentId].orEmpty())),
                replyCounts = state.replyCounts + (rootCommentId to ((state.replyCounts[rootCommentId] ?: 0) + 1)),
                articleCount = state.articleCount?.plus(1),
            )
        }
    }

    fun deleted(commentId: Long) = mutableState.update { it.copy(deletedIds = it.deletedIds + commentId) }

    fun clear() {
        mutableState.value = CommentMutationState()
    }
}
