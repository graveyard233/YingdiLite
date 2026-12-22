package com.graveyard.feature.news.ui.articleDetail.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.graveyard.core.designsystem.component.comment.CommentItem
import com.graveyard.core.designsystem.component.comment.CommentThreadItem
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentThread

@Composable
internal fun ArticleCommentItem(
    thread: CommentThread,
    votes: ArticleCommentVoteBinding,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onMoreClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onViewReplies: (commentId: Long) -> Unit,
    onReplyClick: (Comment, Long) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    blockedUserIds: Set<Long> = emptySet(),
    pendingUnblockUserIds: Set<Long> = emptySet(),
    onUnblockUser: (Long) -> Unit = {},
) {
    val commentsById = remember(thread) {
        val map = mutableMapOf<Long, Comment>()
        map[thread.mainComment.id] = thread.mainComment
        thread.replies.forEach { reply -> map[reply.id] = reply }
        map
    }
    CommentItem(
        thread = thread.toCommentThreadUi(),
        onImageClick = onImageClick,
        actions = votes.actions(onMoreClicked, onReplyClick, onViewReplies) { commentsById[it] },
        modifier = modifier,
        showDivider = showDivider,
        voteStates = votes.states,
        blockedUserIds = blockedUserIds,
        pendingUnblockUserIds = pendingUnblockUserIds,
        onUnblockUser = onUnblockUser,
    )
}

@Composable
internal fun ArticleThreadCommentItem(
    comment: Comment,
    parentCommentId: Long,
    isManager: Boolean,
    isRoot: Boolean,
    votes: ArticleCommentVoteBinding,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onMoreClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onReplyClick: (Comment, Long) -> Unit = { _, _ -> },
    isBlocked: Boolean = false,
    unblockPending: Boolean = false,
    onUnblockUser: (Long) -> Unit = {},
) {
    CommentThreadItem(
        comment = comment.toCommentUi(),
        parentCommentId = parentCommentId,
        isManager = isManager,
        isRoot = isRoot,
        onImageClick = onImageClick,
        actions = votes.actions(onMoreClicked, onReplyClick) { comment },
        voteStates = votes.states,
        blockedUserIds = if (isBlocked) setOf(comment.author.id) else emptySet(),
        pendingUnblockUserIds = if (unblockPending) setOf(comment.author.id) else emptySet(),
        onUnblockUser = onUnblockUser,
    )
}
