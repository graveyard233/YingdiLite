package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.core.data.repository.LocalBlocklistSnapshot
import com.graveyard.core.data.repository.LocalBlocklistState
import com.graveyard.core.designsystem.component.CommonList
import com.graveyard.core.designsystem.component.comment.CommentBlocklistGate
import com.graveyard.core.designsystem.component.comment.CommentThreadItem
import com.graveyard.core.designsystem.component.comment.CommentsAppendError
import com.graveyard.core.designsystem.component.comment.CommentsRefreshError
import com.graveyard.core.designsystem.component.comment.RepliesAppendLoading
import com.graveyard.core.designsystem.component.comment.RepliesEmptyState
import com.graveyard.core.designsystem.component.comment.RepliesHeader
import com.graveyard.core.designsystem.component.comment.RepliesScaffold
import com.graveyard.core.designsystem.component.comment.RepliesSkeleton
import com.graveyard.core.designsystem.theme.AppTheme
import com.graveyard.core.model.author.Author
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentRepliesMetadata
import com.graveyard.core.model.comment.CommentReplyOrder
import com.graveyard.core.data.comment.CommentMutationState
import com.graveyard.core.model.comment.CommentVote
import com.graveyard.feature.community.ui.component.CommunityErrorState
import com.graveyard.feature.community.ui.component.communityErrorMessage
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentBlocklist
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentActionsBinding
import com.graveyard.feature.community.ui.postDetail.component.toCommentUi
import kotlinx.coroutines.flow.MutableStateFlow
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_replies_load_failed
import yingdilite.feature.community.generated.resources.community_replies_refresh_failed

@Composable
internal fun CommunityPostRepliesPage(
    metadata: CommentRepliesMetadata?,
    mutations: CommentMutationState = CommentMutationState(),
    replies: LazyPagingItems<Comment>,
    order: CommentReplyOrder,
    list: LazyListState,
    blocklist: CommunityCommentBlocklist,
    commentActions: CommunityCommentActionsBinding = CommunityCommentActionsBinding(),
    interactive: Boolean,
    snackbarHost: @Composable () -> Unit,
    onBack: () -> Unit,
    onToggleOrder: () -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
    onReplyRoot: (() -> Unit)? = null,
) {
    val root = metadata?.mainComment?.let(mutations::applyComment)?.let(commentActions.deletions::applyComment)
    val blocked = blocklist.blockedUserIds
    val snapshot = replies.itemSnapshotList
    val refresh = replies.loadState.refresh
    val append = replies.loadState.append
    val retry = { if (interactive) replies.retry() }
    RepliesScaffold(
        listState = list,
        replyCount = root?.replyNum,
        onBack = onBack,
        snackbarHost = snackbarHost,
        showReplyBar = root != null && root.isVisible && !root.authorDelete && root.id !in commentActions.deletions.deletedIds &&
            root.id !in commentActions.deletions.pendingIds && blocklist.state.isLoaded && root.author.id !in blocked,
        onReply = onReplyRoot,
    ) { contentModifier ->
        CommentBlocklistGate(
            loaded = blocklist.state.isLoaded,
            failed = blocklist.state.error != null,
            onRetry = blocklist.onRetry,
            modifier = contentModifier,
        ) {
            if (root != null && refresh is LoadState.Error) {
                CommentsRefreshError(retry, stringResource(Res.string.community_replies_refresh_failed))
            }
            CommonList(
                state = list,
                isRefreshing = root != null && refresh is LoadState.Loading,
                onRefresh = if (interactive) replies::refresh else null,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                header = {
                    if (root != null) {
                        item(key = "root", contentType = "root") {
                            CommentThreadItem(
                                comment = root.toCommentUi(),
                                parentCommentId = root.id,
                                isManager = metadata?.isManager == true,
                                isRoot = true,
                                onImageClick = onImageClick,
                                voteStates = commentActions.states,
                                actions = commentActions.actions { root },
                                blockedUserIds = blocked,
                                pendingUnblockUserIds = blocklist.pendingUserIds,
                                onUnblockUser = blocklist.onUnblock,
                            )
                        }
                        item(key = "reply-heading", contentType = "heading") {
                            RepliesHeader(
                                count = root.replyNum,
                                ascending = order == CommentReplyOrder.Ascending,
                                onToggleOrder = onToggleOrder,
                                enabled = interactive,
                            )
                        }
                    }
                },
                content = {
                    when {
                        // 只有从未成功加载过主评论时，才以整页错误或骨架屏替换内容。
                        root == null && refresh is LoadState.Error -> item(key = "initial-error") {
                            CommunityErrorState(
                                stringResource(Res.string.community_replies_load_failed),
                                refresh.error.communityErrorMessage(),
                                retry,
                            )
                        }
                        root == null -> item(key = "loading") { RepliesSkeleton() }
                        snapshot.isNotEmpty() || mutations.newReplies[root.id].orEmpty().isNotEmpty() -> {
                            val remoteRows = snapshot.items
                            val remoteIds = remoteRows.mapTo(mutableSetOf()) { it.id }
                            val added = mutations.newReplies[root.id].orEmpty().filter { it.id !in remoteIds }
                            val descending = order == CommentReplyOrder.Descending
                            val localRows = when {
                                descending -> added
                                append is LoadState.NotLoading && append.endOfPaginationReached -> added.reversed()
                                else -> emptyList()
                            }
                            val rows = if (descending) localRows + remoteRows else remoteRows + localRows
                            val remoteStart = if (descending) localRows.size else 0
                            items(
                                count = rows.size,
                                key = { index -> "reply-${rows[index].id}" },
                                contentType = { "reply" },
                            ) { index ->
                                val current = rows[index]
                                val remoteIndex = index - remoteStart
                                if (interactive && remoteIndex in remoteRows.indices && replies.itemSnapshotList === snapshot) {
                                    replies[remoteIndex]
                                }
                                val reply = mutations.applyComment(current).let(commentActions.deletions::applyComment)
                                CommentThreadItem(
                                    comment = reply.toCommentUi(),
                                    parentCommentId = root.id,
                                    isManager = false,
                                    isRoot = false,
                                    onImageClick = onImageClick,
                                    voteStates = commentActions.states,
                                    actions = commentActions.actions { id -> reply.takeIf { it.id == id } },
                                    blockedUserIds = blocked,
                                    pendingUnblockUserIds = blocklist.pendingUserIds,
                                    onUnblockUser = blocklist.onUnblock,
                                )
                            }
                        }
                        // 整页不可见时仍可能有下一页，只有游标耗尽才显示空态。
                        refresh is LoadState.NotLoading && append is LoadState.NotLoading &&
                            append.endOfPaginationReached -> item(key = "empty") { RepliesEmptyState() }
                    }
                },
                footer = {
                    if (root != null && refresh !is LoadState.Loading) when (append) {
                        LoadState.Loading -> item(key = "append-loading") { RepliesAppendLoading() }
                        is LoadState.Error -> item(key = "append-error") {
                            CommentsAppendError(append.error.communityErrorMessage(), retry)
                        }
                        is LoadState.NotLoading -> Unit
                    }
                },
            )
        }
    }
}

@Preview(name = "单栏", widthDp = 360, heightDp = 720, locale = "zh")
@Preview(name = "并排回复栏", widthDp = 320, heightDp = 640, locale = "zh")
@Preview(name = "大字体", widthDp = 320, heightDp = 720, fontScale = 1.5f, locale = "zh")
@Composable
private fun CommunityPostRepliesPreview() {
    val root = remember {
        Comment(
            id = 1L, author = Author(id = 1L, username = "卡组研究员", level = 20),
            content = "这套卡组起手应该留哪些牌？", imageUrls = emptyList(),
            replyNum = 2, likeNum = 16, hateNum = 0, action = CommentVote.None,
            created = 1_797_500_000L, ipHome = "上海", receiverId = 0L, receiverName = "",
            authorDelete = false, isVisible = true,
        )
    }
    val replies = remember {
        val reply = root.copy(
            id = 2L, author = Author(id = 2L, username = "旅店常客"),
            replyNum = 0, content = "优先留低费随从。", receiverId = root.author.id,
            receiverName = root.author.username,
        )
        MutableStateFlow(PagingData.from(listOf(reply, reply.copy(id = 3L, authorDelete = true))))
    }
    AppTheme {
        CommunityPostRepliesPage(
            metadata = CommentRepliesMetadata(root, false),
            replies = replies.collectAsLazyPagingItems(),
            order = CommentReplyOrder.Descending,
            list = rememberLazyListState(),
            blocklist = CommunityCommentBlocklist(LocalBlocklistState(LocalBlocklistSnapshot(emptyList())), onRetry = {}),
            interactive = true,
            snackbarHost = {}, onBack = {}, onToggleOrder = {}, onImageClick = { _, _ -> },
        )
    }
}
