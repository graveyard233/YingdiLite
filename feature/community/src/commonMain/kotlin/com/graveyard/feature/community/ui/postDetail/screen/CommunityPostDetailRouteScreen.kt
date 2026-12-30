package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.comment.CommentActionsController
import com.graveyard.core.data.comment.CommentEditorController
import com.graveyard.core.data.post.PostInteractionFeedback
import com.graveyard.core.data.post.PostInteractionState
import com.graveyard.core.data.result.DataError
import com.graveyard.core.designsystem.component.comment.CommentActionsHost
import com.graveyard.core.designsystem.component.comment.CommentEditorHost
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthResult
import com.graveyard.core.designsystem.navigation.auth.UserRelationshipAuthAction
import com.graveyard.core.designsystem.platform.plainTextClipEntry
import com.graveyard.core.designsystem.webview.RichContentController
import com.graveyard.core.designsystem.webview.article.ArticleScanningCardOpen
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.post.PostVote
import com.graveyard.core.model.post.PostVoteCooldownMillis
import com.graveyard.feature.community.navigation.CommunityPostAuthAction
import com.graveyard.feature.community.navigation.LocalCommunityPresentation
import com.graveyard.feature.community.navigation.toAuthAction
import com.graveyard.feature.community.ui.postDetail.component.CommunityCommentSections
import com.graveyard.feature.community.ui.postDetail.component.NativePostSection
import com.graveyard.feature.community.ui.postDetail.component.PostBodySearch
import com.graveyard.feature.community.ui.postDetail.component.PostBodySearchEffect
import com.graveyard.feature.community.ui.postDetail.component.deckExportStart
import com.graveyard.feature.community.ui.postDetail.component.nativePostSections
import com.graveyard.feature.community.ui.postDetail.component.rememberCommunityCommentActionsBinding
import com.graveyard.feature.community.ui.postDetail.component.rememberCommunityCommentBlocklist
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostContentViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostDetailViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_open_failed
import yingdilite.feature.community.generated.resources.community_post_already_hated
import yingdilite.feature.community.generated.resources.community_post_already_liked
import yingdilite.feature.community.generated.resources.community_post_auth_collect
import yingdilite.feature.community.generated.resources.community_post_auth_hate
import yingdilite.feature.community.generated.resources.community_post_auth_like
import yingdilite.feature.community.generated.resources.community_post_interaction_failed
import yingdilite.feature.community.generated.resources.community_post_interaction_sync_failed
import yingdilite.feature.community.generated.resources.community_post_link_copied
import yingdilite.feature.community.generated.resources.community_post_link_copy_failed

/** 正文和评论在社区模块内组合，共用导航层提供的图片查看入口。 */
@Composable
fun CommunityPostDetailRouteScreen(
    actionsHost: CommentActionsHost<CommentActionsController>,
    editorHost: CommentEditorHost<CommentEditorController, Comment>,
    postId: Long,
    title: String,
    rawType: Int,
    interactive: Boolean,
    authState: AuthState,
    authResult: AuthResult?,
    onTakeAuthResult: (AuthResult) -> AuthResult?,
    onRequireLogin: (AuthContinuation, String) -> Unit,
    canInteractNow: () -> Boolean,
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
    val viewModel = koinViewModel<CommunityPostDetailViewModel> {
        parametersOf(postId, content.state, content.votes, content.drafts)
    }
    val state by content.state.collectAsState()
    val commentsAvailable = state.commentsAvailable
    val session = viewModel.comments.collectAsState().value
    val commentMutations by viewModel.commentMutations.collectAsState(initial = com.graveyard.core.data.comment.CommentMutationState())
    val currentPresentation = LocalCommunityPresentation.current
    val snackbar = remember { SnackbarHostState() }
    val menu = actionsHost(
        viewModel.actions, interactive && !currentPresentation.repliesVisible, snackbar, authResult,
        onTakeAuthResult, canInteractNow,
    ) { onRequireLogin(UserRelationshipAuthAction, it) }
    val editor = editorHost(
        viewModel.commentEditor, interactive && !currentPresentation.repliesVisible && menu == null,
        authResult, onTakeAuthResult, canInteractNow, onRequireLogin,
    )
    val editorVisible = editor.isVisible && commentsAvailable
    val presentation = currentPresentation.copy(interactive = interactive && !editorVisible)
    val commentMenu = menu.takeIf { commentsAvailable && !presentation.repliesVisible && !editorVisible }
    val commentsInteractive = interactive && !presentation.repliesVisible && commentMenu == null && !editorVisible
    val blocklist = rememberCommunityCommentBlocklist(
        viewModel.blocklist, commentsInteractive && commentsAvailable, snackbar,
    )
    val commentActions = rememberCommunityCommentActionsBinding(
        viewModel.votes, viewModel.actions, postId, interactive && !editorVisible, commentsAvailable, authState, authResult,
        onTakeAuthResult, onRequireLogin, canInteractNow, snackbar,
        onReply = editor.reply,
        blockedUserIds = blocklist.blockedUserIds,
    )
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    val openFailed = stringResource(Res.string.community_open_failed)
    // 换排序时同时切换分页和元数据，避免新列表短暂使用上一份热评。追加快照只在列表内读取。
    val sections = session.feed?.takeIf { commentsAvailable }?.let { feed ->
        key(feed) {
            val comments = feed.comments.collectAsLazyPagingItems()
            val metadata = feed.state.collectAsState().value.metadata
            remember(comments, session.order, metadata, commentMutations) {
                CommunityCommentSections(comments, session.order, metadata, commentMutations)
            }
        }
    }
    // 并排时正文不含评论。独立保存两种布局的位置，避免短列表把单栏的评论索引截断。
    val inlineBodyList = rememberLazyListState()
    val wideBodyList = rememberLazyListState()
    val bodyList = if (presentation.panesSideBySide) wideBodyList else inlineBodyList
    val commentsList = rememberLazyListState()
    val post = state.post
    val userId = (authState as? AuthState.Authenticated)?.userId
    val interaction by content.interaction.collectAsState(initial = PostInteractionState())
    val viewer = interaction.viewer?.takeIf { it.userId == userId }?.interaction
    val actionsEnabled = interactive && post != null && authState != AuthState.Restoring && authResult == null
    val voteEnabled = actionsEnabled && interaction.canVote
    val collectEnabled = actionsEnabled && interaction.canCollect
    val progress = remember(postId, userId) { Animatable(1f) }
    LaunchedEffect(progress, interaction.isVoteCoolingDown) {
        if (interaction.isVoteCoolingDown) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(PostVoteCooldownMillis))
        } else {
            progress.snapTo(1f)
        }
    }
    val loginLike = stringResource(Res.string.community_post_auth_like)
    val loginHate = stringResource(Res.string.community_post_auth_hate)
    val loginCollect = stringResource(Res.string.community_post_auth_collect)
    val alreadyLiked = stringResource(Res.string.community_post_already_liked)
    val alreadyHated = stringResource(Res.string.community_post_already_hated)
    val syncFailed = stringResource(Res.string.community_post_interaction_sync_failed)
    val writeFailed = stringResource(Res.string.community_post_interaction_failed)
    val currentCanInteract by rememberUpdatedState(canInteractNow)
    fun requireLogin(action: CommunityPostAuthAction) {
        if (!currentCanInteract() || !content.isGuest()) return
        val message = when (action) {
            is CommunityPostAuthAction.SetVote -> if (action.vote == PostVote.Hate) loginHate else loginLike
            is CommunityPostAuthAction.SetCollected -> loginCollect
        }
        onRequireLogin(action, message)
    }
    fun submit(action: CommunityPostAuthAction) {
        if (!actionsEnabled || !currentCanInteract()) return
        when (authState) {
            AuthState.Guest -> requireLogin(action)
            is AuthState.Authenticated -> content.performInteraction(
                action, authState.userId,
                canWrite = { currentCanInteract() },
            )
            AuthState.Restoring -> Unit
        }
    }
    LaunchedEffect(userId, interactive, post?.id, authResult) {
        if (userId != null && interactive && post != null && authResult == null && currentCanInteract()) {
            content.syncInteraction(userId)
        }
    }
    LaunchedEffect(authResult, userId, interactive, state.result != null, interaction.canVote, interaction.canCollect) {
        val result = authResult ?: return@LaunchedEffect
        if (!interactive || userId == null || result.userId != userId || state.result == null) return@LaunchedEffect
        val action = result.request.continuation as? CommunityPostAuthAction ?: return@LaunchedEffect
        if (post != null && !content.canSubmit(userId, action)) return@LaunchedEffect
        val claimed = onTakeAuthResult(result) ?: return@LaunchedEffect
        if (post != null) content.performInteraction(action, claimed.userId, resumedAfterLogin = true) {
            currentCanInteract()
        }
    }
    val handleFeedback by rememberUpdatedState<(PostInteractionFeedback) -> Unit>({ feedback ->
        if (currentCanInteract()) {
            val message = when (feedback) {
                is PostInteractionFeedback.LoginRequired -> {
                    requireLogin(feedback.intent.toAuthAction())
                    null
                }
                is PostInteractionFeedback.AlreadyVoted ->
                    if (feedback.vote == PostVote.Hate) alreadyHated else alreadyLiked
                PostInteractionFeedback.SyncFailed -> syncFailed
                is PostInteractionFeedback.WriteFailed ->
                    (feedback.error as? DataError.Business)?.retMsg?.takeIf { it.isNotBlank() } ?: writeFailed
            }
            if (message != null) scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(message)
            }
        }
    })
    LaunchedEffect(content, interactive) {
        if (!interactive) return@LaunchedEffect
        content.feedback.collect { feedback ->
            feedback?.let(content::takeFeedback)?.let(handleFeedback)
        }
    }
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
    val search = remember(postId) { PostBodySearch() }
    val keyboard = LocalSoftwareKeyboardController.current
    var htmlGeneration by remember(postId, post?.html) { mutableIntStateOf(0) }
    val exportStart = remember(post) {
        if (post?.rawType == 17 && post.deck != null) deckExportStart(post.text) else null
    }
    var exportExpanded by rememberSaveable(postId) { mutableStateOf(false) }
    val nativeText = remember(post, exportExpanded) {
        val text = post?.text.orEmpty()
        if (exportStart != null && !exportExpanded) text.take(exportStart).trimEnd() else text
    }
    PostBodySearchEffect(
        search, bodyList, nativeText, nativeSections.indexOf(NativePostSection.Text),
        webContentController.takeIf { post?.html != null }, htmlGeneration, presentation.interactive,
    )
    fun closeSearch() {
        keyboard?.hide()
        search.state.close()
    }
    val clipboard = LocalClipboard.current
    val linkCopiedMessage = stringResource(Res.string.community_post_link_copied)
    val linkCopyFailedMessage = stringResource(Res.string.community_post_link_copy_failed)
    fun copyPostLink() {
        if (!presentation.interactive) return
        val url = post?.originalUrl?.takeIf { it.isNotBlank() } ?: "https://mob.iyingdi.com/post/$postId"
        scope.launch {
            val message = try {
                clipboard.setClipEntry(plainTextClipEntry(url))
                linkCopiedMessage
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                linkCopyFailedMessage
            }
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }
    fun sharePost() {
        if (!presentation.interactive) return
        // TODO: connect the confirmed share entry once title and payload rules are decided.
    }
    fun openOriginal() {
        if (!presentation.interactive) return
        try {
            uri.openUri(post?.originalUrl ?: "https://mob.iyingdi.com/post/$postId")
        } catch (_: Exception) {
            scope.launch { snackbar.showSnackbar(openFailed) }
        }
    }
    var webAtTop by remember(postId) { mutableStateOf(false) }
    val htmlRendered = htmlGeneration > 0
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
        likeNum = interaction.likeNum?.takeIf { viewer != null } ?: post?.likeNum,
        snackbarHostState = snackbar,
        commentMenu = commentMenu,
        commentEditor = editor.content.takeIf { editorVisible },
        onWriteCommentClick = if (commentsInteractive && commentsAvailable && post != null) {
            { editor.write(title, "") }
        } else null,
        liked = viewer?.vote == PostVote.Like,
        hated = viewer?.vote == PostVote.Hate,
        collected = viewer?.collected == true,
        isVoteCoolingDown = interaction.isVoteCoolingDown,
        voteCooldownProgress = { progress.value },
        onFireClick = if (voteEnabled) {
            { submit(CommunityPostAuthAction.SetVote(postId, PostVote.Like)) }
        } else null,
        onHateClick = if (voteEnabled) {
            { submit(CommunityPostAuthAction.SetVote(postId, PostVote.Hate)) }
        } else null,
        onFavoriteClick = if (collectEnabled) {
            { submit(CommunityPostAuthAction.SetCollected(postId, viewer?.collected != true)) }
        } else null,
        search = search.state,
        searchEnabled = post != null && (post.html == null || htmlRendered),
        onShare = ::sharePost,
        onCopyLink = ::copyPostLink,
        onCloseSearch = ::closeSearch,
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
        body = { visible ->
            CommunityPostDetailPage(
                postId = postId,
                title = title,
                rawType = rawType,
                result = state.result,
                replyCountOverride = commentMutations.postReplyCount?.toInt(),
                list = bodyList,
                nativeSections = nativeSections,
                commentOrder = session.order,
                commentSections = sections,
                blocklist = blocklist.forPane(visible),
                commentActions = commentActions.forPane(commentsInteractive),
                includeInlineComments = !presentation.panesSideBySide,
                presentation = presentation.copy(interactive = interactive && (presentation.panesSideBySide || commentMenu == null)),
                snackbarHostState = snackbar,
                webContentController = webContentController,
                onOpenOriginal = ::openOriginal,
                onBack = {
                    if (search.state.active) keyboard?.hide()
                    onBack()
                },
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
                search = search,
                nativeText = nativeText,
                exportExpanded = exportExpanded,
                onToggleExport = if (exportStart != null) { { exportExpanded = !exportExpanded } } else null,
                onContentRendered = {
                    if (post?.html != null) htmlGeneration++
                    if (visible && interactive) viewModel.markCommunityPostRead(title)
                },
                onWebScrollPositionChanged = {
                    search.state.onScrollPositionChanged(it)
                    webAtTop = it <= 0.5
                },
                onCommentOrder = changeOrder,
                webContentHost = webContentHost,
            )
        },
        comments = { visible, commentsFocus, toolbarCollapsedFraction, backToBody, viewReplies ->
            CommunityPostCommentsPage(
                session.order, sections, commentsList, blocklist.forPane(visible), commentActions,
                presentation.copy(interactive = commentsInteractive),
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
    editor.feedbackHost()
}
