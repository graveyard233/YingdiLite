package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.graveyard.core.data.repository.CommunityPostResult
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.designsystem.webview.RichContentController
import com.graveyard.core.designsystem.webview.RichContentReadingState
import com.graveyard.core.designsystem.webview.article.ArticleRichContent
import com.graveyard.core.designsystem.webview.article.ArticleScanningCardOpen
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.feature.community.navigation.CommunityPresentation
import com.graveyard.feature.community.ui.component.CommunityErrorState
import com.graveyard.feature.community.ui.component.CommunityQaTopBarTitle
import com.graveyard.feature.community.ui.component.communityErrorMessage
import com.graveyard.feature.community.ui.component.relativeCommunityTime
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentBlocklist
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentSections
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentActionsBinding
import com.graveyard.feature.community.ui.postDetail.component.CommunityPostBottomBarHeight
import com.graveyard.feature.community.ui.postDetail.component.NativePostSection
import com.graveyard.feature.community.ui.postDetail.component.PostBackButton
import com.graveyard.feature.community.ui.postDetail.component.communityPostInlineCommentItems
import com.graveyard.feature.community.ui.postDetail.component.communityPostNativeItems
import com.graveyard.feature.community.ui.postDetail.toArticleAuthor
import com.graveyard.feature.community.ui.rememberDeckCopyAction
import kotlin.time.Clock
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.*
import yingdilite.feature.community.generated.resources.community_search_close
import yingdilite.feature.community.generated.resources.community_search_hint
import yingdilite.feature.community.generated.resources.community_search_next
import yingdilite.feature.community.generated.resources.community_search_previous

private const val PostDetailTypeQa = 16

// HTML 正文只有一个条目，之后的分割线是工具菜单定位评论区的起点。
internal const val HtmlCommentsDividerIndex = 1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommunityPostDetailPage(
    postId: Long,
    title: String,
    rawType: Int,
    result: CommunityPostResult?,
    replyCountOverride: Int? = null,
    list: LazyListState,
    nativeSections: List<NativePostSection>,
    commentOrder: CommentOrder,
    commentSections: CommunityCommentSections?,
    blocklist: CommunityCommentBlocklist,
    commentActions: CommunityCommentActionsBinding,
    includeInlineComments: Boolean,
    presentation: CommunityPresentation,
    snackbarHostState: SnackbarHostState,
    webContentController: RichContentController,
    onOpenOriginal: () -> Unit,
    onBack: () -> Unit,
    retry: () -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
    onViewReplies: (Long) -> Unit,
    onDeckClick: (Game, Long) -> Unit,
    onDeckLinkClick: (type: String?, game: String?, id: String?) -> Unit,
    onCardOpen: (id: String, title: String) -> Unit,
    onCommunityPostOpen: (id: String, title: String) -> Unit,
    onScanningCardOpen: (ArticleScanningCardOpen) -> Unit,
    readingState: RichContentReadingState,
    contentVisible: Boolean,
    onContentRendered: () -> Unit,
    onWebScrollPositionChanged: (Double) -> Unit,
    onCommentOrder: (CommentOrder) -> Unit,
    onOpenComments: () -> Unit,
    searchActive: Boolean = false,
    searchQuery: String = "",
    searchMatchCount: Int = 0,
    searchMatchIndex: Int = 0,
    onSearchQueryChange: (String) -> Unit = {},
    onSearchPrevious: () -> Unit = {},
    onSearchNext: () -> Unit = {},
    onCloseSearch: () -> Unit = {},
    webContentHost: @Composable (@Composable () -> Unit) -> Unit,
) {
    val post = (result as? CommunityPostResult.Content)?.post
    LaunchedEffect(post?.id, contentVisible, post?.html) {
        if (contentVisible && post != null && post.html == null) {
            onContentRendered()
        }
    }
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
    val htmlScroll = if (post?.html != null && includeInlineComments) {
        remember(list, topBarState, webContentController) {
            HtmlPostScroll(list, topBarState, webContentController)
        }
    } else null
    val topBarScrollBehavior = if (htmlScroll != null) {
        // 在评论上开始新拖动时，WebView 收不到 ACTION_DOWN，需主动停止上一次网页惯性。
        LaunchedEffect(list, webContentController) {
            list.interactionSource.interactions.collect { interaction ->
                if (interaction is DragInteraction.Start) webContentController.stopScroll()
            }
        }
        // WebView 和列表已经各自派发惯性位移，顶栏不再另起动画改变视口高度。
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
            state = topBarState,
            snapAnimationSpec = null,
            flingAnimationSpec = null,
        )
    } else {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(state = topBarState)
    }
    Scaffold(
        modifier = Modifier.nestedScroll(htmlScroll ?: topBarScrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                scrollBehavior = topBarScrollBehavior,
                navigationIcon = { PostBackButton(onBack) },
                title = {
                    if (searchActive) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                modifier = Modifier.widthIn(min = 120.dp, max = 260.dp),
                                singleLine = true,
                                placeholder = { Text(stringResource(Res.string.community_search_hint)) },
                            )
                            Text(
                                text = if (searchMatchCount == 0) "0" else "${searchMatchIndex + 1}/$searchMatchCount",
                                modifier = Modifier.padding(start = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    } else if ((post?.rawType ?: rawType) == PostDetailTypeQa) {
                        CommunityQaTopBarTitle(postTitle, maxLines = 2)
                    } else {
                        Text(postTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    if (searchActive) {
                        val hasMatches = searchMatchCount > 0
                        IconButton(onClick = onSearchPrevious, enabled = hasMatches) {
                            Icon(
                                AppIcon.ExpandMore.imageVector,
                                contentDescription = stringResource(Res.string.community_search_previous),
                                modifier = Modifier.rotate(180f),
                            )
                        }
                        IconButton(onClick = onSearchNext, enabled = hasMatches) {
                            Icon(
                                AppIcon.ExpandMore.imageVector,
                                contentDescription = stringResource(Res.string.community_search_next),
                            )
                        }
                        IconButton(onClick = onCloseSearch) {
                            Icon(
                                AppIcon.Close.imageVector,
                                contentDescription = stringResource(Res.string.community_search_close),
                            )
                        }
                    } else {
                        TextButton(onClick = onOpenOriginal) {
                            Text(stringResource(Res.string.community_original))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).clipToBounds(),
        ) {
            when (result) {
                null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is CommunityPostResult.Failure -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CommunityErrorState(
                        stringResource(Res.string.community_detail_error), result.error.communityErrorMessage(), retry,
                    )
                }
                is CommunityPostResult.Unavailable -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val reason = when (result) {
                        CommunityPostResult.Unavailable.Hidden -> Res.string.community_post_hidden
                        CommunityPostResult.Unavailable.AccessDenied -> Res.string.community_post_access_denied
                        CommunityPostResult.Unavailable.NotFound -> Res.string.community_post_not_found
                    }
                    CommunityErrorState(
                        stringResource(Res.string.community_post_unavailable), stringResource(reason), retry,
                    )
                }
                is CommunityPostResult.Content -> {
                    val detail = result.post
                    // 评论回填或顶栏变化触发重组时，不让相对时间跨分钟导致整篇 HTML 重新渲染。
                    val time = if (detail.html != null) {
                        relativeCommunityTime(detail.created, remember(detail.id) { Clock.System.now().epochSeconds })
                    } else null
                    val replyCount = replyCountOverride ?: detail.replyNum
                    val counts = stringResource(Res.string.community_counts, detail.likeNum, replyCount)
                    val meta = listOfNotNull(time, detail.ipHome, counts).filter { it.isNotBlank() }.joinToString(" · ")
                    val tags = detail.tags.joinToString("  ") { "#$it" }
                    val isHtml = detail.html != null
                    val html = if (detail.html != null) {
                        // The title is shown in the collapsing app bar. Keep metadata in the document.
                        remember(detail, meta, tags) {
                            buildString {
                                append("<p>").append(meta.escaped()).append("</p>")
                                if (tags.isNotEmpty()) append("<p>").append(tags.escaped()).append("</p>")
                                append(detail.html)
                            }
                        }
                    } else {
                        null
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().clipToBounds(),
                        state = list,
                        overscrollEffect = if (htmlScroll != null) null else rememberOverscrollEffect(),
                        contentPadding = PaddingValues(
                            top = if (isHtml) 0.dp else 8.dp,
                            bottom = if (isHtml) 0.dp else 32.dp + CommunityPostBottomBarHeight,
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (isHtml) 0.dp else 16.dp),
                    ) {
                        if (html != null) {
                            item(key = "post-html", contentType = "post-html") {
                                // 网页滚出视口后仍需完成本次惯性，并能在反向滚动的同一帧接回剩余位移。
                                if (htmlScroll != null) {
                                    val container = LocalPinnableContainer.current
                                    DisposableEffect(container) {
                                        val handle = container?.pin()
                                        onDispose { handle?.release() }
                                    }
                                }
                                // 直接使用本轮列表测量的像素高度，让网页底边和下一项始终共用同一条边界。
                                val viewport = Modifier.fillMaxWidth().fillParentMaxHeight().clipToBounds()
                                Box(if (htmlScroll != null) viewport.nestedScroll(htmlScroll.web) else viewport) {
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
                                            onContentRendered = onContentRendered,
                                            onScrollPositionChanged = onWebScrollPositionChanged,
                                            onImageClick = onImageClick,
                                            onCopyCode = copyCode,
                                            onDeckLinkClick = onDeckLinkClick,
                                            onCardOpen = onCardOpen,
                                            onCommunityPostOpen = onCommunityPostOpen,
                                            onScanningCardOpen = onScanningCardOpen,
                                        )
                                    }
                                }
                            }
                        } else {
                            communityPostNativeItems(
                                sections = nativeSections,
                                post = detail,
                                meta = meta,
                                tags = tags,
                                openUrl = ::openUrl,
                                onImageClick = onImageClick,
                                onDeckClick = onDeckClick,
                                copyCode = copyCode,
                            )
                        }
                        if (includeInlineComments) {
                            if (isHtml) item(key = "post-html-comments-divider", contentType = "post-html-divider") {
                                HorizontalDivider(Modifier.fillMaxWidth().padding(top = 16.dp))
                            }
                            communityPostInlineCommentItems(
                                order = commentOrder,
                                sections = commentSections,
                                replyCount = replyCount,
                                blocklist = blocklist,
                                commentActions = commentActions.forPane(presentation.interactive),
                                controlsEnabled = presentation.interactive && contentVisible,
                                onImageClick = onImageClick,
                                onViewReplies = onViewReplies.takeIf { presentation.interactive && contentVisible },
                                onOrder = onCommentOrder,
                                onOpenAll = onOpenComments,
                            )
                            // fillParentMaxHeight 的基准会扣除 contentPadding，底栏留白放在评论之后。
                            if (isHtml) item(key = "post-html-bottom-gap", contentType = "post-html-gap") {
                                Spacer(Modifier.height(32.dp + CommunityPostBottomBarHeight))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun String.escaped() = replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
