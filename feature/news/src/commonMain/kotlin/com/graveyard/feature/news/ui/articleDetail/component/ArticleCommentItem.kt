package com.graveyard.feature.news.ui.articleDetail.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.graveyard.core.designsystem.component.comment.CommentItem
import com.graveyard.core.designsystem.component.comment.CommentItemActions
import com.graveyard.core.designsystem.component.comment.CommentThreadItem
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentThread
import com.graveyard.feature.news.viewmodel.CommentVoteUiState

@Composable
internal fun ArticleCommentItem(
    thread: CommentThread,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onLikeClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onDislikeClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onMoreClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onViewReplies: (commentId: Long) -> Unit,
    onReplyClick: (Comment, Long) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    voteStates: Map<Long, CommentVoteUiState> = emptyMap(),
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
        actions = CommentItemActions(
            onLikeClicked = { commentId, parentCommentId ->
                commentsById[commentId]?.let { onLikeClicked(it, parentCommentId) }
            },
            onDislikeClicked = { commentId, parentCommentId ->
                commentsById[commentId]?.let { onDislikeClicked(it, parentCommentId) }
            },
            onMoreClicked = { commentId, parentCommentId ->
                commentsById[commentId]?.let { onMoreClicked(it, parentCommentId) }
            },
            onReplyClick = { commentId, parentCommentId ->
                commentsById[commentId]?.let { onReplyClick(it, parentCommentId) }
            },
            onViewReplies = onViewReplies,
        ),
        modifier = modifier,
        showDivider = showDivider,
        voteStates = voteStates.toVisualStates(),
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
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onLikeClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onDislikeClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onMoreClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    voteStates: Map<Long, CommentVoteUiState> = emptyMap(),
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
        actions = CommentItemActions(
            onLikeClicked = { _, parentId -> onLikeClicked(comment, parentId) },
            onDislikeClicked = { _, parentId -> onDislikeClicked(comment, parentId) },
            onMoreClicked = { _, parentId -> onMoreClicked(comment, parentId) },
            onReplyClick = { _, parentId -> onReplyClick(comment, parentId) },
        ),
        voteStates = voteStates.toVisualStates(),
        blockedUserIds = if (isBlocked) setOf(comment.author.id) else emptySet(),
        pendingUnblockUserIds = if (unblockPending) setOf(comment.author.id) else emptySet(),
        onUnblockUser = onUnblockUser,
    )
}
