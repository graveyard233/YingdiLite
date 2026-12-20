package com.graveyard.feature.news.ui.articleDetail.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.core.data.repository.ArticleVote
import com.graveyard.core.data.repository.LocalBlocklistState
import com.graveyard.core.designsystem.webview.RichContentReadingState
import com.graveyard.core.designsystem.webview.page.rememberWebPageState
import com.graveyard.core.designsystem.component.ReplyTarget
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentThread
import com.graveyard.feature.news.navigation.NewsLayoutMode
import com.graveyard.feature.news.navigation.NewsPresentation
import com.graveyard.core.designsystem.webview.article.ArticleScanningCardOpen
import com.graveyard.feature.news.viewmodel.ArticleCommentsUiState
import com.graveyard.feature.news.viewmodel.ArticleUiState
import com.graveyard.feature.news.ui.articleDetail.component.ArticleCommentEditor
import com.graveyard.feature.news.viewmodel.CommentEditorController
import com.graveyard.feature.news.viewmodel.CommentEditorState
import com.graveyard.feature.news.viewmodel.CommentMutationState
import com.graveyard.feature.news.viewmodel.CommentVoteUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_reply_editor_article
import yingdilite.feature.news.generated.resources.article_reply_editor_placeholder
import kotlin.math.roundToInt

private const val DETAIL_PAGE = 0
private const val COMMENTS_PAGE = 1
private const val PAGE_COUNT = 2

@Composable
internal fun ArticlePaneHost(
    uiState: ArticleUiState,
    commentsState: ArticleCommentsUiState,
    localBlocklist: LocalBlocklistState,
    pendingUnblockUserIds: Set<Long>,
    onRetryLocalBlocklist: () -> Unit,
    onUnblockUser: (Long) -> Unit,
    presentation: NewsPresentation,
    onBack: () -> Unit,
    onMoreClicked: () -> Unit,
    readingState: RichContentReadingState,
    onRetry: () -> Unit,
    onContentRendered: () -> Unit,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onDeckLinkClick: (type: String?, game: String?, id: String?) -> Unit = { _, _, _ -> },
    onViewReplies: (commentId: Long) -> Unit,
    modifier: Modifier = Modifier,
    onCardOpen: (id: String, title: String) -> Unit = { _, _ -> },
    onCommunityPostOpen: (id: String, title: String) -> Unit = { _, _ -> },
    onScanningCardOpen: (ArticleScanningCardOpen) -> Unit = {},
    replyNum: String = "",
    likeNum: String = "",
    vote: ArticleVote = ArticleVote.None,
    collected: Boolean = false,
    interactionEnabled: Boolean = true,
    voteEnabled: Boolean = true,
    isVoteCoolingDown: Boolean = false,
    voteCooldownProgress: () -> Float = { 1f },
    editor: CommentEditorController,
    editorState: CommentEditorState,
    mutations: CommentMutationState,
    onOpenEditor: (ReplyTarget) -> Unit,
    onFireClick: (SnackbarHostState) -> Unit = {},
    onHateClick: (SnackbarHostState) -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onLoadComments: () -> Unit,
    onCommentOrderSelected: (CommentOrder) -> Unit,
    onCommentLikeClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onCommentDislikeClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    onCommentMoreClicked: (comment: Comment, parentCommentId: Long) -> Unit,
    commentVoteStates: Map<Long, CommentVoteUiState> = emptyMap(),
    articleSnackbarHostState: SnackbarHostState,
    commentsSnackbarHostState: SnackbarHostState,
    editorSnackbarHostState: SnackbarHostState,
    commentActionsVisible: Boolean,
    commentActionsContent: @Composable () -> Unit,
) {
    // Keep the presenter and scroll position outside the single/dual-pane branches.
    val commentsFlow: Flow<PagingData<CommentThread>> = remember(commentsState.feed) {
        commentsState.feed?.comments ?: emptyFlow()
    }
    val comments = commentsFlow.collectAsLazyPagingItems()
    val commentsListState = rememberLazyListState()
    val commentOrder = commentsState.order
    var lastCommentOrder by rememberSaveable { mutableStateOf(commentOrder.name) }
    LaunchedEffect(commentOrder) {
        if (lastCommentOrder != commentOrder.name) {
            commentsListState.scrollToItem(0)
            lastCommentOrder = commentOrder.name
        }
    }
    val pageState = rememberSaveableStateHolder()
    var singlePaneFocus by rememberSaveable { mutableStateOf(DETAIL_PAGE) }
    val editorVisible = editorState.visible
    val currentEditorVisible by rememberUpdatedState(editorVisible)
    val articleReplyAuthor = stringResource(Res.string.article_reply_editor_article)
    val articleReplyPlaceholder = stringResource(Res.string.article_reply_editor_placeholder)
    val articleId = uiState.articleId
    val openArticleEditor = {
        onOpenEditor(ReplyTarget(articleId, 0L, articleReplyAuthor, articleReplyPlaceholder))
    }
    val openReplyEditor: (Comment, Long) -> Unit = { comment, rootId ->
        onOpenEditor(ReplyTarget(articleId, comment.id, comment.author.username, comment.content, comment.imageUrls.size, rootId))
    }
    val pagerState = rememberPagerState(
        initialPage = singlePaneFocus,
        pageCount = { PAGE_COUNT },
    )
    val coroutineScope = rememberCoroutineScope()
    fun openComments() {
        if (presentation.interactive) {
            coroutineScope.launch { pagerState.animateScrollToPage(COMMENTS_PAGE) }
        }
    }
    fun openReplies(commentId: Long) {
        if (!presentation.interactive) return
        singlePaneFocus = COMMENTS_PAGE
        pagerState.requestScrollToPage(COMMENTS_PAGE)
        onViewReplies(commentId)
    }
    LaunchedEffect(presentation.panesSideBySide, pagerState.settledPage, presentation.interactive) {
        if (presentation.interactive && (presentation.panesSideBySide || pagerState.settledPage == COMMENTS_PAGE)) {
            onLoadComments()
        }
    }
    // Latched on the first progress frame of a predictive gesture; consumed on completion/cancel.
    var predictiveBackInProgress by remember { mutableStateOf(false) }
    val backHandlerState = rememberNavigationEventState(
        currentInfo = ArticleNavigationEventInfo,
        backInfo = listOf(ArticleNavigationEventInfo),
        forwardInfo = emptyList(),
    )
    LaunchedEffect(presentation.panesSideBySide, commentActionsVisible) {
        // A thread opened from the wide comments pane must also return to comments on a phone.
        if (commentActionsVisible) singlePaneFocus = COMMENTS_PAGE
        pagerState.requestScrollToPage(singlePaneFocus)
        if (presentation.panesSideBySide) {
            // Abort a partially dragged page without persisting its pixel offset.
            return@LaunchedEffect
        }
        launch {
            snapshotFlow { pagerState.settledPage }.collect { singlePaneFocus = it }
        }
        // Follow the system back gesture: the comments page slides with the finger, revealing
        // detail. Direction is fixed in scroll-logical space (back = previous page) regardless of
        // the swipe edge: the pager mirrors physical motion for RTL itself, and the last page has
        // no forward room for an edge-mirrored drag. Switch the anchor page at the midpoint because
        // pageOffsetFraction only covers -0.5..0.5 around its anchor.
        snapshotFlow {
            (backHandlerState.transitionState as? NavigationEventTransitionState.InProgress)
                ?.latestEvent
        }.collect { event ->
            if (event == null || currentEditorVisible) return@collect
            predictiveBackInProgress = true
            val progress = event.progress.coerceIn(0f, 1f)
            if (progress <= 0.5f) {
                pagerState.requestScrollToPage(COMMENTS_PAGE, pageOffsetFraction = -progress)
            } else {
                pagerState.requestScrollToPage(DETAIL_PAGE, pageOffsetFraction = 1f - progress)
            }
        }
    }
    // Keep handling back throughout a page transition, and never drop the handler mid-gesture
    // when the dragged pager position crosses the page midpoint.
    val commentsAwaitingBack = !presentation.panesSideBySide && (
        predictiveBackInProgress
            || singlePaneFocus == COMMENTS_PAGE
            || pagerState.targetPage == COMMENTS_PAGE
        )

    fun handleBack() {
        if (!presentation.interactive) return
        if (commentsAwaitingBack) {
            coroutineScope.launch {
                if (predictiveBackInProgress) {
                    // The gesture already dragged the page into place; settle without animation.
                    pagerState.scrollToPage(DETAIL_PAGE)
                } else {
                    // Hardware/button back has no progress stream: play the return animation.
                    pagerState.animateScrollToPage(DETAIL_PAGE)
                }
                singlePaneFocus = DETAIL_PAGE
                predictiveBackInProgress = false
            }
        } else {
            onBack()
        }
    }

    NavigationBackHandler(
        state = backHandlerState,
        isBackEnabled = presentation.interactive && !commentActionsVisible &&
            (editorVisible || (!presentation.repliesVisible && commentsAwaitingBack)),
        onBackCancelled = {
            if (!editorVisible) {
                predictiveBackInProgress = false
                coroutineScope.launch { pagerState.animateScrollToPage(COMMENTS_PAGE) }
            }
        },
        onBackCompleted = {
            if (editorVisible) editor.dismiss() else handleBack()
        },
    )

    // Kept above the pane branches so a layout change keeps the loaded original page and its history.
    var showOriginal by rememberSaveable(uiState.articleId) { mutableStateOf(false) }
    val showingOriginal = showOriginal && uiState.content?.baseUrl != null
    val originalPageState = key(uiState.articleId, showingOriginal) { rememberWebPageState() }
    // System back walks the original page's history only after every in-app layer above has closed.
    // The top bar arrow keeps calling handleBack, so it still leaves the article directly.
    val webBackHandlerState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = webBackHandlerState,
        isBackEnabled = presentation.interactive && !commentActionsVisible && !editorVisible &&
            !presentation.repliesVisible && !commentsAwaitingBack &&
            showingOriginal && originalPageState.canGoBack,
        onBackCompleted = { originalPageState.goBack() },
    )

    // Move only the WebView subtree; Scaffold and inset modifiers must attach normally.
    val webContentHost = remember(uiState.articleId) {
        movableContentOf<@Composable () -> Unit> { content -> content() }
    }
    val detailPage: @Composable () -> Unit = {
        pageState.SaveableStateProvider(DETAIL_PAGE) {
            ArticleDetailPage(
                uiState = uiState,
                onBack = ::handleBack,
                onMoreClicked = onMoreClicked,
                readingState = readingState,
                webContentHost = webContentHost,
                showingOriginal = showingOriginal,
                onShowingOriginalChange = { showOriginal = it },
                originalPageState = originalPageState,
                onRetry = onRetry,
                onContentRendered = onContentRendered,
                onImageClick = onImageClick,
                onDeckLinkClick = onDeckLinkClick,
                onCardOpen = onCardOpen,
                onCommunityPostOpen = onCommunityPostOpen,
                onScanningCardOpen = onScanningCardOpen,
                replyNum = replyNum,
                likeNum = likeNum,
                vote = vote,
                collected = collected,
                interactionEnabled = interactionEnabled,
                voteEnabled = voteEnabled,
                isVoteCoolingDown = isVoteCoolingDown,
                voteCooldownProgress = voteCooldownProgress,
                onWriteCommentClick = openArticleEditor,
                composerVisible = editorVisible,
                onFireClick = onFireClick,
                onHateClick = onHateClick,
                onFavoriteClick = onFavoriteClick,
                contentVisible = presentation.interactive &&
                    (presentation.panesSideBySide || pagerState.settledPage == DETAIL_PAGE),
                closeSelection = presentation.layoutMode == NewsLayoutMode.ReadingTriple,
                onCommentsClick = if (presentation.panesSideBySide) null else ::openComments,
                snackbarHostState = articleSnackbarHostState,
            )
        }
    }

    if (presentation.panesSideBySide) {
        Layout(
            modifier = modifier.fillMaxSize(),
            content = {
                Box { detailPage() }
                Box {
                    if (!presentation.repliesVisible) pageState.SaveableStateProvider(COMMENTS_PAGE) {
                        ArticleCommentsPage(
                            commentsState = commentsState,
                            localBlocklist = localBlocklist,
                            pendingUnblockUserIds = pendingUnblockUserIds,
                            onRetryLocalBlocklist = onRetryLocalBlocklist,
                            onUnblockUser = onUnblockUser,
                            mutations = mutations,
                            comments = comments,
                            listState = commentsListState,
                            likeNum = likeNum,
                            vote = vote,
                            onBack = ::handleBack,
                            showBack = false,
                            interactionEnabled = voteEnabled,
                            isVoteCoolingDown = isVoteCoolingDown,
                            voteCooldownProgress = voteCooldownProgress,
                            onFireClick = onFireClick,
                            onHateClick = onHateClick,
                            onWriteCommentClick = openArticleEditor,
                            composerVisible = editorVisible,
                            commentActionsVisible = commentActionsVisible,
                            onReplyClick = openReplyEditor,
                            onLoadComments = onLoadComments,
                            onOrderSelected = onCommentOrderSelected,
                            onImageClick = onImageClick,
                            onLikeClicked = onCommentLikeClicked,
                            onDislikeClicked = onCommentDislikeClicked,
                            onMoreClicked = onCommentMoreClicked,
                            onViewReplies = ::openReplies,
                            voteStates = commentVoteStates,
                            snackbarHostState = commentsSnackbarHostState,
                        )
                    }
                }
                ArticleCommentEditor(editor, editorState, presentation.interactive && !presentation.repliesVisible && !commentActionsVisible, editorSnackbarHostState)
                Box { if (!presentation.repliesVisible) commentActionsContent() }
            },
        ) { measurables, constraints ->
            // 与外层 AdaptivePaneLayout 使用相同的像素取整，打开回复时保持正文宽度。
            val detailWidth = (presentation.detailWidth * density).roundToInt().coerceIn(0, constraints.maxWidth)
            val commentsX = (presentation.commentsStart * density).roundToInt().coerceIn(detailWidth, constraints.maxWidth)
            val detail = measurables[0].measure(Constraints.fixed(detailWidth, constraints.maxHeight))
            val comments = measurables.getOrNull(1)?.measure(Constraints.fixed(constraints.maxWidth - commentsX, constraints.maxHeight))
            val editor = measurables.getOrNull(2)?.measure(Constraints.fixed(constraints.maxWidth - commentsX, constraints.maxHeight))
            val actions = measurables.getOrNull(3)?.measure(Constraints.fixed(constraints.maxWidth - commentsX, constraints.maxHeight))
            layout(constraints.maxWidth, constraints.maxHeight) {
                detail.place(0, 0)
                comments?.place(commentsX, 0)
                editor?.place(commentsX, constraints.maxHeight - editor.height)
                actions?.place(commentsX, 0)
            }
        }
    } else Box(modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            // Keep detail mounted even when a wide layout returns to the comments page.
            beyondViewportPageCount = PAGE_COUNT - 1,
            userScrollEnabled = presentation.interactive && !predictiveBackInProgress && !editorVisible && !commentActionsVisible,
            key = { page -> page },
        ) { page ->
            when (page) {
                DETAIL_PAGE -> detailPage()
                COMMENTS_PAGE -> pageState.SaveableStateProvider(COMMENTS_PAGE) {
                    ArticleCommentsPage(
                        commentsState = commentsState,
                        localBlocklist = localBlocklist,
                        pendingUnblockUserIds = pendingUnblockUserIds,
                        onRetryLocalBlocklist = onRetryLocalBlocklist,
                        onUnblockUser = onUnblockUser,
                        mutations = mutations,
                        comments = comments,
                        listState = commentsListState,
                        likeNum = likeNum,
                        vote = vote,
                        onBack = ::handleBack,
                        interactionEnabled = voteEnabled,
                        isVoteCoolingDown = isVoteCoolingDown,
                        voteCooldownProgress = voteCooldownProgress,
                        onFireClick = onFireClick,
                        onHateClick = onHateClick,
                        onWriteCommentClick = openArticleEditor,
                        composerVisible = editorVisible,
                        commentActionsVisible = commentActionsVisible,
                        onReplyClick = openReplyEditor,
                        onLoadComments = onLoadComments,
                        onOrderSelected = onCommentOrderSelected,
                        onImageClick = onImageClick,
                        onLikeClicked = onCommentLikeClicked,
                        onDislikeClicked = onCommentDislikeClicked,
                        onMoreClicked = onCommentMoreClicked,
                        onViewReplies = ::openReplies,
                        voteStates = commentVoteStates,
                        snackbarHostState = commentsSnackbarHostState,
                    )
                }
            }
        }
        ArticleCommentEditor(editor, editorState, presentation.interactive && !presentation.repliesVisible && !commentActionsVisible, editorSnackbarHostState)
        if (!presentation.repliesVisible && commentActionsVisible) commentActionsContent()
    }
}

private object ArticleNavigationEventInfo : NavigationEventInfo()
