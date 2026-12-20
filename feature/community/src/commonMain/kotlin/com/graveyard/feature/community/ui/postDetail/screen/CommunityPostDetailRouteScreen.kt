package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.core.designsystem.webview.RichContentController
import com.graveyard.core.designsystem.webview.article.ArticleScanningCardOpen
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.feature.community.navigation.LocalCommunityPresentation
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentSections
import com.graveyard.feature.community.ui.postDetail.component.nativePostSections
import com.graveyard.feature.community.ui.postDetail.component.rememberCommunityCommentBlocklist
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostContentViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostDetailViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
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
    onViewReplies: (Long) -> Unit,
    onDeckClick: (Game, Long) -> Unit,
    onDeckLinkClick: (type: String?, game: String?, id: String?) -> Unit = { _, _, _ -> },
    onCardOpen: (id: String, title: String) -> Unit = { _, _ -> },
    onCommunityPostOpen: (id: String, title: String) -> Unit = { _, _ -> },
    onScanningCardOpen: (ArticleScanningCardOpen) -> Unit = {},
) {
    val content = koinViewModel<CommunityPostContentViewModel> { parametersOf(postId) }
    val viewModel = koinViewModel<CommunityPostDetailViewModel> { parametersOf(postId, content.state) }
    val state by content.state.collectAsState()
    val commentsAvailable = state.commentsAvailable
    val session = viewModel.comments.collectAsState().value
    val presentation = LocalCommunityPresentation.current.copy(interactive = interactive)
    val snackbar = remember { SnackbarHostState() }
    val blocklist = rememberCommunityCommentBlocklist(
        viewModel.blocklist, interactive && commentsAvailable && !presentation.repliesVisible, snackbar,
    )
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    val openFailed = stringResource(Res.string.community_open_failed)
    // 换排序时同时切换分页和元数据，避免新列表短暂使用上一份热评。追加快照只在列表内读取。
    val sections = session.feed?.takeIf { commentsAvailable }?.let { feed ->
        key(feed) {
            val comments = feed.comments.collectAsLazyPagingItems()
            val metadata = feed.state.collectAsState().value.metadata
            remember(comments, session.order, metadata) {
                CommunityCommentSections(comments, session.order, metadata)
            }
        }
    }
    // 并排时正文不含评论。独立保存两种布局的位置，避免短列表把单栏的评论索引截断。
    val inlineBodyList = rememberLazyListState()
    val wideBodyList = rememberLazyListState()
    val bodyList = if (presentation.panesSideBySide) wideBodyList else inlineBodyList
    val commentsList = rememberLazyListState()
    val post = state.post
    val nativeSections = remember(post) {
        if (post != null && post.html == null) post.nativePostSections() else emptyList()
    }
    // 单栏在详情就绪时启动共享分页，避免首次滑入评论区时集中请求和组合。
    LaunchedEffect(post?.id, interactive, presentation.panesSideBySide) {
        if (post == null || !interactive || presentation.panesSideBySide) return@LaunchedEffect
        viewModel.loadComments()
    }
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
    fun openOriginal() {
        if (!presentation.interactive) return
        try {
            uri.openUri(post?.originalUrl ?: "https://mob.iyingdi.com/post/$postId")
        } catch (_: Exception) {
            scope.launch { snackbar.showSnackbar(openFailed) }
        }
    }
    var webAtTop by remember(postId) { mutableStateOf(false) }
    var htmlRendered by remember(postId, post?.html) { mutableStateOf(false) }
    val bodyListAtTop by remember(bodyList) { derivedStateOf { !bodyList.canScrollBackward } }
    val bodyAtTop = post == null || if (post.html != null) webAtTop && bodyListAtTop else bodyListAtTop
    val changeOrder: (CommentOrder) -> Unit = { order ->
        if (interactive && session.order != order) viewModel.loadComments(order)
    }
    CommunityPostPaneHost(
        postId = postId,
        presentation = presentation,
        bodyAtTop = bodyAtTop,
        commentsAvailable = commentsAvailable,
        canJumpToBodyComments = post != null && (post.html == null || htmlRendered),
        commentsList = commentsList,
        commentOrder = session.order,
        onLoadComments = { viewModel.loadComments() },
        onViewReplies = onViewReplies,
        likeNum = post?.likeNum,
        snackbarHostState = snackbar,
        onBodyReturnToTop = {
            scope.launch {
                if (post?.html != null) webContentController.stopScroll()
                bodyList.animateScrollToItem(0)
                if (post?.html != null) webContentController.scrollToTop()
            }
        },
        onJumpToBodyComments = {
            scope.launch {
                if (post == null) return@launch
                val commentHeaderIndex = if (post.html != null) {
                    webContentController.stopScroll()
                    webContentController.scrollToBottom()
                    HtmlCommentsDividerIndex
                } else {
                    nativeSections.size
                }
                bodyList.animateScrollToItem(commentHeaderIndex)
            }
        },
        onOpenWeb = ::openOriginal,
        // 写评论、点火、点踩和收藏由社区交互接入后启用。
        body = { visible, openComments ->
            CommunityPostDetailPage(
                postId = postId,
                title = title,
                rawType = rawType,
                result = state.result,
                list = bodyList,
                nativeSections = nativeSections,
                commentOrder = session.order,
                commentSections = sections,
                blocklist = blocklist.forPane(visible),
                includeInlineComments = !presentation.panesSideBySide,
                presentation = presentation,
                snackbarHostState = snackbar,
                webContentController = webContentController,
                onOpenOriginal = ::openOriginal,
                onBack = onBack,
                retry = content::retry,
                onImageClick = onImageClick,
                onViewReplies = onViewReplies,
                onDeckClick = onDeckClick,
                onDeckLinkClick = onDeckLinkClick,
                onCardOpen = onCardOpen,
                onCommunityPostOpen = onCommunityPostOpen,
                onScanningCardOpen = onScanningCardOpen,
                readingState = viewModel.readingState,
                contentVisible = visible && interactive,
                onContentRendered = { htmlRendered = true },
                onWebScrollPositionChanged = { webAtTop = it <= 0.5 },
                onCommentOrder = changeOrder,
                onOpenComments = openComments,
                webContentHost = webContentHost,
            )
        },
        comments = { visible, commentsFocus, toolbarCollapsedFraction, backToBody, viewReplies ->
            CommunityPostCommentsPage(
                session.order, sections, commentsList, blocklist.forPane(visible), presentation,
                contentVisible = visible,
                commentsFocus = commentsFocus,
                toolbarCollapsedFraction = toolbarCollapsedFraction,
                onBack = backToBody,
                onOrder = changeOrder,
                onImageClick = onImageClick,
                onViewReplies = viewReplies,
            )
        },
    )
}
