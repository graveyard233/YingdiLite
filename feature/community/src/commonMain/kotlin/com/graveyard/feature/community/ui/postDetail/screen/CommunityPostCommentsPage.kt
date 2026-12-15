package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.graveyard.core.data.repository.LocalBlocklistState
import com.graveyard.core.designsystem.component.CommonList
import com.graveyard.core.designsystem.component.comment.CommentBlocklistGate
import com.graveyard.core.designsystem.component.comment.CommentsAppendError
import com.graveyard.core.designsystem.component.comment.CommentsAppendLoading
import com.graveyard.core.designsystem.component.comment.CommentsEmptyState
import com.graveyard.core.designsystem.component.comment.CommentsInitialError
import com.graveyard.core.designsystem.component.comment.CommentsLoading
import com.graveyard.core.designsystem.component.comment.CommentsRefreshError
import com.graveyard.core.designsystem.component.comment.CommentsScaffold
import com.graveyard.core.designsystem.component.comment.HotCommentsHeader
import com.graveyard.core.designsystem.component.comment.NormalCommentsHeader
import com.graveyard.core.designsystem.component.comment.commentsListPadding
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.core.model.comment.CommentThread
import com.graveyard.core.model.comment.CommentsMetadata
import com.graveyard.feature.community.navigation.CommunityPresentation
import com.graveyard.feature.community.ui.component.communityErrorMessage
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentItem
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentsBottomBar
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentsBottomBarHeight
import com.graveyard.feature.community.ui.postDetail.component.PostBackButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommunityPostCommentsPage(
    order: CommentOrder,
    comments: LazyPagingItems<CommentThread>?,
    metadata: CommentsMetadata?,
    list: LazyListState,
    blocklist: LocalBlocklistState,
    presentation: CommunityPresentation,
    onBack: () -> Unit,
    onRetryBlocklist: () -> Unit,
    onOrder: (CommentOrder) -> Unit,
    likeNum: String,
    onImageClick: (List<String>, Int) -> Unit,
) {
    CommentsScaffold(
        listState = list,
        navigationIcon = { if (!presentation.panesSideBySide) PostBackButton(onBack) },
        bottomBar = { scrollBehavior, onToTopClick ->
            CommunityCommentsBottomBar(
                likeNum = likeNum,
                enabled = presentation.interactive,
                commentOrder = order,
                onOrderSelected = onOrder,
                onToTopClick = onToTopClick,
                onFireClick = {
                    // TODO 接入社区帖子赞同与取消赞同。
                },
                onHateClick = {
                    // TODO 接入社区帖子不喜欢与取消不喜欢。
                },
                onWriteCommentClick = {
                    // TODO 打开社区帖子一级评论编辑器。
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentModifier ->
        CommentBlocklistGate(
            loaded = blocklist.isLoaded,
            failed = blocklist.error != null,
            onRetry = onRetryBlocklist,
            modifier = contentModifier,
        ) {
            if (comments == null) {
                // 单栏预组合评论页时尚未创建分页，等 PaneHost 通知实际进入。
                CommentsLoading(Modifier.fillMaxSize())
            } else {
                CommentList(
                    order = order,
                    comments = comments,
                    metadata = metadata,
                    blockedUserIds = blocklist.snapshot?.blockedUserIds.orEmpty(),
                    list = list,
                    interactive = presentation.interactive,
                    onImageClick = onImageClick,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.CommentList(
    order: CommentOrder,
    comments: LazyPagingItems<CommentThread>,
    metadata: CommentsMetadata?,
    blockedUserIds: Set<Long>,
    list: LazyListState,
    interactive: Boolean,
    onImageClick: (List<String>, Int) -> Unit,
) {
    // 普通评论在 ViewModel 中过滤不可见项。屏蔽只改变行内展示，不影响分区、计数或顺序。
    val hot = remember(order, metadata) {
        if (order == CommentOrder.Hot) metadata?.hotComments.orEmpty()
            .filter { it.mainComment.isVisible }
            .distinctBy { it.mainComment.id }
        else emptyList()
    }
    val hotIds = remember(hot) { hot.mapTo(mutableSetOf()) { it.mainComment.id } }
    val snapshot = comments.itemSnapshotList
    val hasNormal = remember(snapshot, hotIds) {
        snapshot.items.any { it.mainComment.id !in hotIds }
    }
    val hasContent = hot.isNotEmpty() || hasNormal
    val refresh = comments.loadState.refresh
    val append = comments.loadState.append
    val initialError = when {
        refresh is LoadState.Error -> refresh
        refresh is LoadState.NotLoading && append is LoadState.Error -> append
        else -> null
    }
    val exhausted = metadata != null && refresh is LoadState.NotLoading &&
        append is LoadState.NotLoading && append.endOfPaginationReached

    if (hasContent && refresh is LoadState.Error) {
        CommentsRefreshError(onRetry = comments::retry)
    }
    CommonList(
        state = list,
        isRefreshing = hasContent && refresh is LoadState.Loading,
        onRefresh = if (interactive) comments::refresh else null,
        modifier = Modifier.weight(1f),
        contentPadding = commentsListPadding(CommunityCommentsBottomBarHeight),
        header = {
            if (hot.isNotEmpty()) {
                item(key = "hot-comments-heading", contentType = "hot-heading") {
                    HotCommentsHeader(hot.size)
                }
                items(hot, key = { "hot-${it.mainComment.id}" }, contentType = { "comment" }) { thread ->
                    CommunityCommentItem(
                        thread, blockedUserIds, onImageClick,
                        showDivider = !hasNormal || thread.mainComment.id != hot.last().mainComment.id,
                    )
                }
            }
            if (hasNormal) {
                item(key = "normal-comments-heading", contentType = "normal-heading") {
                    NormalCommentsHeader(showSectionBreak = hot.isNotEmpty())
                }
            }
        },
        content = {
            when {
                hasContent -> items(
                    count = snapshot.size,
                    key = { index -> snapshot[index]?.mainComment?.id?.let { "normal-$it" } ?: "placeholder-$index" },
                    contentType = { "comment" },
                ) { index ->
                    // 即使整页都与热评重复也要触发预取。刷新替换快照后，旧索引不能再访问新分页。
                    if (comments.itemSnapshotList === snapshot) comments[index]
                    val thread = snapshot[index] ?: return@items
                    if (thread.mainComment.id !in hotIds) {
                        CommunityCommentItem(thread, blockedUserIds, onImageClick)
                    }
                }
                initialError != null -> item(key = "comments-initial-error") {
                    CommentsInitialError(
                        message = initialError.error.communityErrorMessage(),
                        onRetry = comments::retry,
                        modifier = Modifier.fillParentMaxSize(),
                    )
                }
                exhausted -> item(key = "comments-empty") {
                    CommentsEmptyState(Modifier.fillParentMaxSize())
                }
                else -> item(key = "comments-loading") {
                    CommentsLoading(Modifier.fillParentMaxSize())
                }
            }
        },
        footer = {
            if (hasContent) {
                when (append) {
                    LoadState.Loading -> item(key = "comments-append-loading") { CommentsAppendLoading() }
                    is LoadState.Error -> item(key = "comments-append-error") {
                        CommentsAppendError(append.error.communityErrorMessage(), comments::retry)
                    }
                    is LoadState.NotLoading -> Unit
                }
            }
        },
    )
}
