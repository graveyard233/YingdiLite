package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.runtime.Composable
import com.graveyard.core.designsystem.component.comment.CommentItem
import com.graveyard.core.model.comment.CommentThread

@Composable
internal fun CommunityCommentItem(
    thread: CommentThread,
    blocklist: CommunityCommentBlocklist,
    votes: CommunityCommentVoteBinding,
    onImageClick: (List<String>, Int) -> Unit,
    onViewReplies: ((Long) -> Unit)?,
    showDivider: Boolean = true,
) {
    CommentItem(
        thread = thread.toCommentThreadUi(),
        showDivider = showDivider,
        onImageClick = onImageClick,
        blockedUserIds = blocklist.blockedUserIds,
        pendingUnblockUserIds = blocklist.pendingUserIds,
        onUnblockUser = blocklist.onUnblock,
        voteStates = votes.states,
        actions = votes.actions(onViewReplies) { id ->
            thread.mainComment.takeIf { it.id == id } ?: thread.replies.firstOrNull { it.id == id }
        },
    )
}
