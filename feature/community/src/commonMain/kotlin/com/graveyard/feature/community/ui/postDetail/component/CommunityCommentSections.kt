package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.graveyard.core.data.comment.CommentMutationState
import com.graveyard.core.designsystem.component.comment.CommentsAppendError
import com.graveyard.core.designsystem.component.comment.CommentsAppendLoading
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.core.model.comment.CommentThread
import com.graveyard.core.model.comment.CommentsMetadata
import com.graveyard.core.model.comment.withVisibleReplies
import com.graveyard.feature.community.ui.component.communityErrorMessage

/** 两个入口共享分区结果。快照读取留在列表内部，追加分页不触发整个 Route 重组。 */
internal class CommunityCommentSections(
    val comments: LazyPagingItems<CommentThread>,
    order: CommentOrder,
    metadata: CommentsMetadata?,
    val mutations: CommentMutationState = CommentMutationState(),
) {
    val hot = if (order == CommentOrder.Hot) {
        metadata?.hotComments.orEmpty()
            .filter { it.mainComment.isVisible }
            .distinctBy { it.mainComment.id }
            .map { mutations.applyThread(it.withVisibleReplies()) }
    } else emptyList()
    val hotIds: Set<Long> = hot.mapTo(mutableSetOf()) { it.mainComment.id }
    val localNormal = mutations.newComments
        .filter { it.mainComment.id !in hotIds }
        .map(mutations::applyThread)
    val hasNormal by derivedStateOf {
        localNormal.isNotEmpty() || comments.itemSnapshotList.items.any { it.mainComment.id !in hotIds }
    }
    val hasContent get() = hot.isNotEmpty() || hasNormal

    private val hasMetadata = metadata != null

    val initialError: LoadState.Error?
        get() {
            val refresh = comments.loadState.refresh
            return when (refresh) {
                is LoadState.Error -> refresh
                is LoadState.NotLoading -> comments.loadState.append as? LoadState.Error
                LoadState.Loading -> null
            }
        }

    val exhausted: Boolean
        get() {
            val append = comments.loadState.append
            return hasMetadata && comments.loadState.refresh is LoadState.NotLoading &&
                append is LoadState.NotLoading && append.endOfPaginationReached
        }
}

internal fun LazyListScope.normalCommentItems(
    sections: CommunityCommentSections,
    keyPrefix: String,
    prefetch: Boolean,
    blocklist: CommunityCommentBlocklist,
    commentActions: CommunityCommentActionsBinding,
    onImageClick: (List<String>, Int) -> Unit,
    onViewReplies: ((Long) -> Unit)?,
) {
    val comments = sections.comments
    val snapshot = comments.itemSnapshotList
    val remoteRows = snapshot.items.mapIndexedNotNull { index, thread ->
        thread?.takeIf { it.mainComment.id !in sections.hotIds }?.let { index to it }
    }
    val localRows = sections.localNormal.filter { local -> remoteRows.none { it.second.mainComment.id == local.mainComment.id } }
    val rows = localRows.map { null to it } + remoteRows
    items(
        count = rows.size,
        key = { index -> "${keyPrefix}normal-${rows[index].second.mainComment.id}" },
        contentType = { "${keyPrefix}comment" },
    ) { index ->
        if (index < localRows.size) {
            CommunityCommentItem(rows[index].second, blocklist, commentActions, onImageClick, onViewReplies)
            return@items
        }
        val (remoteIndex, thread) = rows[index]
        if (remoteIndex == null) return@items
        // 预组合的隐藏页只读快照。可见页先提交原始索引，再去重，整页热评重复也能继续加载。
        if (prefetch && comments.itemSnapshotList === snapshot) comments[remoteIndex]
        CommunityCommentItem(sections.mutations.applyThread(thread), blocklist, commentActions, onImageClick, onViewReplies)
    }
}

internal fun LazyListScope.commentAppendItems(sections: CommunityCommentSections, keyPrefix: String) {
    val comments = sections.comments
    when (val append = comments.loadState.append) {
        LoadState.Loading -> item(key = "${keyPrefix}comments-append-loading") { CommentsAppendLoading() }
        is LoadState.Error -> item(key = "${keyPrefix}comments-append-error") {
            CommentsAppendError(append.error.communityErrorMessage(), comments::retry)
        }
        is LoadState.NotLoading -> Unit
    }
}
