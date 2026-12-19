package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.designsystem.webview.RichContentController
import com.graveyard.core.designsystem.webview.article.ArticleScanningCardOpen
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.community.CommunityPostDetail
import com.graveyard.feature.community.navigation.LocalCommunityPresentation
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostDetailViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_open_failed

/** 正文和评论在社区模块内组合，共用导航层提供的图片查看入口。 */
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
) {
    val viewModel = koinViewModel<CommunityPostDetailViewModel> { parametersOf(postId) }
    val result by viewModel.result.collectAsState()
    val session by viewModel.comments.collectAsState()
    val blocklist by viewModel.blocklist.collectAsState()
    val presentation = LocalCommunityPresentation.current.copy(interactive = interactive)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    val openFailed = stringResource(Res.string.community_open_failed)
    // 分页收集器和两个滚动位置留在布局分支之外，展开或折叠窗口时不会重建请求。
    val comments = session.feed?.comments?.collectAsLazyPagingItems()
    val metadata = session.feed?.state?.collectAsState()?.value?.metadata
    val bodyList = rememberLazyListState()
    val commentsList = rememberLazyListState()
    var lastOrder by rememberSaveable { mutableStateOf(session.order.name) }
    LaunchedEffect(session.order) {
        // 等新排序生效后再回顶，返回详情或切换窗格时保留原位置。
        if (lastOrder != session.order.name) {
            commentsList.scrollToItem(0)
            lastOrder = session.order.name
        }
    }
    // 只移动平台 WebView，避免在窗口切换时重新加载长文。
    val webContentHost = remember { movableContentOf<@Composable () -> Unit> { content -> content() } }
    val webContentController = remember(postId) { RichContentController() }
    val post = (result as? DataResult.Success<CommunityPostDetail>)?.data
    fun openOriginal() {
        if (!presentation.interactive) return
        try {
            uri.openUri(post?.originalUrl ?: "https://mob.iyingdi.com/post/$postId")
        } catch (_: Exception) {
            scope.launch { snackbar.showSnackbar(openFailed) }
        }
    }
    var webAtTop by remember(postId) { mutableStateOf(false) }
    val nativeAtTop by remember(bodyList) { derivedStateOf { !bodyList.canScrollBackward } }
    val bodyAtTop = post == null || if (post.html != null) webAtTop else nativeAtTop
    CommunityPostPaneHost(
        postId = postId,
        presentation = presentation,
        bodyAtTop = bodyAtTop,
        commentsList = commentsList,
        commentOrder = session.order,
        onLoadComments = { viewModel.loadComments() },
        likeNum = post?.likeNum,
        snackbarHostState = snackbar,
        onBodyReturnToTop = {
            if (post?.html != null) webContentController.scrollToTop()
            else scope.launch { bodyList.animateScrollToItem(0) }
        },
        onOpenWeb = ::openOriginal,
        // 写评论、点火、点踩和收藏由社区交互接入后启用。
        body = { visible ->
            CommunityPostDetailPage(
                postId = postId,
                title = title,
                rawType = rawType,
                result = result,
                list = bodyList,
                presentation = presentation,
                snackbarHostState = snackbar,
                webContentController = webContentController,
                onOpenOriginal = ::openOriginal,
                onBack = onBack,
                retry = viewModel::loadDetail,
                onImageClick = onImageClick,
                onDeckClick = onDeckClick,
                onDeckLinkClick = onDeckLinkClick,
                onCardOpen = onCardOpen,
                onCommunityPostOpen = onCommunityPostOpen,
                onScanningCardOpen = onScanningCardOpen,
                readingState = viewModel.readingState,
                contentVisible = visible && interactive,
                onWebScrollPositionChanged = { webAtTop = it <= 0.5 },
                webContentHost = webContentHost,
            )
        },
        comments = { visible, commentsFocus, toolbarCollapsedFraction, backToBody ->
            CommunityPostCommentsPage(
                session.order, comments, metadata, commentsList, blocklist, presentation,
                contentVisible = visible,
                commentsFocus = commentsFocus,
                toolbarCollapsedFraction = toolbarCollapsedFraction,
                onBack = backToBody,
                onRetryBlocklist = { viewModel.retryBlocklist() },
                onOrder = { order ->
                    if (interactive && session.order != order) viewModel.loadComments(order)
                },
                onImageClick = onImageClick,
            )
        },
    )
}
