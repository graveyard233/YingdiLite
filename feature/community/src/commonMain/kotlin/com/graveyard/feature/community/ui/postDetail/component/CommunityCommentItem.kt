package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.runtime.Composable
import com.graveyard.core.designsystem.component.comment.CommentItem
import com.graveyard.core.model.comment.CommentThread

@Composable
internal fun CommunityCommentItem(
    thread: CommentThread,
    blocklist: CommunityCommentBlocklist,
    commentActions: CommunityCommentActionsBinding,
    onImageClick: (List<String>, Int) -> Unit,
    onViewReplies: ((Long) -> Unit)?,
    showDivider: Boolean = true,
) {
    val visible = commentActions.deletions.applyThread(thread)
    CommentItem(
        thread = visible.toCommentThreadUi(),
        showDivider = showDivider,
        onImageClick = onImageClick,
        blockedUserIds = blocklist.blockedUserIds,
        pendingUnblockUserIds = blocklist.pendingUserIds,
        onUnblockUser = blocklist.onUnblock,
        voteStates = commentActions.states,
        actions = commentActions.actions(onViewReplies) { id ->
            visible.mainComment.takeIf { it.id == id } ?: visible.replies.firstOrNull { it.id == id }
        },
    )
}
