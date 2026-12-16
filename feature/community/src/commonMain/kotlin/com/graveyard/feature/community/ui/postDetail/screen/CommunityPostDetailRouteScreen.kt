package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.designsystem.webview.article.ArticleScanningCardOpen
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.community.CommunityPostDetail
import com.graveyard.feature.community.navigation.LocalCommunityPresentation
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostDetailViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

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
    val post = (result as? DataResult.Success<CommunityPostDetail>)?.data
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
        replyNum = post?.replyNum,
        likeNum = post?.likeNum,
        // 写评论、点火和点踩由社区交互接入后启用。
        body = { visible ->
            CommunityPostDetailPage(
                postId = postId,
                title = title,
                rawType = rawType,
                result = result,
                list = bodyList,
                presentation = presentation,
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
        comments = { visible, commentsFocus, backToBody ->
            CommunityPostCommentsPage(
                session.order, comments, metadata, commentsList, blocklist, presentation,
                contentVisible = visible,
                commentsFocus = commentsFocus,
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
