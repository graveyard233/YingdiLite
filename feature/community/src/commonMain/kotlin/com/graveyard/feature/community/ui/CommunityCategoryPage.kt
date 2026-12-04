package com.graveyard.feature.community.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.itemKey
import com.graveyard.core.designsystem.component.CommonList
import com.graveyard.core.model.community.CommunityPostOrder
import com.graveyard.feature.community.viewmodel.CommunityContentState
import com.graveyard.feature.community.viewmodel.CommunityTagUiState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_append_error
import yingdilite.feature.community.generated.resources.community_empty
import yingdilite.feature.community.generated.resources.community_hot
import yingdilite.feature.community.generated.resources.community_latest
import yingdilite.feature.community.generated.resources.community_list_error
import yingdilite.feature.community.generated.resources.community_pinned
import yingdilite.feature.community.generated.resources.community_refresh_error
import yingdilite.feature.community.generated.resources.community_retry
import yingdilite.feature.community.generated.resources.community_top_error

@Composable
internal fun CommunityCategoryPage(
    tag: CommunityTagUiState,
    presenter: CommunityPostPresenter,
    isCurrentPage: () -> Boolean,
    onRefreshTopPosts: () -> Unit,
    onSelectOrder: (CommunityPostOrder) -> Unit,
) {
    val posts = presenter.items
    val refresh = posts.loadState.refresh
    val listState = rememberLazyListState()
    val retryPosts: () -> Unit = { if (isCurrentPage()) posts.retry() }
    when (tag.contentState(refresh, presenter.hasPresentedContent)) {
        CommunityContentState.Loading -> {
            CommunityLoading()
            return
        }
        CommunityContentState.ListError -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                RetryNotice(Res.string.community_list_error, retryPosts)
            }
            return
        }
        CommunityContentState.Content -> SideEffect { presenter.hasPresentedContent = true }
    }

    val top = tag.topPosts
    CommonList(
        state = listState,
        isRefreshing = refresh is LoadState.Loading || top?.isLoading == true,
        onRefresh = {
            if (isCurrentPage() && posts.loadState.refresh !is LoadState.Loading) {
                onRefreshTopPosts()
                posts.refresh()
            }
        },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        header = {
            if (!top?.items.isNullOrEmpty()) {
                item(key = "pinned-heading") {
                    Text(stringResource(Res.string.community_pinned), style = MaterialTheme.typography.labelLarge)
                }
            }
            items(top?.items.orEmpty(), key = { "pinned-${it.id}" }) { post ->
                CommunityPostTitleRow(post.title)
            }
            if (top?.error != null) {
                item(key = "pinned-error") {
                    RetryNotice(Res.string.community_top_error) {
                        if (isCurrentPage()) onRefreshTopPosts()
                    }
                }
            }
            item(key = "order") { OrderSelector(tag.order, onSelectOrder) }
            if (refresh is LoadState.Error) {
                item(key = "refresh-error") { RetryNotice(Res.string.community_refresh_error, retryPosts) }
            }
        },
        content = {
            if (posts.itemCount == 0 && refresh is LoadState.NotLoading) {
                item(key = "empty") { Text(stringResource(Res.string.community_empty)) }
            }
            items(count = posts.itemCount, key = posts.itemKey { "post-${it.id}" }) { index ->
                posts[index]?.let { CommunityPostTitleRow(it.title) }
            }
        },
        footer = {
            if (refresh is LoadState.NotLoading) {
                when (posts.loadState.append) {
                    LoadState.Loading -> item(key = "append") {
                        Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is LoadState.Error -> item(key = "append") {
                        RetryNotice(Res.string.community_append_error, retryPosts)
                    }
                    is LoadState.NotLoading -> Unit
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderSelector(order: CommunityPostOrder, onSelect: (CommunityPostOrder) -> Unit) {
    SingleChoiceSegmentedButtonRow {
        SegmentedButton(
            selected = order == CommunityPostOrder.Created,
            onClick = { onSelect(CommunityPostOrder.Created) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        ) { Text(stringResource(Res.string.community_latest)) }
        SegmentedButton(
            selected = order == CommunityPostOrder.Hot,
            onClick = { onSelect(CommunityPostOrder.Hot) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        ) { Text(stringResource(Res.string.community_hot)) }
    }
}

@Composable
private fun CommunityPostTitleRow(title: String) {
    Text(
        text = title,
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun RetryNotice(message: StringResource, onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(message), modifier = Modifier.weight(1f))
        TextButton(onClick = onRetry) { Text(stringResource(Res.string.community_retry)) }
    }
}

@Composable
internal fun CommunityLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
