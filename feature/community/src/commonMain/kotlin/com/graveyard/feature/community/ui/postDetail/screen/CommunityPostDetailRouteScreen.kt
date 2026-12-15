package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.core.designsystem.webview.article.ArticleScanningCardOpen
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.news.ArticleCommentThread
import com.graveyard.feature.community.navigation.LocalCommunityPresentation
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostDetailViewModel
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** 长文直接在社区页面内组合共享富文本组件；导航和评论组件由装配层传入。 */
@Composable
fun CommunityPostDetailRouteScreen(
    postId: Long,
    title: String,
    rawType: Int,
    interactive: Boolean,
    onBack: () -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
    onDeckClick: (Game, Long) -> Unit,
    onDeckLinkClick: (type: String?, game: String?, id: String?) -> Unit = { _, _, _ -> },
    onCardOpen: (id: String, title: String) -> Unit = { _, _ -> },
    onCommunityPostOpen: (id: String, title: String) -> Unit = { _, _ -> },
    onScanningCardOpen: (ArticleScanningCardOpen) -> Unit = {},
    commentItem: @Composable (ArticleCommentThread) -> Unit,
) {
    val viewModel = koinViewModel<CommunityPostDetailViewModel> { parametersOf(postId) }
    val result by viewModel.result.collectAsState()
    val session by viewModel.comments.collectAsState()
    val blocklist by viewModel.blocklist.collectAsState()
    val presentation = LocalCommunityPresentation.current.copy(interactive = interactive)
    // 分页收集器和两个滚动位置留在布局分支之外，展开或折叠窗口时不会重建请求。
    val comments = session.feed?.comments?.collectAsLazyPagingItems()
    val metadata = session.feed?.state?.collectAsState()?.value?.metadata
    val bodyList = rememberLazyListState()
    val commentsList = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // 只移动平台 WebView，避免在窗口切换时重新加载长文。
    val webContentHost = remember { movableContentOf<@Composable () -> Unit> { content -> content() } }
    CommunityPostPaneHost(
        presentation = presentation,
        onLoadComments = { viewModel.loadComments() },
        body = { visible, openComments ->
            CommunityPostDetailPage(
                postId = postId,
                title = title,
                rawType = rawType,
                result = result,
                list = bodyList,
                presentation = presentation,
                onBack = onBack,
                openComments = openComments,
                retry = viewModel::loadDetail,
                onImageClick = onImageClick,
                onDeckClick = onDeckClick,
                onDeckLinkClick = onDeckLinkClick,
                onCardOpen = onCardOpen,
                onCommunityPostOpen = onCommunityPostOpen,
                onScanningCardOpen = onScanningCardOpen,
                readingState = viewModel.readingState,
                contentVisible = visible && interactive,
                webContentHost = webContentHost,
            )
        },
        comments = { backToBody ->
            CommunityPostCommentsPage(
                session.order, comments, metadata, commentsList, blocklist, presentation,
                onBack = backToBody,
                onRetryBlocklist = { viewModel.retryBlocklist() },
                onOrder = { order ->
                    if (interactive && session.order != order) {
                        scope.launch { commentsList.scrollToItem(0) }
                        viewModel.loadComments(order)
                    }
                },
                commentItem = commentItem,
            )
        },
    )
}
