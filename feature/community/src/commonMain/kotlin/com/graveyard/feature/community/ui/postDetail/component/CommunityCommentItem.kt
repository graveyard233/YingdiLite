package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.runtime.Composable
import com.graveyard.core.designsystem.component.comment.CommentItem
import com.graveyard.core.designsystem.component.comment.CommentItemActions
import com.graveyard.core.model.comment.CommentThread

// 保留与新闻一致的操作区。楼中楼入口和图片查看不依赖写操作权限。
internal val readOnlyCommentActions = CommentItemActions(
    interactionsEnabled = false,
    onMoreClicked = { _, _ -> },
)

@Composable
internal fun CommunityCommentItem(
    thread: CommentThread,
    blocklist: CommunityCommentBlocklist,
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
        actions = readOnlyCommentActions.copy(onViewReplies = onViewReplies),
    )
}
