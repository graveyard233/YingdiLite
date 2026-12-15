package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.runtime.Composable
import com.graveyard.core.designsystem.component.comment.CommentItem
import com.graveyard.core.designsystem.component.comment.CommentItemActions
import com.graveyard.core.model.comment.CommentThread

@Composable
internal fun CommunityCommentItem(
    thread: CommentThread,
    blockedUserIds: Set<Long>,
    onImageClick: (List<String>, Int) -> Unit,
    showDivider: Boolean = true,
) {
    CommentItem(
        thread = thread.toCommentThreadUi(),
        showDivider = showDivider,
        onImageClick = onImageClick,
        blockedUserIds = blockedUserIds,
        onUnblockUser = { _ ->
            // TODO 接入社区评论解除屏蔽及等待状态。
        },
        actions = CommentItemActions(
            onLikeClicked = { _, _ ->
                // TODO 接入社区评论赞同与取消赞同。
            },
            onDislikeClicked = { _, _ ->
                // TODO 接入社区评论不喜欢与取消不喜欢。
            },
            onReplyClick = { _, _ ->
                // TODO 打开社区评论回复编辑器。
            },
            onMoreClicked = { _, _ ->
                // TODO 打开社区评论操作菜单。
            },
            onViewReplies = { _ ->
                // TODO 跳转到社区全部回复页。
            },
        ),
    )
}
