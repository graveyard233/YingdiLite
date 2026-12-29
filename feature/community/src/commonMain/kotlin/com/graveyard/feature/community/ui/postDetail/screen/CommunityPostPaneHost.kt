package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.BottomAppBarState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.graveyard.core.designsystem.component.contentsearch.ContentSearchBar
import com.graveyard.core.designsystem.component.contentsearch.ContentSearchState
import com.graveyard.core.designsystem.component.contentsearch.rememberContentSearchTransition
import com.graveyard.core.designsystem.component.comment.CommentSheetContent
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.feature.community.navigation.CommunityPresentation
import com.graveyard.feature.community.ui.postDetail.component.CommunityPostBottomBar
import com.graveyard.feature.community.ui.postDetail.component.CommunityPostBottomBarHeight
import com.graveyard.feature.community.ui.postDetail.component.CommunityPostBottomBarActions
import com.graveyard.feature.community.ui.postDetail.component.CommunityPostToolsMenu
import com.graveyard.feature.community.ui.postDetail.component.rememberPostToolsTransition
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_comments_unavailable
import yingdilite.feature.community.generated.resources.community_search_hint

private const val BODY = 0
private const val COMMENTS = 1
private object PostBackInfo : NavigationEventInfo()

/** 单栏的正文和评论共用同一个返回栈条目。三栏时左侧列表由外层场景负责。 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun CommunityPostPaneHost(
    postId: Long,
    presentation: CommunityPresentation,
    bodyAtTop: Boolean,
    commentsAvailable: Boolean,
    canJumpToBodyComments: Boolean,
    commentsList: LazyListState,
    commentOrder: CommentOrder,
    onLoadComments: () -> Unit,
    onViewReplies: (Long) -> Unit,
    likeNum: Int?,
    snackbarHostState: SnackbarHostState,
    commentMenu: CommentSheetContent?,
    commentEditor: (@Composable (Modifier) -> Unit)? = null,
    liked: Boolean = false,
    hated: Boolean = false,
    collected: Boolean = false,
    isVoteCoolingDown: Boolean = false,
    voteCooldownProgress: () -> Float = { 1f },
    onWriteCommentClick: (() -> Unit)? = null,
    onFireClick: (() -> Unit)? = null,
    onHateClick: (() -> Unit)? = null,
    onFavoriteClick: (() -> Unit)? = null,
    search: ContentSearchState,
    searchEnabled: Boolean = true,
    onShare: () -> Unit = {},
    onCopyLink: () -> Unit = {},
    onCloseSearch: () -> Unit = {},
    onBodyReturnToTop: () -> Unit,
    onJumpToBodyComments: () -> Unit,
    onOpenWeb: () -> Unit,
    body: @Composable (contentVisible: Boolean) -> Unit,
    comments: @Composable (
        contentVisible: Boolean,
        commentsFocus: FocusRequester,
        toolbarCollapsedFraction: Float,
        backToBody: () -> Unit,
        viewReplies: (Long) -> Unit,
    ) -> Unit,
) {
    val wide = presentation.panesSideBySide
    val searchActive = search.active
    var inputWidth by remember { mutableIntStateOf(0) }
    val keyboard = LocalSoftwareKeyboardController.current
    val ime = WindowInsets.ime
    val imeDensity = LocalDensity.current
    val searchScroll = remember(search, keyboard, ime, imeDensity) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    search.onDrag()
                    if (ime.getBottom(imeDensity) > 0) keyboard?.hide()
                }
                return Offset.Zero
            }
        }
    }
    val menuVisible = commentMenu != null
    val menuOpen by rememberUpdatedState(menuVisible)
    val toolbarEnabled = presentation.interactive && !menuVisible
    val scope = rememberCoroutineScope()
    val state = rememberSaveableStateHolder()
    var focus by rememberSaveable { mutableStateOf(BODY) }
    val pager = rememberPagerState(initialPage = focus) { 2 }
    var predicting by remember { mutableStateOf(false) }
    var toolsExpanded by remember(postId) { mutableStateOf(false) }
    val back = rememberNavigationEventState(
        currentInfo = PostBackInfo, backInfo = listOf(PostBackInfo), forwardInfo = emptyList(),
    )
    val backProgress = (back.transitionState as? NavigationEventTransitionState.InProgress)
        ?.latestEvent?.progress?.coerceIn(0f, 1f)
    val toolsBackProgress = backProgress.takeIf { toolsExpanded }
    // 键盘展开时返回只收键盘。手势只预览底栏，提交后才清理正文搜索。
    val searchBackProgress = backProgress.takeIf {
        searchActive && !toolsExpanded && toolbarEnabled && ime.getBottom(imeDensity) == 0
    }
    val searchTransition = rememberContentSearchTransition(search, searchBackProgress)
    val searchProgress = searchTransition.progress
    val showSearch = searchTransition.showSearch
    val showReading = searchTransition.showReading
    var toolsActionsBounds by remember { mutableStateOf<Rect?>(null) }
    var toolsOpenWebBounds by remember { mutableStateOf<Rect?>(null) }
    val commentsFocus = remember { FocusRequester() }
    // 打开菜单时也隔离底栏状态，避免上一段 fling 收起底栏并连带关闭菜单。
    val toolbarState = rememberSaveable(
        postId, wide, focus, presentation.interactive, toolsExpanded, saver = BottomAppBarState.Saver,
    ) {
        BottomAppBarState(-Float.MAX_VALUE, 0f, 0f)
    }
    val toolbarCanFollowScroll by rememberUpdatedState(
        !wide && toolbarEnabled && !toolsExpanded && !showSearch && !predicting && !pager.isScrollInProgress,
    )
    val toolbarBehavior = BottomAppBarDefaults.exitAlwaysScrollBehavior(
        state = toolbarState,
        canScroll = { toolbarCanFollowScroll },
        snapAnimationSpec = tween(150),
    )
    val toolbarCollapsedFraction = if (wide || showSearch || !presentation.interactive) {
        0f
    } else {
        toolbarState.collapsedFraction.coerceIn(0f, 1f)
    }
    val toolbarVisible = toolbarCollapsedFraction < 1f
    LaunchedEffect(toolbarEnabled, toolbarVisible) {
        if (!toolbarEnabled || !toolbarVisible) toolsExpanded = false
    }
    LaunchedEffect(menuVisible) {
        // Record the source once. An inline menu keeps BODY even across a wide layout.
        if (menuVisible && wide) focus = COMMENTS
    }
    LaunchedEffect(searchActive) {
        if (searchActive) focus = BODY
    }
    val commentsAtTop by remember(commentsList) {
        derivedStateOf { !commentsList.canScrollBackward }
    }
    val activeAtTop = if (focus == BODY) bodyAtTop else commentsAtTop
    LaunchedEffect(toolbarState, activeAtTop) {
        if (activeAtTop) {
            toolbarState.heightOffset = 0f
            toolbarState.contentOffset = 0f
        }
    }
    LaunchedEffect(commentOrder) {
        if (focus == COMMENTS) {
            toolbarState.heightOffset = 0f
            toolbarState.contentOffset = 0f
        }
    }
    val stableSafeDrawing = WindowInsets.safeDrawing.exclude(WindowInsets.ime)
    val bottomInsets = if (showSearch) WindowInsets.safeDrawing else stableSafeDrawing
    val toolsTransition = rememberPostToolsTransition(toolsExpanded, toolsBackProgress)
    // 单栏详情就绪后由 Route 启动分页。提前进入评论页或宽屏并排时由 Host 补充触发。
    LaunchedEffect(wide, focus, presentation.interactive, presentation.repliesVisible, commentsAvailable) {
        if (commentsAvailable && presentation.interactive && !presentation.repliesVisible && (wide || focus == COMMENTS)) {
            onLoadComments()
        }
    }
    LaunchedEffect(wide, commentsAvailable) {
        predicting = false
        if (!commentsAvailable || search.active) focus = BODY
        pager.requestScrollToPage(focus)
        if (!commentsAvailable || wide) return@LaunchedEffect
        launch {
            snapshotFlow { pager.settledPage }.collect { if (!predicting) focus = it }
        }
        snapshotFlow {
            // 菜单手势不能写入 Pager，也不能将 predicting 留在 true。
            if (toolsExpanded || menuOpen || search.active) null
            else (back.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent
        }.collect { event ->
            if (event == null) return@collect
            predicting = true
            // 分页偏移范围为正负半页，越过中点后改用正文作为锚点。
            val progress = event.progress.coerceIn(0f, 1f)
            if (progress <= 0.5f) pager.requestScrollToPage(COMMENTS, -progress)
            else pager.requestScrollToPage(BODY, 1f - progress)
        }
    }
    val returnToBody = commentsAvailable && !wide && (predicting || focus == COMMENTS || pager.targetPage == COMMENTS)
    fun settle(page: Int) {
        if (!toolbarEnabled || wide || !commentsAvailable) return
        scope.launch {
            try {
                pager.animateScrollToPage(page)
                focus = page
            } finally {
                predicting = false
            }
        }
    }
    NavigationBackHandler(
        state = back,
        isBackEnabled = toolbarEnabled && (toolsExpanded || searchActive || returnToBody),
        onBackCancelled = { if (returnToBody && !toolsExpanded && !searchActive) settle(COMMENTS) },
        onBackCompleted = {
            when {
                toolsExpanded -> toolsExpanded = false
                searchActive && ime.getBottom(imeDensity) > 0 -> keyboard?.hide()
                searchActive -> onCloseSearch()
                else -> settle(BODY)
            }
        },
    )
    val detailPage: @Composable () -> Unit = {
        state.SaveableStateProvider(BODY) {
            Box(if (searchActive) Modifier.nestedScroll(searchScroll) else Modifier) {
                body(wide || pager.currentPage == BODY)
            }
        }
    }
    val commentsPage: @Composable () -> Unit = {
        if (!commentsAvailable) {
            // 保留分栏边界，避免正文跨越折叠铰链。
            CommentsUnavailable()
        } else state.SaveableStateProvider(COMMENTS) {
            // 返回途中 currentPage 会先变为正文，此时两个列表不能同时向同一份分页提交索引。
            val visible = wide || (pager.currentPage == COMMENTS && pager.settledPage == COMMENTS)
            comments(visible, commentsFocus, toolbarCollapsedFraction, { settle(BODY) }) { commentId ->
                // 从并排评论打开后若窗口收窄，返回仍应落到独立评论页。
                if (wide) focus = COMMENTS
                onViewReplies(commentId)
            }
        }
    }
    Box(Modifier.fillMaxSize().clipToBounds()) {
        val panesModifier = Modifier.fillMaxSize()
            .windowInsetsPadding(bottomInsets.only(WindowInsetsSides.Bottom))
        if (!wide) {
            HorizontalPager(
                state = pager,
                modifier = panesModifier.blur(if (menuVisible) 24.dp else 0.dp),
                beyondViewportPageCount = 1,
                userScrollEnabled = commentsAvailable && toolbarEnabled && !toolsExpanded && !searchActive && !predicting,
            ) { page ->
                val scrollModifier = if (toolbarCanFollowScroll && page == focus) {
                    Modifier.nestedScroll(toolbarBehavior.nestedScrollConnection)
                } else {
                    Modifier
                }
                Box(Modifier.fillMaxSize().then(scrollModifier)) {
                    if (page == BODY) detailPage() else commentsPage()
                }
            }
        } else {
            Layout(
                modifier = panesModifier,
                content = {
                    Box(Modifier.fillMaxSize()) { detailPage() }
                    if (!presentation.repliesVisible) {
                        Box(Modifier.fillMaxSize().blur(if (menuVisible) 24.dp else 0.dp)) { commentsPage() }
                    }
                },
            ) { measurables, constraints ->
                // 与外层 AdaptivePaneLayout 使用相同的像素取整，打开回复时保持正文宽度。
                val detailWidth = (presentation.detailWidth * density).roundToInt().coerceIn(0, constraints.maxWidth)
                val commentsX = (presentation.commentsStart * density).roundToInt().coerceIn(detailWidth, constraints.maxWidth)
                val detail = measurables[0].measure(Constraints.fixed(detailWidth, constraints.maxHeight))
                val comments = measurables.getOrNull(1)?.measure(
                    Constraints.fixed(constraints.maxWidth - commentsX, constraints.maxHeight),
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    detail.place(0, 0)
                    comments?.place(commentsX, 0)
                }
            }
        }
        val barInsets = bottomInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
        if (showReading) {
            Box(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = if (wide) 1f - searchProgress else 1f }
                    .background(BottomAppBarDefaults.containerColor)
                    .windowInsetsPadding(barInsets)
                    .clipToBounds()
                    .then(if (searchActive) Modifier.clearAndSetSemantics {} else Modifier),
            ) {
                CommunityPostBottomBar(
                    likeNum = likeNum,
                    liked = liked,
                    hated = hated,
                    enabled = toolbarEnabled,
                    isVoteCoolingDown = isVoteCoolingDown,
                    voteCooldownProgress = voteCooldownProgress,
                    onWriteCommentClick = onWriteCommentClick,
                    onFireClick = onFireClick,
                    onHateClick = onHateClick,
                    scrollBehavior = toolbarBehavior.takeIf { !wide && presentation.interactive && !showSearch },
                    searchProgress = searchProgress,
                    morphInput = !wide && showSearch,
                    searchWidth = inputWidth,
                )
            }
        }
        if (showSearch) {
            val width = if (wide) Modifier.width(presentation.detailWidth.dp) else Modifier.fillMaxWidth()
            val background = BottomAppBarDefaults.containerColor
            ContentSearchBar(
                search = search,
                enabled = toolbarEnabled,
                hint = stringResource(Res.string.community_search_hint),
                focusReady = !toolsTransition.currentState && !toolsTransition.targetState,
                progress = searchProgress,
                morphInput = !wide,
                onInputWidth = { inputWidth = it },
                onClose = if (wide) onCloseSearch else null,
                modifier = Modifier.align(Alignment.BottomStart).then(width)
                    .background(background.copy(alpha = if (wide) searchProgress else if (showReading) 0f else 1f))
                    .windowInsetsPadding(barInsets)
                    .then(if (searchActive) Modifier else Modifier.clearAndSetSemantics {}),
            )
        }
        val commentsActionIsInline = !wide && pager.settledPage != COMMENTS
        val showBodyPositionActions = wide || commentsActionIsInline
        CommunityPostToolsMenu(
            expanded = toolsExpanded,
            transition = toolsTransition,
            actionsBoundsInWindow = { toolsActionsBounds },
            enabled = toolbarEnabled && toolsBackProgress == null,
            onDismiss = { toolsExpanded = false },
            // 评论入口按当前窗格定位，正文回顶沿用原有回调。
            onReturnToTop = onBodyReturnToTop,
            showReturnToTop = showBodyPositionActions,
            commentsActionIsInline = commentsActionIsInline,
            commentsActionEnabled = commentsAvailable && !presentation.repliesVisible &&
                (!commentsActionIsInline || canJumpToBodyComments),
            showJumpToComments = commentsActionIsInline,
            onJumpToComments = {
                if (commentsActionIsInline) {
                    onJumpToBodyComments()
                } else if (!presentation.repliesVisible) {
                    commentsFocus.requestFocus()
                    scope.launch { commentsList.animateScrollToItem(0) }
                }
            },
            onSearch = search::open,
            showSearch = wide || commentsActionIsInline,
            searchEnabled = searchEnabled && showBodyPositionActions,
            onShare = onShare,
            onCopyLink = onCopyLink,
            onOpenWeb = {
                toolsExpanded = false
                onOpenWeb()
            },
            openWebBoundsInWindow = { toolsOpenWebBounds },
        )
        if (!wide || showReading) {
            Box(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(barInsets),
            ) {
                CommunityPostBottomBarActions(
                    collected = collected,
                    enabled = toolbarEnabled,
                    visible = toolbarVisible,
                    collapsedFraction = toolbarCollapsedFraction,
                    menuExpanded = toolsExpanded,
                    menuTransition = toolsTransition,
                    searchProgress = searchProgress,
                    searchActive = searchActive,
                    wide = wide,
                    onFavoriteClick = onFavoriteClick,
                    onToolsClick = {
                        if (searchActive && !wide) {
                            onCloseSearch()
                        } else if (toolbarEnabled && !predicting && toolsBackProgress == null && !pager.isScrollInProgress) {
                            toolsExpanded = !toolsExpanded
                        }
                    },
                    onOpenWebBounds = { bounds ->
                        toolsOpenWebBounds = bounds
                    },
                    actionsModifier = Modifier.onGloballyPositioned { coordinates ->
                        val topLeft = coordinates.localToWindow(Offset.Zero)
                        val bottomRight = coordinates.localToWindow(
                            Offset(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()),
                        )
                        toolsActionsBounds = if (topLeft.isSpecified && bottomRight.isSpecified) {
                            Rect(topLeft, bottomRight)
                        } else null
                    },
                )
            }
        }
        Box(
            modifier = Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(bottomInsets.only(WindowInsetsSides.Bottom))
                .padding(bottom = CommunityPostBottomBarHeight * (1f - toolbarCollapsedFraction) + 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            )
        }
        // One overlay above the pager and the full-width bottom bar. Match the scene's
        // physical pixel bounds, including the hinge gap, without resizing the WebView.
        if (commentMenu != null || commentEditor != null) {
            Layout(
                modifier = Modifier.fillMaxSize(),
                content = {
                    Box(Modifier.fillMaxSize().clipToBounds()) {
                        commentMenu?.invoke()
                        commentEditor?.invoke(Modifier.fillMaxSize())
                    }
                },
            ) { measurables, constraints ->
                val start = if (wide) {
                    (presentation.commentsStart * density).roundToInt().coerceIn(0, constraints.maxWidth)
                } else 0
                val sheet = measurables.single().measure(
                    Constraints.fixed(constraints.maxWidth - start, constraints.maxHeight),
                )
                layout(constraints.maxWidth, constraints.maxHeight) { sheet.place(start, 0) }
            }
        }
    }
}

@Composable
internal fun CommentsUnavailable(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(stringResource(Res.string.community_comments_unavailable))
    }
}
