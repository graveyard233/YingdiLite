package com.graveyard.feature.news.ui.articleDetail.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.graveyard.core.data.result.DataException
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.repository.LocalBlocklistState
import com.graveyard.core.designsystem.component.CommonList
import com.graveyard.core.designsystem.component.comment.CommentBlocklistGate
import com.graveyard.core.designsystem.component.comment.CommentsAppendError
import com.graveyard.core.designsystem.component.comment.CommentsRefreshError
import com.graveyard.core.designsystem.component.comment.RepliesAppendLoading
import com.graveyard.core.designsystem.component.comment.RepliesEmptyState
import com.graveyard.core.designsystem.component.comment.RepliesHeader
import com.graveyard.core.designsystem.component.comment.RepliesScaffold
import com.graveyard.core.designsystem.component.comment.RepliesSkeleton
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentReplyOrder
import com.graveyard.feature.news.ui.articleDetail.component.ArticleThreadCommentItem
import com.graveyard.feature.news.ui.newsList.component.NewsErrorState
import com.graveyard.feature.news.ui.newsList.component.newsErrorMessage
import com.graveyard.feature.news.viewmodel.ArticleRepliesUiState
import com.graveyard.feature.news.viewmodel.CommentVoteUiState
import com.graveyard.feature.news.viewmodel.CommentMutationState
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_replies_load_failed
import yingdilite.feature.news.generated.resources.article_replies_refresh_failed

@Composable
internal fun ArticleRepliesPage(
    mutations: CommentMutationState,
    localBlocklist: LocalBlocklistState,
    pendingUnblockUserIds: Set<Long>,
    onRetryLocalBlocklist: () -> Unit,
    onUnblockUser: (Long) -> Unit,
    commentId: Long,
    state: ArticleRepliesUiState,
    replies: LazyPagingItems<Comment>,
    listState: LazyListState,
    onBack: () -> Unit,
    onLoad: () -> Unit,
    onOrderSelected: (CommentReplyOrder) -> Unit,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onLikeClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onDislikeClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onMoreClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onReplyClick: (Comment, Long) -> Unit = { _, _ -> },
    composerVisible: Boolean = false,
    commentActionsVisible: Boolean = false,
    voteStates: Map<Long, CommentVoteUiState> = emptyMap(),
    snackbarHostState: SnackbarHostState,
) {
    val root = state.metadata?.mainComment?.let(mutations::applyComment)
    val blockedUserIds = localBlocklist.snapshot?.blockedUserIds.orEmpty()
    val snapshot = replies.itemSnapshotList
    val remoteIds = snapshot.items.mapTo(mutableSetOf()) { it.id }
    val localReplies = if (state.order == CommentReplyOrder.Descending) {
        mutations.newReplies[commentId].orEmpty().filter { it.id !in remoteIds }.map(mutations::applyComment)
    } else emptyList()
    val presentedCount = localReplies.size + snapshot.size
    val refresh = replies.loadState.refresh
    val append = replies.loadState.append
    val hasReplies = presentedCount > 0
    val error = state.error ?: (refresh as? LoadState.Error)?.let {
        (it.error as? DataException)?.error ?: DataError.Unknown
    }
    // A filtered page can be empty while Paging is still looking for visible replies.
    val exhausted = refresh is LoadState.NotLoading &&
        append is LoadState.NotLoading && append.endOfPaginationReached
    val retry = { if (state.feed == null) onLoad() else replies.retry() }
    RepliesScaffold(
        listState = listState,
        replyCount = root?.replyNum,
        onBack = onBack,
        showReplyBar = root != null && localBlocklist.isLoaded && root.author.id !in blockedUserIds,
        modifier = Modifier.blur(if (commentActionsVisible) 24.dp else 0.dp),
        composerVisible = composerVisible,
        onReply = if (root != null && root.isVisible && !root.authorDelete) {
            { onReplyClick(root, root.id) }
        } else null,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { contentModifier ->
        CommentBlocklistGate(
            loaded = localBlocklist.isLoaded, failed = localBlocklist.error != null, onRetry = onRetryLocalBlocklist,
            modifier = contentModifier,
        ) {
            if (hasReplies && error != null) {
                CommentsRefreshError(retry, stringResource(Res.string.article_replies_refresh_failed))
            }
            CommonList(
                state = listState,
                isRefreshing = root != null && refresh is LoadState.Loading,
                onRefresh = { if (state.feed == null) onLoad() else replies.refresh() },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                header = {
                    if (root != null) {
                        item(key = "root", contentType = "root") {
                            ArticleThreadCommentItem(
                                root, root.id, state.metadata?.isManager == true, true,
                                onImageClick, onLikeClicked, onDislikeClicked, onMoreClicked, voteStates, onReplyClick,
                                isBlocked = root.author.id in blockedUserIds,
                                unblockPending = root.author.id in pendingUnblockUserIds, onUnblockUser = onUnblockUser,
                            )
                        }
                        item(key = "reply-heading", contentType = "heading") {
                            RepliesHeader(
                                count = root.replyNum,
                                ascending = state.order == CommentReplyOrder.Ascending,
                                onToggleOrder = {
                                    onOrderSelected(
                                        if (state.order == CommentReplyOrder.Ascending) CommentReplyOrder.Descending
                                        else CommentReplyOrder.Ascending,
                                    )
                                },
                            )
                        }
                    }
                },
                content = {
                    when {
                        !hasReplies && error != null -> item(key = "initial-error", contentType = "error") {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                NewsErrorState(stringResource(Res.string.article_replies_load_failed), error.newsErrorMessage(), retry)
                            }
                        }
                        hasReplies -> items(
                            count = presentedCount,
                            key = { index -> (localReplies.getOrNull(index)
                                ?: snapshot.items.getOrNull(index - localReplies.size))?.id?.let { "reply-$it" } ?: "placeholder-$index" },
                            contentType = { "reply" },
                        ) { index ->
                            val remoteIndex = index - localReplies.size
                            if (remoteIndex >= 0 && replies.itemSnapshotList === snapshot) replies[remoteIndex]
                            val presented = localReplies.getOrNull(index)
                                ?: snapshot.items.getOrNull(remoteIndex)?.let(mutations::applyComment)
                            presented?.let { reply ->
                                ArticleThreadCommentItem(
                                    reply, commentId, false, false,
                                    onImageClick, onLikeClicked, onDislikeClicked, onMoreClicked, voteStates, onReplyClick,
                                    isBlocked = reply.author.id in blockedUserIds,
                                    unblockPending = reply.author.id in pendingUnblockUserIds, onUnblockUser = onUnblockUser,
                                )
                            }
                        }
                        append is LoadState.Error -> item(key = "filtered-append-error", contentType = "error") {
                            CommentsAppendError(append.error.newsErrorMessage(), retry)
                        }
                        root != null && refresh !is LoadState.Loading && append is LoadState.Loading ->
                            item(key = "filtered-append-loading", contentType = "append-loading") {
                                RepliesAppendLoading()
                            }
                        root != null && exhausted -> item(key = "empty", contentType = "empty") {
                            RepliesEmptyState()
                        }
                        else -> item(key = "loading", contentType = "loading") { RepliesSkeleton() }
                    }
                },
                footer = {
                    if (hasReplies) when (append) {
                        is LoadState.Loading -> item(key = "append-loading", contentType = "append-loading") {
                            RepliesAppendLoading()
                        }
                        is LoadState.Error -> item(key = "append-error", contentType = "append-error") {
                            CommentsAppendError(append.error.newsErrorMessage(), retry)
                        }
                        is LoadState.NotLoading -> Unit
                    }
                },
            )
        }
    }
}
