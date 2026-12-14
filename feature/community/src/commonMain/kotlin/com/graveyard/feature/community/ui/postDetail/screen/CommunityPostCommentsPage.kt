package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.graveyard.core.data.repository.LocalBlocklistState
import com.graveyard.core.model.news.ArticleCommentOrder
import com.graveyard.core.model.news.ArticleCommentThread
import com.graveyard.core.model.news.ArticleCommentsMetadata
import com.graveyard.feature.community.navigation.CommunityPresentation
import com.graveyard.feature.community.ui.component.CommunityErrorState
import com.graveyard.feature.community.ui.component.communityErrorMessage
import com.graveyard.feature.community.ui.postDetail.component.PostBackButton
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommunityPostCommentsPage(
    order: ArticleCommentOrder,
    comments: LazyPagingItems<ArticleCommentThread>?,
    metadata: ArticleCommentsMetadata?,
    list: LazyListState,
    blocklist: LocalBlocklistState,
    presentation: CommunityPresentation,
    onBack: () -> Unit,
    onRetryBlocklist: () -> Unit,
    onOrder: (ArticleCommentOrder) -> Unit,
    commentItem: @Composable (ArticleCommentThread) -> Unit,
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(Res.string.community_comments)) },
            navigationIcon = { if (!presentation.panesSideBySide) PostBackButton(onBack) },
            actions = {
                var expanded by remember { mutableStateOf(false) }
                val hot = stringResource(Res.string.community_hot)
                val latest = stringResource(Res.string.community_latest)
                Box {
                    TextButton(enabled = presentation.interactive, onClick = { expanded = true }) {
                        Text((if (order == ArticleCommentOrder.Hot) hot else latest) + " ▾")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        ArticleCommentOrder.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(if (option == ArticleCommentOrder.Hot) hot else latest) },
                                onClick = {
                                    expanded = false
                                    onOrder(option)
                                },
                            )
                        }
                    }
                }
            },
        )
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            // 屏蔽名单未知时不展示用户内容，读取失败时优先沿用最后一次成功的快照。
            val blocked = blocklist.snapshot?.blockedUserIds
            when {
                blocked == null && blocklist.error != null -> CommunityErrorState(
                    stringResource(Res.string.community_blocklist_error),
                    stringResource(Res.string.community_error_generic), onRetryBlocklist,
                )
                blocked == null || comments == null -> CircularProgressIndicator()
                else -> CommentList(order, comments, metadata, blocked, list, commentItem)
            }
        }
    }
}

@Composable
private fun CommentList(
    order: ArticleCommentOrder,
    comments: LazyPagingItems<ArticleCommentThread>,
    metadata: ArticleCommentsMetadata?,
    blocked: Set<Long>,
    list: LazyListState,
    commentItem: @Composable (ArticleCommentThread) -> Unit,
) {
    val hot = remember(order, metadata, blocked) {
        if (order == ArticleCommentOrder.Hot) metadata?.hotComments.orEmpty()
            .filter { it.mainComment.isVisible && it.mainComment.author.id !in blocked }
            .distinctBy { it.mainComment.id }
        else emptyList()
    }
    val hotIds = remember(hot) { hot.mapTo(mutableSetOf()) { it.mainComment.id } }
    val refresh = comments.loadState.refresh
    val append = comments.loadState.append
    val snapshot = comments.itemSnapshotList
    val hasNormal = remember(snapshot, hotIds, blocked) {
        snapshot.items.any { it.mainComment.id !in hotIds && it.mainComment.author.id !in blocked }
    }
    val empty = !hasNormal && hot.isEmpty()
    when {
        empty && refresh is LoadState.Loading -> CircularProgressIndicator()
        empty && refresh is LoadState.Error -> CommentError(refresh, comments::retry)
        empty && append.endOfPaginationReached -> Text(stringResource(Res.string.community_comments_empty))
        else -> LazyColumn(Modifier.fillMaxSize(), state = list) {
            if (refresh is LoadState.Error) item { CommentError(refresh, comments::retry) }
            if (hot.isNotEmpty()) {
                item(key = "hot") { CommentSection(stringResource(Res.string.community_hot_comments)) }
                items(hot, key = { "hot-${it.mainComment.id}" }) { commentItem(it) }
                if (hasNormal) item(key = "normal") { CommentSection(stringResource(Res.string.community_all_comments)) }
            }
            // 即使整页都是热评或屏蔽用户，也要访问分页项，让 Paging 继续预取下一页。
            items(comments.itemCount, key = comments.itemKey { it.mainComment.id }) { index ->
                val thread = comments[index] ?: return@items
                if (thread.mainComment.id !in hotIds && thread.mainComment.author.id !in blocked) commentItem(thread)
            }
            when (append) {
                is LoadState.Error -> item { CommentError(append, comments::retry) }
                LoadState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                    }
                }
                is LoadState.NotLoading -> Unit
            }
        }
    }
}

@Composable
private fun CommentSection(label: String) {
    Text(label, Modifier.padding(16.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun CommentError(error: LoadState.Error, onRetry: () -> Unit) {
    CommunityErrorState(stringResource(Res.string.community_comments_error), error.error.communityErrorMessage(), onRetry)
}
