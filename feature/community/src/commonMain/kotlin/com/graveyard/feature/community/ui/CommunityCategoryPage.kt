package com.graveyard.feature.community.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.itemKey
import com.graveyard.core.designsystem.component.CommonList
import com.graveyard.core.model.community.CommunityPost
import com.graveyard.core.model.community.CommunityPostOrder
import com.graveyard.core.model.community.CommunityTopPost
import com.graveyard.feature.community.ui.component.CommunityEmptyState
import com.graveyard.feature.community.ui.component.CommunityErrorState
import com.graveyard.feature.community.ui.component.CommunityOrderBar
import com.graveyard.feature.community.ui.component.CommunityPagingFooter
import com.graveyard.feature.community.ui.component.CommunityPinnedErrorCard
import com.graveyard.feature.community.ui.component.CommunityPinnedSection
import com.graveyard.feature.community.ui.component.CommunityPostCard
import com.graveyard.feature.community.ui.component.CommunityRefreshFailureBar
import com.graveyard.feature.community.ui.component.CommunitySkeletonScreen
import com.graveyard.feature.community.ui.component.communityErrorMessage
import com.graveyard.feature.community.viewmodel.CommunityContentState
import com.graveyard.feature.community.viewmodel.CommunityTagUiState
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_list_error
import yingdilite.feature.community.generated.resources.community_refresh_error
import kotlin.time.Clock

@Composable
internal fun CommunityCategoryPage(
    tag: CommunityTagUiState,
    presenter: CommunityPostPresenter,
    isCurrentPage: () -> Boolean,
    onRefreshTopPosts: () -> Unit,
    onSelectOrder: (CommunityPostOrder) -> Unit,
    onCopyDeckCode: (String) -> Unit,
    onPostClick: (CommunityPost) -> Unit = {},
    onTopPostClick: (CommunityTopPost) -> Unit = {},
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
            val errorMessage = (refresh as? LoadState.Error)?.error?.communityErrorMessage()
                ?: stringResource(Res.string.community_list_error)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CommunityErrorState(
                    title = stringResource(Res.string.community_list_error),
                    message = errorMessage,
                    onRetry = {
                        if (isCurrentPage()) {
                            if (tag.topPosts?.error != null) onRefreshTopPosts()
                            posts.retry()
                        }
                    },
                )
            }
            return
        }
        CommunityContentState.Content -> SideEffect { presenter.hasPresentedContent = true }
    }

    val nowEpochSeconds = Clock.System.now().epochSeconds
    val top = tag.topPosts
    val refreshError = (refresh as? LoadState.Error)?.error
    var refreshErrorDismissed by remember(refreshError) { mutableStateOf(false) }
    var pinnedExpanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (refreshError != null && !refreshErrorDismissed) {
            CommunityRefreshFailureBar(
                message = stringResource(Res.string.community_refresh_error),
                onRetry = retryPosts,
                onDismiss = { refreshErrorDismissed = true },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
            )
        }

        CommonList(
            state = listState,
            isRefreshing = refresh is LoadState.Loading || top?.isLoading == true,
            onRefresh = {
                if (isCurrentPage() && posts.loadState.refresh !is LoadState.Loading) {
                    onRefreshTopPosts()
                    posts.refresh()
                }
            },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            header = {
                val pinnedItems = top?.items.orEmpty()
                if (pinnedItems.isNotEmpty()) {
                    item(key = "pinned-section", contentType = "pinned") {
                        CommunityPinnedSection(
                            posts = pinnedItems,
                            expanded = pinnedExpanded,
                            onToggleExpand = {
                                if (isCurrentPage()) pinnedExpanded = !pinnedExpanded
                            },
                            onPostClick = { topPost ->
                                if (isCurrentPage()) onTopPostClick(topPost)
                            },
                        )
                    }
                }
                if (top?.error != null) {
                    item(key = "pinned-error", contentType = "pinned-error") {
                        CommunityPinnedErrorCard(
                            onRetry = { if (isCurrentPage()) onRefreshTopPosts() },
                        )
                    }
                }
                item(key = "order", contentType = "order") {
                    CommunityOrderBar(
                        order = tag.order,
                        onSelectOrder = onSelectOrder,
                    )
                }
            },
            content = {
                if (posts.itemCount == 0 && refresh is LoadState.NotLoading) {
                    item(key = "empty", contentType = "status") {
                        CommunityEmptyState()
                    }
                }
                items(
                    count = posts.itemCount,
                    key = posts.itemKey { "post-${it.id}" },
                    contentType = { index ->
                        val item = posts.peek(index)
                        when {
                            item == null -> "post-placeholder"
                            item.rawType == 12 || item.rawType == 13 -> "post-article-banner"
                            item.deck != null -> "post-deck"
                            else -> "post-standard"
                        }
                    },
                ) { index ->
                    posts[index]?.let { post ->
                        CommunityPostCard(
                            post = post,
                            nowEpochSeconds = nowEpochSeconds,
                            onClick = { if (isCurrentPage()) onPostClick(post) },
                            onCopyDeckCode = { code ->
                                if (isCurrentPage()) onCopyDeckCode(code)
                            },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            },
            footer = {
                if (posts.itemCount > 0 && refresh is LoadState.NotLoading) {
                    item(key = "append-footer", contentType = "status") {
                        CommunityPagingFooter(
                            state = posts.loadState.append,
                            onRetry = retryPosts,
                        )
                    }
                }
            },
        )
    }
}

@Composable
internal fun CommunityLoading() {
    CommunitySkeletonScreen()
}
