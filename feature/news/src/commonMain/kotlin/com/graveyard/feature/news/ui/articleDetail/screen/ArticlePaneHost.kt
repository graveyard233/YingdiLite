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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.graveyard.core.designsystem.webview.RichContentReadingState
import com.graveyard.core.designsystem.component.ReplyAttachment
import com.graveyard.core.designsystem.component.ReplyEditorHost
import com.graveyard.core.designsystem.component.ReplyTarget
import com.graveyard.core.model.news.ArticleCommentOrder
import com.graveyard.core.model.news.ArticleComment
import com.graveyard.core.model.news.ArticleCommentThread
import com.graveyard.feature.news.navigation.NewsLayoutMode
import com.graveyard.feature.news.navigation.NewsPresentation
import com.graveyard.feature.news.viewmodel.ArticleCommentsUiState
import com.graveyard.feature.news.viewmodel.ArticleUiState
import com.graveyard.feature.news.viewmodel.CommentVoteUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_reply_editor_article
import yingdilite.feature.news.generated.resources.article_reply_editor_placeholder

private const val DETAIL_PAGE = 0
private const val COMMENTS_PAGE = 1
private const val PAGE_COUNT = 2

@Composable
internal fun ArticlePaneHost(
    uiState: ArticleUiState,
    commentsState: ArticleCommentsUiState,
    presentation: NewsPresentation,
    onBack: () -> Unit,
    onMoreClicked: () -> Unit,
    readingState: RichContentReadingState,
    onRetry: () -> Unit,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onViewReplies: (commentId: Long) -> Unit,
    onCardOpen: (id: String, title: String) -> Unit = { _, _ -> },
    replyNum: String = "",
    likeNum: String = "",
    vote: ArticleVote = ArticleVote.None,
    collected: Boolean = false,
    interactionEnabled: Boolean = true,
    voteEnabled: Boolean = true,
    isVoteCoolingDown: Boolean = false,
    voteCooldownProgress: () -> Float = { 1f },
    onWriteCommentClick: () -> Unit = {},
    onFireClick: (SnackbarHostState) -> Unit = {},
    onHateClick: (SnackbarHostState) -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    onLoadComments: () -> Unit,
    onCommentOrderSelected: (ArticleCommentOrder) -> Unit,
    onCommentLikeClicked: (comment: ArticleComment, parentCommentId: Long) -> Unit,
    onCommentDislikeClicked: (comment: ArticleComment, parentCommentId: Long) -> Unit,
    onCommentMoreClicked: (commentId: Long, parentCommentId: Long) -> Unit,
    commentVoteStates: Map<Long, CommentVoteUiState> = emptyMap(),
    articleSnackbarHostState: SnackbarHostState,
    commentsSnackbarHostState: SnackbarHostState,
) {
    // Keep the presenter and scroll position outside the single/dual-pane branches.
    val commentsFlow: Flow<PagingData<ArticleCommentThread>> = remember(commentsState.feed) {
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
    var editorVisible by rememberSaveable { mutableStateOf(false) }
    var editorText by rememberSaveable { mutableStateOf("") }
    var editorAttachments by remember { mutableStateOf(emptyList<ReplyAttachment>()) }
    val articleReplyAuthor = stringResource(Res.string.article_reply_editor_article)
    val articleReplyPlaceholder = stringResource(Res.string.article_reply_editor_placeholder)
    var editorTarget by remember { mutableStateOf(ReplyTarget(uiState.articleId, 0L, articleReplyAuthor, articleReplyPlaceholder)) }
    val pagerState = rememberPagerState(
        initialPage = singlePaneFocus,
        pageCount = { PAGE_COUNT },
    )
    val coroutineScope = rememberCoroutineScope()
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
    LaunchedEffect(presentation.panesSideBySide) {
        // A thread opened from the wide comments pane must also return to comments on a phone.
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
            if (event == null) return@collect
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
        isBackEnabled = presentation.interactive && (editorVisible || (!presentation.repliesVisible && commentsAwaitingBack)),
        onBackCancelled = {
            if (!editorVisible) {
                predictiveBackInProgress = false
                coroutineScope.launch { pagerState.animateScrollToPage(COMMENTS_PAGE) }
            }
        },
        onBackCompleted = {
            if (editorVisible) editorVisible = false else handleBack()
        },
    )

    if (presentation.panesSideBySide) {
        Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
                Box {
                    pageState.SaveableStateProvider(DETAIL_PAGE) {
                        ArticleDetailPage(
                            uiState = uiState,
                            onBack = ::handleBack,
                            onMoreClicked = onMoreClicked,
                            readingState = readingState,
                            onRetry = onRetry,
                            onImageClick = onImageClick,
                            onCardOpen = onCardOpen,
                            replyNum = replyNum,
                            likeNum = likeNum,
                            vote = vote,
                            collected = collected,
                            interactionEnabled = interactionEnabled,
                            voteEnabled = voteEnabled,
                            isVoteCoolingDown = isVoteCoolingDown,
                            voteCooldownProgress = voteCooldownProgress,
                            onWriteCommentClick = { editorTarget = ReplyTarget(uiState.articleId, 0L, articleReplyAuthor, articleReplyPlaceholder); editorVisible = true },
                            composerVisible = editorVisible,
                            onFireClick = onFireClick,
                            onHateClick = onHateClick,
                            onFavoriteClick = onFavoriteClick,
                            contentVisible = presentation.interactive,
                            closeSelection = presentation.layoutMode == NewsLayoutMode.ReadingTriple,
                            snackbarHostState = articleSnackbarHostState,
                        )
                    }
                }
                Box {
                    if (!presentation.repliesVisible) pageState.SaveableStateProvider(COMMENTS_PAGE) {
                        ArticleCommentsPage(
                            commentsState = commentsState,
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
                            onWriteCommentClick = { editorTarget = ReplyTarget(uiState.articleId, 0L, articleReplyAuthor, articleReplyPlaceholder); editorVisible = true },
                            composerVisible = editorVisible,
                            onReplyClick = { comment -> editorTarget = ReplyTarget(uiState.articleId, comment.id, comment.author.username, comment.content, comment.imageUrls.size); editorVisible = true },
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
                ReplyEditorHost(
                    visible = editorVisible,
                    target = editorTarget,
                    text = editorText,
                    attachments = editorAttachments,
                    onTextChange = { editorText = it },
                    onAddAttachments = { incoming -> editorAttachments = (editorAttachments + incoming).take(3) },
                    onRemoveAttachment = { editorAttachments = editorAttachments - it },
                    onDismiss = { editorVisible = false },
                    onSend = { /* TODO: connect create-comment */ },
                    modifier = Modifier.fillMaxSize(),
                )
            },
        ) { measurables, constraints ->
            val detailWidth = (presentation.detailWidth * density).toInt().coerceIn(0, constraints.maxWidth)
            val commentsX = (presentation.commentsStart * density).toInt().coerceIn(detailWidth, constraints.maxWidth)
            val detail = measurables[0].measure(Constraints.fixed(detailWidth, constraints.maxHeight))
            val comments = measurables.getOrNull(1)?.measure(Constraints.fixed(constraints.maxWidth - commentsX, constraints.maxHeight))
            val editor = measurables.getOrNull(2)?.measure(Constraints.fixed(constraints.maxWidth - commentsX, constraints.maxHeight))
            layout(constraints.maxWidth, constraints.maxHeight) {
                detail.place(0, 0)
                comments?.place(commentsX, 0)
                editor?.place(commentsX, constraints.maxHeight - editor.height)
            }
        }
    } else Box(Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = presentation.interactive && !predictiveBackInProgress,
            key = { page -> page },
        ) { page ->
            pageState.SaveableStateProvider(page) {
                when (page) {
                    DETAIL_PAGE -> ArticleDetailPage(
                        uiState = uiState,
                        onBack = ::handleBack,
                        onMoreClicked = onMoreClicked,
                        readingState = readingState,
                        contentVisible = presentation.interactive && pagerState.settledPage == DETAIL_PAGE,
                        onRetry = onRetry,
                        onImageClick = onImageClick,
                        onCardOpen = onCardOpen,
                        replyNum = replyNum,
                        likeNum = likeNum,
                        vote = vote,
                        collected = collected,
                        interactionEnabled = interactionEnabled,
                        voteEnabled = voteEnabled,
                        isVoteCoolingDown = isVoteCoolingDown,
                        voteCooldownProgress = voteCooldownProgress,
                        onFireClick = onFireClick,
                        onHateClick = onHateClick,
                        onWriteCommentClick = { editorTarget = ReplyTarget(uiState.articleId, 0L, articleReplyAuthor, articleReplyPlaceholder); editorVisible = true },
                        composerVisible = editorVisible,
                        onFavoriteClick = onFavoriteClick,
                        onCommentsClick = {
                            if (presentation.interactive) {
                                coroutineScope.launch { pagerState.animateScrollToPage(COMMENTS_PAGE) }
                            }
                        },
                        snackbarHostState = articleSnackbarHostState,
                    )

                    COMMENTS_PAGE -> ArticleCommentsPage(
                        commentsState = commentsState,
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
                        onWriteCommentClick = { editorTarget = ReplyTarget(uiState.articleId, 0L, articleReplyAuthor, articleReplyPlaceholder); editorVisible = true },
                        composerVisible = editorVisible,
                        onReplyClick = { comment -> editorTarget = ReplyTarget(uiState.articleId, comment.id, comment.author.username, comment.content, comment.imageUrls.size); editorVisible = true },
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
        ReplyEditorHost(
            visible = editorVisible,
            target = editorTarget,
            text = editorText,
            attachments = editorAttachments,
            onTextChange = { editorText = it },
            onAddAttachments = { incoming -> editorAttachments = (editorAttachments + incoming).take(3) },
            onRemoveAttachment = { editorAttachments = editorAttachments - it },
            onDismiss = { editorVisible = false },
            onSend = { /* TODO: connect create-comment */ },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

private object ArticleNavigationEventInfo : NavigationEventInfo()
