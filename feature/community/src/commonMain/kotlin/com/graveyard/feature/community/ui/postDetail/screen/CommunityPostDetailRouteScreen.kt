package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.core.designsystem.webview.RichContentReadingState
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.community.CommunityPostDetail
import com.graveyard.core.model.news.ArticleCommentThread
import com.graveyard.feature.community.navigation.LocalCommunityPresentation
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostDetailViewModel
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** 新闻组件由装配层传入，社区模块只依赖公共数据模型和阅读状态。 */
@Composable
fun CommunityPostDetailRouteScreen(
    postId: Long,
    title: String,
    rawType: Int,
    interactive: Boolean,
    onBack: () -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
    onDeckClick: (Game, Long) -> Unit,
    richContent: @Composable (CommunityPostDetail, String, RichContentReadingState, Boolean, (String) -> Unit) -> Unit,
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
    val moveWebView = remember { movableContentOf<@Composable () -> Unit> { content -> content() } }
    CommunityPostPaneHost(
        presentation = presentation,
        onLoadComments = { viewModel.loadComments() },
        body = { visible, openComments ->
            CommunityPostDetailPage(
                postId, title, rawType, result, bodyList, presentation, onBack, openComments,
                viewModel::loadDetail, onImageClick, onDeckClick,
            ) { post, html, copyCode ->
                // 只移动平台 WebView，避免在窗口切换时重新加载长文。
                moveWebView { richContent(post, html, viewModel.readingState, visible && interactive, copyCode) }
            }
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
