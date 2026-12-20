package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import com.graveyard.core.data.repository.LocalBlocklistState
import com.graveyard.core.designsystem.component.comment.CommentBlocklistGate
import com.graveyard.core.designsystem.component.comment.CommentsEmptyState
import com.graveyard.core.designsystem.component.comment.CommentsInitialError
import com.graveyard.core.designsystem.component.comment.CommentsLoading
import com.graveyard.core.designsystem.component.comment.CommentsRefreshError
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.feature.community.ui.component.communityErrorMessage
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_comments_count
import yingdilite.feature.community.generated.resources.community_comments_hot_section
import yingdilite.feature.community.generated.resources.community_comments_normal_section
import yingdilite.feature.community.generated.resources.community_comments_view_all

/** 正文和评论共用一个 LazyColumn，评论页和正文共用同一份分页快照。 */
internal fun LazyListScope.communityPostInlineCommentItems(
    order: CommentOrder,
    sections: CommunityCommentSections?,
    replyCount: Int,
    blocklist: LocalBlocklistState,
    controlsEnabled: Boolean,
    onRetryBlocklist: () -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
    onViewReplies: ((Long) -> Unit)?,
    onOrder: (CommentOrder) -> Unit,
    onOpenAll: () -> Unit,
) {
    item(key = "inline-comments-header", contentType = "inline-comments-header") {
        InlineCommentsHeader(order, replyCount, controlsEnabled, onOrder, onOpenAll)
    }
    if (!blocklist.isLoaded || blocklist.error != null) {
        item(key = "inline-comments-blocklist", contentType = "inline-comments-state") {
            CommentBlocklistGate(
                loaded = blocklist.isLoaded,
                failed = blocklist.error != null,
                onRetry = onRetryBlocklist,
                modifier = Modifier.fillMaxWidth(),
            ) {}
        }
        if (!blocklist.isLoaded) return
    }
    if (sections == null) {
        item(key = "inline-comments-loading", contentType = "inline-comments-state") {
            CommentsLoading(Modifier.fillMaxWidth().padding(24.dp))
        }
        return
    }

    val blockedUserIds = blocklist.snapshot?.blockedUserIds.orEmpty()
    val comments = sections.comments
    val hot = sections.hot
    val hasNormal = sections.hasNormal
    val refresh = comments.loadState.refresh
    if (!sections.hasContent) {
        val error = sections.initialError
        val exhausted = sections.exhausted
        item(key = "inline-comments-state", contentType = "inline-comments-state") {
            when {
                error != null -> CommentsInitialError(
                    message = error.error.communityErrorMessage(),
                    onRetry = comments::retry,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                )
                exhausted -> CommentsEmptyState(Modifier.fillMaxWidth().heightIn(min = 120.dp))
                else -> CommentsLoading(Modifier.fillMaxWidth().padding(24.dp))
            }
        }
        return
    }
    if (refresh is LoadState.Error) {
        item(key = "inline-comments-refresh-error", contentType = "inline-comments-state") {
            CommentsRefreshError(onRetry = comments::retry)
        }
    }
    if (hot.isNotEmpty()) {
        item(key = "inline-comments-hot-heading", contentType = "inline-comments-heading") {
            Text(
                text = stringResource(Res.string.community_comments_hot_section),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleSmall,
            )
        }
        items(hot, key = { "inline-hot-${it.mainComment.id}" }, contentType = { "inline-comment" }) { thread ->
            CommunityCommentItem(
                thread, blockedUserIds, onImageClick, onViewReplies,
                showDivider = !hasNormal || thread.mainComment.id != hot.last().mainComment.id,
            )
        }
    }
    if (hasNormal) {
        item(key = "inline-comments-normal-heading", contentType = "inline-comments-heading") {
            Text(
                text = stringResource(Res.string.community_comments_normal_section),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
    normalCommentItems(sections, "inline-", controlsEnabled, blockedUserIds, onImageClick, onViewReplies)
    commentAppendItems(sections, "inline-")
}

@Composable
private fun InlineCommentsHeader(
    order: CommentOrder,
    replyCount: Int,
    controlsEnabled: Boolean,
    onOrder: (CommentOrder) -> Unit,
    onOpenAll: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 20.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.community_comments_count, replyCount),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        TextButton(onClick = onOpenAll, enabled = controlsEnabled) {
            Text(stringResource(Res.string.community_comments_view_all))
        }
        CommunityCommentOrderMenu(order, controlsEnabled, onOrder)
    }
}
