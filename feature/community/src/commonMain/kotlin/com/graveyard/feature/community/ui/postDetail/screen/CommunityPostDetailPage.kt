package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.designsystem.webview.RichContentController
import com.graveyard.core.designsystem.webview.RichContentReadingState
import com.graveyard.core.designsystem.webview.article.ArticleRichContent
import com.graveyard.core.designsystem.webview.article.ArticleScanningCardOpen
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.community.CommunityPostDetail
import com.graveyard.feature.community.navigation.CommunityPresentation
import com.graveyard.feature.community.ui.component.CommunityErrorState
import com.graveyard.feature.community.ui.component.CommunityQaTopBarTitle
import com.graveyard.feature.community.ui.component.communityErrorMessage
import com.graveyard.feature.community.ui.component.relativeCommunityTime
import com.graveyard.feature.community.ui.postDetail.component.CommunityPostBottomBarHeight
import com.graveyard.feature.community.ui.postDetail.component.CommunityPostNativeBody
import com.graveyard.feature.community.ui.postDetail.component.PostBackButton
import com.graveyard.feature.community.ui.postDetail.toArticleAuthor
import com.graveyard.feature.community.ui.rememberDeckCopyAction
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.*
import kotlin.time.Clock

private const val PostDetailTypeQa = 16

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommunityPostDetailPage(
    postId: Long,
    title: String,
    rawType: Int,
    result: DataResult<CommunityPostDetail>?,
    list: LazyListState,
    presentation: CommunityPresentation,
    snackbarHostState: SnackbarHostState,
    webContentController: RichContentController,
    onOpenOriginal: () -> Unit,
    onBack: () -> Unit,
    retry: () -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
    onDeckClick: (Game, Long) -> Unit,
    onDeckLinkClick: (type: String?, game: String?, id: String?) -> Unit,
    onCardOpen: (id: String, title: String) -> Unit,
    onCommunityPostOpen: (id: String, title: String) -> Unit,
    onScanningCardOpen: (ArticleScanningCardOpen) -> Unit,
    readingState: RichContentReadingState,
    contentVisible: Boolean,
    onWebScrollPositionChanged: (Double) -> Unit,
    webContentHost: @Composable (@Composable () -> Unit) -> Unit,
) {
    val post = (result as? DataResult.Success<CommunityPostDetail>)?.data
    val snackbar = snackbarHostState
    val copyCode = rememberDeckCopyAction(presentation.interactive, snackbar)
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    val failed = stringResource(Res.string.community_open_failed)
    fun openUrl(url: String) {
        if (!presentation.interactive) return
        try {
            uri.openUri(url)
        } catch (_: Exception) {
            scope.launch { snackbar.showSnackbar(failed) }
        }
    }
    val heading = when (post?.rawType ?: rawType) {
        12, 13 -> Res.string.community_article_badge
        14 -> Res.string.community_video_badge
        15 -> Res.string.community_poll
        PostDetailTypeQa -> Res.string.community_qa_badge
        17 -> Res.string.community_deck
        else -> Res.string.community_post
    }
    val postTitle = post?.title?.takeIf { it.isNotBlank() }
        ?: title.takeIf { it.isNotBlank() }
        ?: stringResource(heading)
    val topBarState = rememberSaveable(postId, saver = TopAppBarState.Saver) {
        TopAppBarState(-Float.MAX_VALUE, 0f, 0f)
    }
    val topBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state = topBarState)
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                scrollBehavior = topBarScrollBehavior,
                navigationIcon = { PostBackButton(onBack) },
                title = {
                    if ((post?.rawType ?: rawType) == PostDetailTypeQa) {
                        CommunityQaTopBarTitle(postTitle, maxLines = 2)
                    } else {
                        Text(postTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    TextButton(onClick = onOpenOriginal) {
                        Text(stringResource(Res.string.community_original))
                    }
                },
            )
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            when (result) {
                null -> CircularProgressIndicator()
                is DataResult.Failure -> CommunityErrorState(
                    stringResource(Res.string.community_detail_error), result.error.communityErrorMessage(), retry,
                )
                is DataResult.Success -> {
                    val detail = result.data
                    val time = if (detail.html != null) relativeCommunityTime(detail.created, Clock.System.now().epochSeconds) else null
                    val counts = stringResource(Res.string.community_counts, detail.likeNum, detail.replyNum)
                    val meta = listOfNotNull(time, detail.ipHome, counts).filter { it.isNotBlank() }.joinToString(" · ")
                    val tags = detail.tags.joinToString("  ") { "#$it" }
                    if (detail.html != null) {
                        // The title is shown in the collapsing app bar. Keep metadata in the document.
                        val html = remember(detail, meta, tags) {
                            buildString {
                                append("<p>").append(meta.escaped()).append("</p>")
                                if (tags.isNotEmpty()) append("<p>").append(tags.escaped()).append("</p>")
                                append(detail.html)
                            }
                        }
                        webContentHost {
                            ArticleRichContent(
                                contentKey = "community:${detail.id}",
                                html = html,
                                baseUrl = detail.originalUrl,
                                author = detail.author.toArticleAuthor(),
                                readingState = readingState,
                                contentController = webContentController,
                                contentVisible = contentVisible,
                                bottomContentPadding = CommunityPostBottomBarHeight,
                                onScrollPositionChanged = onWebScrollPositionChanged,
                                onImageClick = onImageClick,
                                onCopyCode = copyCode,
                                onDeckLinkClick = onDeckLinkClick,
                                onCardOpen = onCardOpen,
                                onCommunityPostOpen = onCommunityPostOpen,
                                onScanningCardOpen = onScanningCardOpen,
                            )
                        }
                    } else {
                        CommunityPostNativeBody(detail, meta, tags, list, ::openUrl, onImageClick, onDeckClick, copyCode)
                    }
                }
            }
        }
    }
}

private fun String.escaped() = replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
