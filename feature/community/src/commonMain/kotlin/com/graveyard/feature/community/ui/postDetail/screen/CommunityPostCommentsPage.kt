package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import com.graveyard.core.designsystem.component.BackToTopButton
import com.graveyard.core.designsystem.component.CommonList
import com.graveyard.core.designsystem.component.comment.CommentBlocklistGate
import com.graveyard.core.designsystem.component.comment.CommentsEmptyState
import com.graveyard.core.designsystem.component.comment.CommentsInitialError
import com.graveyard.core.designsystem.component.comment.CommentsLoading
import com.graveyard.core.designsystem.component.comment.CommentsRefreshError
import com.graveyard.core.designsystem.component.comment.CommentsScaffold
import com.graveyard.core.designsystem.component.comment.HotCommentsHeader
import com.graveyard.core.designsystem.component.comment.NormalCommentsHeader
import com.graveyard.core.designsystem.component.comment.commentsListPadding
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.feature.community.navigation.CommunityPresentation
import com.graveyard.feature.community.ui.component.communityErrorMessage
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentBlocklist
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentItem
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentOrderMenu
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentSections
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentActionsBinding
import com.graveyard.feature.community.ui.postDetail.component.CommunityPostBottomBarHeight
import com.graveyard.feature.community.ui.postDetail.component.PostBackButton
import com.graveyard.feature.community.ui.postDetail.component.commentAppendItems
import com.graveyard.feature.community.ui.postDetail.component.normalCommentItems
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_comments_to_top

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommunityPostCommentsPage(
    order: CommentOrder,
    sections: CommunityCommentSections?,
    list: LazyListState,
    blocklist: CommunityCommentBlocklist,
    commentActions: CommunityCommentActionsBinding,
    presentation: CommunityPresentation,
    contentVisible: Boolean,
    commentsFocus: FocusRequester,
    toolbarCollapsedFraction: Float,
    onBack: () -> Unit,
    onOrder: (CommentOrder) -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
    onViewReplies: (Long) -> Unit,
) {
    // 首项整项滚出视口才出现回顶按钮：既和顶栏底色切换点（精确到顶，!canScrollBackward）错开，
    // 也让下拉刷新回弹和顶部 overscroll 不会把按钮抖出来。
    val canReturnToTop by remember(list) {
        derivedStateOf { list.firstVisibleItemIndex > 0 }
    }
    val controlsEnabled = presentation.interactive && contentVisible
    CommentsScaffold(
        listState = list,
        navigationIcon = { if (!presentation.panesSideBySide) PostBackButton(onBack) },
        topBarActions = {
            CommunityCommentOrderMenu(
                order = order,
                enabled = controlsEnabled,
                onOrder = onOrder,
                modifier = Modifier.focusRequester(commentsFocus),
            )
        },
    ) { contentModifier ->
        Box(contentModifier) {
            CommentBlocklistGate(
                loaded = blocklist.state.isLoaded,
                failed = blocklist.state.error != null,
                onRetry = blocklist.onRetry,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (sections == null) {
                    // 详情尚未就绪或共享分页尚未创建。
                    CommentsLoading(Modifier.fillMaxSize())
                } else {
                    CommentList(
                        sections = sections,
                        prefetch = controlsEnabled,
                        blocklist = blocklist,
                        commentActions = commentActions.forPane(presentation.interactive),
                        list = list,
                        interactive = controlsEnabled,
                        onImageClick = onImageClick,
                        onViewReplies = onViewReplies.takeIf { controlsEnabled },
                    )
                }
            }
            // Host 已消费底部安全区。只移动浮层，避免底栏伸缩时改变列表视口。
            val visibleBarHeight = CommunityPostBottomBarHeight * (1f - toolbarCollapsedFraction)
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd)
                    .padding(bottom = visibleBarHeight)
                    .consumeWindowInsets(PaddingValues(bottom = visibleBarHeight))
                    .imePadding()
                    .padding(end = 16.dp, bottom = 16.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shadowElevation = 6.dp,
            ) {
                BackToTopButton(
                    listState = list,
                    visible = canReturnToTop,
                    contentDescription = stringResource(Res.string.community_comments_to_top),
                    enabled = controlsEnabled,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.CommentList(
    sections: CommunityCommentSections,
    prefetch: Boolean,
    blocklist: CommunityCommentBlocklist,
    commentActions: CommunityCommentActionsBinding,
    list: LazyListState,
    interactive: Boolean,
    onImageClick: (List<String>, Int) -> Unit,
    onViewReplies: ((Long) -> Unit)?,
) {
    val comments = sections.comments
    val hot = sections.hot
    val hasNormal = sections.hasNormal
    val hasContent = sections.hasContent
    val refresh = comments.loadState.refresh
    val initialError = if (!hasContent) sections.initialError else null

    if (hasContent && refresh is LoadState.Error) {
        CommentsRefreshError(onRetry = comments::retry)
    }
    CommonList(
        state = list,
        isRefreshing = hasContent && refresh is LoadState.Loading,
        onRefresh = { if (interactive) comments.refresh() },
        modifier = Modifier.weight(1f),
        contentPadding = commentsListPadding(CommunityPostBottomBarHeight),
        header = {
            if (hot.isNotEmpty()) {
                item(key = "hot-comments-heading", contentType = "hot-heading") {
                    HotCommentsHeader(hot.size)
                }
                items(hot, key = { "hot-${it.mainComment.id}" }, contentType = { "comment" }) { thread ->
                    CommunityCommentItem(
                        thread, blocklist, commentActions, onImageClick, onViewReplies,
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
                hasContent -> normalCommentItems(sections, "", prefetch, blocklist, commentActions, onImageClick, onViewReplies)
                initialError != null -> item(key = "comments-initial-error") {
                    CommentsInitialError(
                        message = initialError.error.communityErrorMessage(),
                        onRetry = comments::retry,
                        modifier = Modifier.fillParentMaxSize(),
                    )
                }
                sections.exhausted -> item(key = "comments-empty") {
                    CommentsEmptyState(Modifier.fillParentMaxSize())
                }
                else -> item(key = "comments-loading") {
                    CommentsLoading(Modifier.fillParentMaxSize())
                }
            }
        },
        footer = {
            if (hasContent) commentAppendItems(sections, "")
        },
    )
}
