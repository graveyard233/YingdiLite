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
import androidx.compose.runtime.derivedStateOf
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
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.community.CommunityPost
import com.graveyard.core.model.community.CommunityPostOrder
import com.graveyard.core.model.community.CommunityTopPost
import com.graveyard.feature.community.ui.component.CommunityEmptyState
import com.graveyard.feature.community.ui.component.CommunityErrorState
import com.graveyard.feature.community.ui.component.CommunityListHorizontalPadding
import com.graveyard.feature.community.ui.component.CommunityOrderBar
import com.graveyard.feature.community.ui.component.CommunityPagingFooter
import com.graveyard.feature.community.ui.component.CommunityPinnedErrorCard
import com.graveyard.feature.community.ui.component.CommunityPinnedSection
import com.graveyard.feature.community.ui.component.CommunityPostCard
import com.graveyard.feature.community.ui.component.CommunityPostCardSkeleton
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
    listLikeCounts: Map<Long, Int>,
    listReplyCounts: Map<Long, Int>,
    isCurrentPage: () -> Boolean,
    onRefreshTopPosts: () -> Unit,
    onSelectOrder: (CommunityPostOrder) -> Unit,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onDeckClick: (game: Game, deckId: Long) -> Unit,
    onCopyDeckCode: (String) -> Unit,
    onPostClick: ((CommunityPost) -> Unit)?,
    onTopPostClick: ((CommunityTopPost) -> Unit)?,
) {
    val posts = presenter.items
    val refresh = posts.loadState.refresh
    val listState = rememberLazyListState()
    val retryPosts: () -> Unit = { if (isCurrentPage()) posts.retry() }

    val contentState = tag.contentState(refresh, presenter.hasPresentedContent)
    var hasShownHeader by rememberSaveable { mutableStateOf(false) }
    val refreshError = refresh as? LoadState.Error
    if (contentState == CommunityContentState.Content) {
        SideEffect {
            presenter.hasPresentedContent = true
            hasShownHeader = true
        }
    } else if (!hasShownHeader) {
        if (refreshError == null) {
            CommunityLoading()
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CommunityErrorState(
                    title = stringResource(Res.string.community_list_error),
                    message = refreshError.error.communityErrorMessage(),
                    onRetry = {
                        if (isCurrentPage()) {
                            if (tag.topPosts?.error != null) onRefreshTopPosts()
                            posts.retry()
                        }
                    },
                )
            }
        }
        return
    }

    val nowEpochSeconds = Clock.System.now().epochSeconds
    val top = tag.topPosts
    // 排序栏背景和底线占满列表宽度，只有内容项保留水平边距。
    val itemModifier = Modifier.padding(horizontal = CommunityListHorizontalPadding)
    var refreshErrorDismissed by remember(presenter, refreshError) { mutableStateOf(false) }
    var pinnedExpanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (contentState == CommunityContentState.Content && refreshError != null && !refreshErrorDismissed) {
            CommunityRefreshFailureBar(
                message = stringResource(Res.string.community_refresh_error),
                onRetry = retryPosts,
                onDismiss = { refreshErrorDismissed = true },
                modifier = itemModifier.padding(top = 8.dp, bottom = 2.dp),
            )
        }

        CommonList(
            state = listState,
            isRefreshing = (presenter.hasPresentedContent && refresh is LoadState.Loading) || top?.isLoading == true,
            onRefresh = {
                if (isCurrentPage() && posts.loadState.refresh !is LoadState.Loading) {
                    onRefreshTopPosts()
                    posts.refresh()
                }
            },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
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
                            onPostClick = onTopPostClick?.let { open ->
                                { topPost -> if (isCurrentPage()) open(topPost) }
                            },
                            modifier = itemModifier,
                        )
                    }
                }
                if (top?.error != null) {
                    item(key = "pinned-error", contentType = "pinned-error") {
                        CommunityPinnedErrorCard(
                            onRetry = { if (isCurrentPage()) onRefreshTopPosts() },
                            modifier = itemModifier,
                        )
                    }
                }
                stickyHeader(key = "order", contentType = "order") { orderIndex ->
                    val isPinned by remember(listState, orderIndex) {
                        derivedStateOf {
                            val layout = listState.layoutInfo
                            val header = layout.visibleItemsInfo.firstOrNull { it.index == orderIndex }
                            header != null && header.offset <= layout.viewportStartOffset
                        }
                    }
                    CommunityOrderBar(
                        order = tag.order,
                        isPinned = isPinned,
                        onSelectOrder = { order ->
                            if (isCurrentPage() && order != tag.order) {
                                // 吸顶后只回到普通帖起点，顶部仍可见时保持原位。
                                if (isPinned) {
                                    listState.requestScrollToItem(
                                        index = orderIndex,
                                        scrollOffset = listState.layoutInfo.beforeContentPadding,
                                    )
                                }
                                onSelectOrder(order)
                            }
                        },
                    )
                }
            },
            content = contentItems@{
                // 排序切换只替换普通帖，保持置顶区、排序控件和指示器动画连续。
                if (contentState == CommunityContentState.Loading) {
                    items(count = 3, contentType = { "order-loading" }) { index ->
                        CommunityPostCardSkeleton(includeMedia = index != 1, modifier = itemModifier)
                    }
                } else if (contentState == CommunityContentState.ListError && refreshError != null) {
                    item(key = "order-error", contentType = "status") {
                        CommunityErrorState(
                            title = stringResource(Res.string.community_list_error),
                            message = refreshError.error.communityErrorMessage(),
                            onRetry = retryPosts,
                            modifier = itemModifier.fillParentMaxHeight(),
                        )
                    }
                } else if (posts.itemCount == 0 && refresh is LoadState.NotLoading) {
                    item(key = "empty", contentType = "status") {
                        CommunityEmptyState(modifier = itemModifier.fillParentMaxHeight())
                    }
                }
                if (contentState != CommunityContentState.Content) return@contentItems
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
                        val updated = post.copy(
                            likeNum = listLikeCounts[post.id] ?: post.likeNum,
                            replyNum = listReplyCounts[post.id] ?: post.replyNum,
                        )
                        CommunityPostCard(
                            post = updated,
                            nowEpochSeconds = nowEpochSeconds,
                            onClick = onPostClick?.let { open ->
                                { if (isCurrentPage()) open(updated) }
                            },
                            onImageClick = { urls, imageIndex ->
                                if (isCurrentPage()) onImageClick(urls, imageIndex)
                            },
                            onDeckClick = { game, deckId ->
                                if (isCurrentPage()) onDeckClick(game, deckId)
                            },
                            onCopyDeckCode = { code ->
                                if (isCurrentPage()) onCopyDeckCode(code)
                            },
                            modifier = Modifier.animateItem().then(itemModifier),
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
                            modifier = itemModifier,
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
