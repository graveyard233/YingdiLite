package com.graveyard.feature.news.ui.articleDetail.screen

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.BottomAppBarState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.designsystem.platform.plainTextClipEntry
import com.graveyard.core.designsystem.webview.RichContentController
import com.graveyard.core.designsystem.webview.RichContentReadingState
import com.graveyard.core.designsystem.webview.article.ArticleRichContent
import com.graveyard.core.designsystem.webview.article.ArticleScanningCardOpen
import com.graveyard.core.designsystem.webview.page.WebPageSource
import com.graveyard.core.designsystem.webview.page.WebPageState
import com.graveyard.core.designsystem.webview.page.WebPageView
import com.graveyard.core.designsystem.webview.platform.WebViewInteraction
import com.graveyard.feature.news.ui.articleDetail.toArticleAuthor
import com.graveyard.core.model.post.PostVote
import com.graveyard.core.data.result.DataException
import com.graveyard.feature.news.ui.articleDetail.component.ArticleInteractionBar
import com.graveyard.feature.news.ui.newsList.component.NewsErrorState
import com.graveyard.feature.news.ui.newsList.component.newsErrorMessage
import com.graveyard.feature.news.viewmodel.ArticleUiState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_deck_copied
import yingdilite.feature.news.generated.resources.article_deck_copy_failed
import yingdilite.feature.news.generated.resources.article_more
import yingdilite.feature.news.generated.resources.article_open_original
import yingdilite.feature.news.generated.resources.article_opening_original
import yingdilite.feature.news.generated.resources.article_refresh
import yingdilite.feature.news.generated.resources.article_switch_to_app
import yingdilite.feature.news.generated.resources.news_back
import yingdilite.feature.news.generated.resources.article_close_selection
import yingdilite.feature.news.generated.resources.news_load_failed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArticleDetailPage(
    uiState: ArticleUiState,
    onBack: () -> Unit,
    onMoreClicked: () -> Unit,
    readingState: RichContentReadingState,
    webContentHost: @Composable (@Composable () -> Unit) -> Unit,
    showingOriginal: Boolean,
    onShowingOriginalChange: (Boolean) -> Unit,
    originalPageState: WebPageState,
    onRetry: () -> Unit,
    onContentRendered: () -> Unit,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onDeckLinkClick: (type: String?, game: String?, id: String?) -> Unit = { _, _, _ -> },
    onCardOpen: (id: String, title: String) -> Unit = { _, _ -> },
    onCommunityPostOpen: (id: String, title: String) -> Unit = { _, _ -> },
    onScanningCardOpen: (ArticleScanningCardOpen) -> Unit = {},
    closeSelection: Boolean = false,
    onCommentsClick: (() -> Unit)? = null,
    contentVisible: Boolean = true,
    replyNum: String = "",
    likeNum: String = "",
    vote: PostVote = PostVote.None,
    collected: Boolean = false,
    interactionEnabled: Boolean = true,
    voteEnabled: Boolean = true,
    writeEnabled: Boolean = true,
    isVoteCoolingDown: Boolean = false,
    voteCooldownProgress: () -> Float = { 1f },
    onWriteCommentClick: () -> Unit = {},
    composerVisible: Boolean = false,
    onFireClick: (SnackbarHostState) -> Unit = {},
    onHateClick: (SnackbarHostState) -> Unit = {},
    onFavoriteClick: () -> Unit = {},
    snackbarHostState: SnackbarHostState,
) {
    // The page shell is recreated across pane layouts; retain its collapsed position.
    val topBarState = rememberSaveable(uiState.articleId, saver = TopAppBarState.Saver) {
        TopAppBarState(-Float.MAX_VALUE, 0f, 0f)
    }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state = topBarState)
    val contentController = remember(uiState.articleId) { RichContentController() }
    val originalUrl = uiState.content?.baseUrl
    val originalLoading = showingOriginal && originalPageState.error == null &&
        (originalPageState.isLoading || originalPageState.currentUrl == null)
    val showToolbar = !showingOriginal && !uiState.isLoading && uiState.error == null && uiState.content != null
    val toolbarState = rememberArticleBottomAppBarState(
        articleId = uiState.articleId,
        enabled = contentVisible && showToolbar,
    )
    val toolbarScrollEnabled by rememberUpdatedState(contentVisible && showToolbar)
    val toolbarScrollBehavior = BottomAppBarDefaults.exitAlwaysScrollBehavior(
        state = toolbarState,
        canScroll = { toolbarScrollEnabled },
        snapAnimationSpec = tween(150),
    )
    val toolbarInteractive = contentVisible && showToolbar && toolbarState.collapsedFraction < 1f
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val deckCopiedMessage = stringResource(Res.string.article_deck_copied)
    val deckCopyFailedMessage = stringResource(Res.string.article_deck_copy_failed)
    val stableSafeDrawing = WindowInsets.safeDrawing.exclude(WindowInsets.ime)
    fun copyDeckCode(code: String) {
        coroutineScope.launch {
            val copied = runCatching { clipboard.setClipEntry(plainTextClipEntry(code)) }.isSuccess
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(if (copied) deckCopiedMessage else deckCopyFailedMessage)
        }
    }
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .then(if (contentVisible && showToolbar) {
                Modifier.nestedScroll(toolbarScrollBehavior.nestedScrollConnection)
            } else Modifier)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = stableSafeDrawing,
        topBar = {
            LargeTopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    Text(
                        text = uiState.articleTitle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = (if (closeSelection) AppIcon.Close else AppIcon.ArrowBack).imageVector,
                            contentDescription = stringResource(if (closeSelection) Res.string.article_close_selection else Res.string.news_back),
                        )
                    }
                },
                actions = {
                    var menuExpanded by remember(uiState.articleId) { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = {
                            menuExpanded = true
                            onMoreClicked()
                        }) {
                            Icon(
                                imageVector = AppIcon.MoreVert.imageVector,
                                contentDescription = stringResource(Res.string.article_more),
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.article_refresh)) },
                                enabled = if (showingOriginal) !originalLoading else !uiState.isLoading,
                                onClick = {
                                    menuExpanded = false
                                    if (showingOriginal) originalPageState.reload() else onRetry()
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    val label = when {
                                        originalLoading -> Res.string.article_opening_original
                                        showingOriginal -> Res.string.article_switch_to_app
                                        else -> Res.string.article_open_original
                                    }
                                    Text(stringResource(label))
                                },
                                enabled = originalUrl != null && !originalLoading && !uiState.isLoading,
                                onClick = {
                                    menuExpanded = false
                                    onShowingOriginalChange(!showingOriginal)
                                },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (showToolbar) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (composerVisible) 0f else 1f)
                        .background(BottomAppBarDefaults.containerColor)
                        .windowInsetsPadding(stableSafeDrawing.only(WindowInsetsSides.Bottom))
                        .clipToBounds(),
                ) {
                    ArticleInteractionBar(
                        replyNum = replyNum,
                        likeNum = likeNum,
                        vote = vote,
                        collected = collected,
                        enabled = toolbarInteractive && !composerVisible,
                        interactionEnabled = interactionEnabled,
                        voteEnabled = voteEnabled,
                        writeEnabled = writeEnabled,
                        isVoteCoolingDown = isVoteCoolingDown,
                        voteCooldownProgress = voteCooldownProgress,
                        onCommentsClick = onCommentsClick,
                        onWriteCommentClick = onWriteCommentClick,
                        onFireClick = { onFireClick(snackbarHostState) },
                        onHateClick = { onHateClick(snackbarHostState) },
                        onFavoriteClick = onFavoriteClick,
                        onToTopClick = {
                            contentController.scrollToTop()
                            scrollBehavior.state.heightOffset = 0f
                            scrollBehavior.state.contentOffset = 0f
                            toolbarState.heightOffset = 0f
                            toolbarState.contentOffset = 0f
                        },
                        scrollBehavior = toolbarScrollBehavior,
                        modifier = if (toolbarInteractive) Modifier else Modifier.clearAndSetSemantics {},
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        val layoutDirection = LocalLayoutDirection.current
        // The bottom bar overlays the document; only system insets reserve space below it.
        val contentPadding = PaddingValues(
            start = paddingValues.calculateStartPadding(layoutDirection),
            top = paddingValues.calculateTopPadding(),
            end = paddingValues.calculateEndPadding(layoutDirection),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding)
                .windowInsetsPadding(stableSafeDrawing.only(WindowInsetsSides.Bottom))
                .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            when {
                showingOriginal && originalUrl != null -> webContentHost {
                    WebPageView(
                        source = WebPageSource.Url(originalUrl),
                        state = originalPageState,
                        modifier = Modifier.fillMaxSize(),
                        interaction = WebViewInteraction.NestedScroll,
                    )
                }
                uiState.isLoading -> CircularProgressIndicator()
                uiState.error != null -> NewsErrorState(
                    title = stringResource(Res.string.news_load_failed),
                    message = DataException(uiState.error).newsErrorMessage(),
                    onRetry = onRetry,
                )
                uiState.content != null -> webContentHost {
                    ArticleRichContent(
                        contentKey = "news:${uiState.content.articleId}",
                        html = uiState.content.html,
                        baseUrl = uiState.content.baseUrl,
                        author = uiState.newsAuthor.toArticleAuthor(),
                        readingState = readingState,
                        contentController = contentController,
                        contentVisible = contentVisible,
                        onContentRendered = onContentRendered,
                        onImageClick = onImageClick,
                        onCopyCode = ::copyDeckCode,
                        onDeckLinkClick = onDeckLinkClick,
                        onCardOpen = onCardOpen,
                        onCommunityPostOpen = onCommunityPostOpen,
                        onScanningCardOpen = onScanningCardOpen,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberArticleBottomAppBarState(articleId: String, enabled: Boolean): BottomAppBarState {
    val savedState = rememberSaveable(articleId, saver = BottomAppBarState.Saver) {
        BottomAppBarState(-Float.MAX_VALUE, 0f, 0f)
    }
    val currentEnabled by rememberUpdatedState(enabled)
    return remember(savedState) {
        object : BottomAppBarState by savedState {
            override var heightOffsetLimit: Float
                get() = savedState.heightOffsetLimit
                set(value) {
                    if (value == savedState.heightOffsetLimit) return
                    // Keep the same reading state when Material measures a different bar height.
                    val fraction = savedState.collapsedFraction.coerceIn(0f, 1f)
                    savedState.heightOffsetLimit = value
                    savedState.heightOffset = value * fraction
                }

            override var heightOffset: Float
                get() = savedState.heightOffset
                set(value) {
                    if (currentEnabled) savedState.heightOffset = value
                }

            override var contentOffset: Float
                get() = savedState.contentOffset
                set(value) {
                    if (currentEnabled) savedState.contentOffset = value
                }
        }
    }
}
