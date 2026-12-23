package com.graveyard.feature.news.ui.articleDetail.screen

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.graveyard.core.model.post.PostVote
import com.graveyard.core.data.repository.LocalBlocklistState
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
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
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.core.model.comment.CommentThread
import com.graveyard.feature.news.ui.articleDetail.component.ArticleCommentItem
import com.graveyard.feature.news.ui.articleDetail.component.ArticleCommentVoteBinding
import com.graveyard.feature.news.ui.articleDetail.component.ArticleCommentsBottomBar
import com.graveyard.feature.news.ui.articleDetail.component.ArticleCommentsBottomBarHeight
import com.graveyard.feature.news.ui.newsList.component.newsErrorMessage
import com.graveyard.feature.news.viewmodel.ArticleCommentsUiState
import com.graveyard.core.data.comment.CommentMutationState
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_back_to_detail

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArticleCommentsPage(
    commentsState: ArticleCommentsUiState,
    localBlocklist: LocalBlocklistState,
    pendingUnblockUserIds: Set<Long>,
    onRetryLocalBlocklist: () -> Unit,
    onUnblockUser: (Long) -> Unit,
    mutations: CommentMutationState,
    comments: LazyPagingItems<CommentThread>,
    listState: LazyListState,
    likeNum: String,
    onBack: () -> Unit,
    vote: PostVote = PostVote.None,
    showBack: Boolean = true,
    interactionEnabled: Boolean = true,
    writeEnabled: Boolean = interactionEnabled,
    isVoteCoolingDown: Boolean = false,
    voteCooldownProgress: () -> Float = { 1f },
    onFireClick: (SnackbarHostState) -> Unit = {},
    onHateClick: (SnackbarHostState) -> Unit = {},
    onWriteCommentClick: () -> Unit = {},
    composerVisible: Boolean = false,
    commentActionsVisible: Boolean = false,
    onLoadComments: () -> Unit,
    onOrderSelected: (CommentOrder) -> Unit,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    votes: ArticleCommentVoteBinding,
    onMoreClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onViewReplies: (commentId: Long) -> Unit,
    onReplyClick: (Comment, Long) -> Unit = { _, _ -> },
    snackbarHostState: SnackbarHostState,
) {
    val blockedUserIds = localBlocklist.snapshot?.blockedUserIds.orEmpty()
    // 与社区评论页一致：首项整项滚出视口才显示回顶按钮，避开下拉刷新回弹和顶部 overscroll。
    val canReturnToTop by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 }
    }
    CommentsScaffold(
        modifier = Modifier.blur(if (commentActionsVisible) 24.dp else 0.dp),
        listState = listState,
        navigationIcon = {
            if (showBack) IconButton(onClick = onBack) {
                Icon(AppIcon.ArrowBack.imageVector, stringResource(Res.string.article_back_to_detail))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBarModifier = Modifier.alpha(if (composerVisible) 0f else 1f),
        bottomBar = { scrollBehavior ->
            ArticleCommentsBottomBar(
                likeNum = likeNum,
                vote = vote,
                interactionEnabled = interactionEnabled && !composerVisible,
                writeEnabled = writeEnabled && !composerVisible,
                isVoteCoolingDown = isVoteCoolingDown,
                voteCooldownProgress = voteCooldownProgress,
                commentOrder = commentsState.order,
                onOrderSelected = { if (!composerVisible) onOrderSelected(it) },
                listState = listState,
                toTopVisible = canReturnToTop,
                toTopEnabled = !composerVisible,
                onFireClick = { if (!composerVisible) onFireClick(snackbarHostState) },
                onHateClick = { if (!composerVisible) onHateClick(snackbarHostState) },
                onWriteCommentClick = onWriteCommentClick,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentModifier ->
        val loadState = comments.loadState
        val refreshState = loadState.refresh
        val appendState = loadState.append
        // Count, keys and rows share one snapshot so a shorter refresh cannot invalidate old indices.
        val commentsSnapshot = comments.itemSnapshotList
        val hotComments = if (commentsState.order == CommentOrder.Hot) {
            commentsState.metadata?.hotComments.orEmpty().map(mutations::applyThread)
        } else emptyList()
        val hotIds = hotComments.mapTo(mutableSetOf()) { it.mainComment.id }
        val normalIds = commentsSnapshot.items.mapTo(mutableSetOf()) { it.mainComment.id }
        val localThreads = mutations.newComments.filter {
            it.mainComment.id !in hotIds && it.mainComment.id !in normalIds
        }.map(mutations::applyThread)
        val hasNormal = localThreads.isNotEmpty() || normalIds.any { it !in hotIds }
        val showSectionBreak = hotComments.isNotEmpty() && hasNormal
        val bodyState = resolveCommentsBodyState(
            commentsState = commentsState,
            hasPresentedComments = hotComments.isNotEmpty() || hasNormal,
            refreshState = refreshState,
            appendState = appendState,
        )
        val hasCommentsSession = commentsState.feed != null

        CommentBlocklistGate(
            loaded = localBlocklist.isLoaded,
            failed = localBlocklist.error != null,
            onRetry = onRetryLocalBlocklist,
            modifier = contentModifier,
        ) {
            if (bodyState == CommentsBodyState.Content && refreshState is LoadState.Error) {
                CommentsRefreshError(onRetry = { comments.retry() })
            }
            CommonList(
                state = listState,
                isRefreshing = bodyState == CommentsBodyState.Content && refreshState is LoadState.Loading,
                onRefresh = { if (hasCommentsSession) comments.refresh() else onLoadComments() },
                modifier = Modifier.weight(1f),
                contentPadding = commentsListPadding(ArticleCommentsBottomBarHeight),
                header = {
                    if (bodyState == CommentsBodyState.Content) {
                        if (hotComments.isNotEmpty()) {
                            item(key = "hot-comments-heading", contentType = "hot-heading") {
                                HotCommentsHeader(hotComments.size)
                            }
                        }
                        items(hotComments, key = { "hot-${it.mainComment.id}" }, contentType = { "comment" }) { thread ->
                            ArticleCommentItem(
                                thread, votes, onImageClick, onMoreClicked, onViewReplies,
                                showDivider = !showSectionBreak || thread.mainComment.id != hotComments.last().mainComment.id,
                                blockedUserIds = blockedUserIds,
                                pendingUnblockUserIds = pendingUnblockUserIds,
                                onUnblockUser = onUnblockUser,
                                onReplyClick = onReplyClick,
                            )
                        }
                        if (hasNormal) {
                            item(key = "normal-comments-heading", contentType = "normal-heading") {
                                NormalCommentsHeader(showSectionBreak)
                            }
                        }
                    }
                },
                content = {
                    when (bodyState) {
                        CommentsBodyState.Loading -> item(key = "comments-loading", contentType = "body-loading") {
                            CommentsLoading(Modifier.fillParentMaxSize())
                        }
                        is CommentsBodyState.Error -> item(key = "comments-initial-error", contentType = "body-error") {
                            CommentsInitialError(
                                message = bodyState.error.newsErrorMessage(),
                                onRetry = { if (hasCommentsSession) comments.retry() else onLoadComments() },
                                modifier = Modifier.fillParentMaxSize(),
                            )
                        }
                        CommentsBodyState.Empty -> item(key = "comments-empty", contentType = "body-empty") {
                            CommentsEmptyState(Modifier.fillParentMaxSize())
                        }
                        CommentsBodyState.Content -> {
                            items(
                                count = localThreads.size + commentsSnapshot.size,
                                contentType = { "comment" },
                                key = { index ->
                                    // Keys must stay stable while Paging replaces its snapshot, so
                                    // they are derived from the captured snapshot, never the live one.
                                    (localThreads.getOrNull(index)
                                        ?: commentsSnapshot.items.getOrNull(index - localThreads.size))?.mainComment?.id
                                        ?.let { "normal-$it" }
                                        ?: "normal-placeholder-$index"
                                },
                            ) { index ->
                                // Report the viewport only while this row still belongs to the
                                // presented snapshot; a replacement snapshot may be shorter.
                                val remoteIndex = index - localThreads.size
                                if (remoteIndex >= 0 && comments.itemSnapshotList === commentsSnapshot) {
                                    comments[remoteIndex]
                                }
                                val presented = localThreads.getOrNull(index)
                                    ?: commentsSnapshot.items.getOrNull(remoteIndex)
                                        ?.takeUnless { it.mainComment.id in hotIds }
                                        ?.let(mutations::applyThread)
                                presented?.let { thread ->
                                    ArticleCommentItem(
                                        thread, votes, onImageClick, onMoreClicked, onViewReplies,
                                        onReplyClick = onReplyClick, blockedUserIds = blockedUserIds,
                                        pendingUnblockUserIds = pendingUnblockUserIds, onUnblockUser = onUnblockUser,
                                    )
                                }
                            }
                        }
                    }
                },
                footer = {
                    if (bodyState == CommentsBodyState.Content) {
                        when (val state = appendState) {
                            LoadState.Loading -> item(key = "comments-append-loading", contentType = "append-loading") {
                                CommentsAppendLoading()
                            }
                            is LoadState.Error -> item(key = "comments-append-error", contentType = "append-error") {
                                CommentsAppendError(state.error.newsErrorMessage(), onRetry = { comments.retry() })
                            }
                            is LoadState.NotLoading -> Unit
                        }
                    }
                },
            )
        }
    }
}

private sealed interface CommentsBodyState {
    data object Loading : CommentsBodyState
    data class Error(val error: DataError) : CommentsBodyState
    data object Empty : CommentsBodyState
    data object Content : CommentsBodyState
}

private fun resolveCommentsBodyState(
    commentsState: ArticleCommentsUiState,
    hasPresentedComments: Boolean,
    refreshState: LoadState,
    appendState: LoadState,
): CommentsBodyState = when {
    hasPresentedComments -> CommentsBodyState.Content
    commentsState.error != null -> CommentsBodyState.Error(commentsState.error)
    refreshState is LoadState.Error -> CommentsBodyState.Error(refreshState.error.commentDataError())
    commentsState.feed == null || commentsState.metadata == null || refreshState is LoadState.Loading ->
        CommentsBodyState.Loading
    appendState is LoadState.Error -> CommentsBodyState.Error(appendState.error.commentDataError())
    refreshState is LoadState.NotLoading && appendState is LoadState.NotLoading && appendState.endOfPaginationReached ->
        CommentsBodyState.Empty
    // Empty filtered pages can still be followed by visible comments.
    else -> CommentsBodyState.Loading
}

private fun Throwable.commentDataError(): DataError = (this as? DataException)?.error ?: DataError.Unknown
