package com.graveyard.feature.news.ui.articleDetail.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.comment.CommentActionsController
import com.graveyard.core.data.post.PostInteractionFeedback
import com.graveyard.core.data.post.PostInteractionState
import com.graveyard.core.data.result.DataError
import com.graveyard.core.designsystem.component.ReplyTarget
import com.graveyard.core.designsystem.component.comment.CommentActionsHost
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthResult
import com.graveyard.core.designsystem.navigation.auth.UserRelationshipAuthAction
import com.graveyard.core.designsystem.navigation.auth.OpenCommentEditorAuthAction
import com.graveyard.core.designsystem.webview.article.ArticleScanningCardOpen
import com.graveyard.core.model.comment.CommentVote
import com.graveyard.core.model.post.PostVote
import com.graveyard.core.model.post.PostVoteCooldownMillis
import com.graveyard.feature.news.navigation.ArticleAuthAction
import com.graveyard.feature.news.navigation.LocalNewsPresentation
import com.graveyard.feature.news.navigation.NewsPresentation
import com.graveyard.feature.news.navigation.toAuthAction
import com.graveyard.feature.news.ui.articleDetail.component.CommentEditorFeedback
import com.graveyard.feature.news.ui.articleDetail.component.HearthstoneCardDialog
import com.graveyard.feature.news.ui.articleDetail.component.LocalBlocklistFeedback
import com.graveyard.feature.news.ui.articleDetail.component.rememberArticleCommentVoteBinding
import com.graveyard.feature.news.ui.articleDetail.component.toAuthAction
import com.graveyard.feature.news.viewmodel.ArticleViewModel
import com.graveyard.core.data.comment.CommentMutationState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_already_hated
import yingdilite.feature.news.generated.resources.article_already_liked
import yingdilite.feature.news.generated.resources.article_auth_collect
import yingdilite.feature.news.generated.resources.article_auth_comment
import yingdilite.feature.news.generated.resources.article_auth_hate
import yingdilite.feature.news.generated.resources.article_auth_like
import yingdilite.feature.news.generated.resources.article_card_unsupported_game
import yingdilite.feature.news.generated.resources.article_comment_auth_dislike
import yingdilite.feature.news.generated.resources.article_comment_auth_like
import yingdilite.feature.news.generated.resources.article_interaction_failed
import yingdilite.feature.news.generated.resources.article_interaction_sync_failed
import yingdilite.feature.news.generated.resources.news_error_parsing

@Composable
fun ArticleRouteScreen(
    actionsHost: CommentActionsHost<CommentActionsController>,
    articleId: String,
    articleTitle: String,
    onBack: () -> Unit,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onViewReplies: (commentId: Long) -> Unit,
    authState: AuthState,
    authResult: AuthResult?,
    onTakeAuthResult: (AuthResult) -> AuthResult?,
    onRequireLogin: (AuthContinuation, String) -> Unit,
    canInteractNow: () -> Boolean = { true },
    onDeckLinkClick: (type: String?, game: String?, id: String?) -> Unit = { _, _, _ -> },
    onCardOpen: (id: String, title: String) -> Unit = { _, _ -> },
    onCommunityPostOpen: (id: String, title: String) -> Unit = { _, _ -> },
    replyNum: String = "",
    likeNum: String = "",
    onWriteCommentClick: () -> Unit = {},
    presentation: NewsPresentation = LocalNewsPresentation.current,
    viewModel: ArticleViewModel = koinViewModel { parametersOf(articleId, articleTitle) },
) {
    val articleSnackbarHostState = remember { SnackbarHostState() }
    val commentsSnackbarHostState = remember { SnackbarHostState() }
    val editorSnackbarHostState = remember { SnackbarHostState() }
    val editor = viewModel.commentEditor
    val editorState by editor.state.collectAsStateWithLifecycle()
    val mutations by viewModel.commentMutationState.collectAsStateWithLifecycle(initialValue = CommentMutationState())
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cardState by viewModel.hearthstoneCardState.collectAsStateWithLifecycle()
    val cardDialogVisible = presentation.interactive && cardState != null
    val menu = actionsHost(
        viewModel.commentActions, presentation.interactive && !presentation.repliesVisible && !cardDialogVisible,
        commentsSnackbarHostState, authResult, onTakeAuthResult, canInteractNow,
    ) { onRequireLogin(UserRelationshipAuthAction, it) }
    val commentActionsVisible = menu != null && !presentation.repliesVisible
    val interaction by viewModel.interaction.collectAsState(initial = PostInteractionState())
    val interactionFeedback by viewModel.interactionFeedback.collectAsStateWithLifecycle()
    val voteCooldownProgress = remember { Animatable(1f) }
    LaunchedEffect(interaction.isVoteCoolingDown) {
        if (interaction.isVoteCoolingDown) {
            voteCooldownProgress.snapTo(0f)
            voteCooldownProgress.animateTo(1f, tween(durationMillis = PostVoteCooldownMillis))
        } else {
            voteCooldownProgress.snapTo(1f)
        }
    }
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val localBlocklist by viewModel.localBlocklistState.collectAsStateWithLifecycle()
    val localBlocklistActions by viewModel.localBlocklistActions.collectAsStateWithLifecycle()
    val userId = (authState as? AuthState.Authenticated)?.userId
    val commentVotes = rememberArticleCommentVoteBinding(
        viewModel.commentVotes, articleId.toLongOrNull() ?: 0L, presentation.interactive, authState, authResult,
        onTakeAuthResult, onRequireLogin, canInteractNow, commentsSnackbarHostState,
    )
    val parsedContent = uiState.content
    val viewer = interaction.viewer?.takeIf { userId != null && it.userId == userId }?.interaction
    val coroutineScope = rememberCoroutineScope()
    val remoteReplyNum = parsedContent?.replyNum.orEmpty().ifEmpty { replyNum }
    val resolvedReplyNum = mutations.articleCount?.let { count ->
        maxOf(count, remoteReplyNum.toLongOrNull() ?: 0L).toString()
    } ?: remoteReplyNum
    val resolvedLikeNum = interaction.likeNum?.takeIf { viewer != null }?.toString()
        ?: parsedContent?.likeNum.orEmpty().ifEmpty { likeNum }
    val actionsEnabled = presentation.interactive && authState != AuthState.Restoring &&
        !uiState.isLoading && parsedContent != null && !interaction.isBusy && authResult == null
    val writeEnabled = presentation.interactive && authState != AuthState.Restoring &&
        !uiState.isLoading && parsedContent != null && authResult == null
    val voteEnabled = actionsEnabled && !interaction.isVoteCoolingDown
    val likeMessage = stringResource(Res.string.article_auth_like)
    val hateMessage = stringResource(Res.string.article_auth_hate)
    val collectMessage = stringResource(Res.string.article_auth_collect)
    val commentLikeMessage = stringResource(Res.string.article_comment_auth_like)
    val commentDislikeMessage = stringResource(Res.string.article_comment_auth_dislike)
    val commentMessage = stringResource(Res.string.article_auth_comment)
    val openEditor: (ReplyTarget) -> Unit = open@{ target ->
        if (!presentation.interactive || authState == AuthState.Restoring || authResult != null) return@open
        viewModel.commentActions.dismiss()
        when (authState) {
            AuthState.Guest -> onRequireLogin(target.toAuthAction(), commentMessage)
            is AuthState.Authenticated -> editor.open(target)
            AuthState.Restoring -> Unit
        }
    }
    fun openScanningCard(message: ArticleScanningCardOpen) {
        if (!presentation.interactive) return
        if (message.game != "hearthstone") {
            coroutineScope.launch {
                articleSnackbarHostState.showSnackbar(getString(Res.string.article_card_unsupported_game))
            }
            return
        }
        val id = message.cardId.toLongOrNull()?.takeIf { it > 0L }
        if (id == null) {
            coroutineScope.launch {
                articleSnackbarHostState.showSnackbar(getString(Res.string.news_error_parsing))
            }
            return
        }
        viewModel.commentActions.dismiss()
        viewModel.openHearthstoneCard(id, message.cardName, message.imageUrl)
    }
    val alreadyLikedMessage = stringResource(Res.string.article_already_liked)
    val alreadyHatedMessage = stringResource(Res.string.article_already_hated)
    fun loginMessage(action: ArticleAuthAction) = when (action) {
        is ArticleAuthAction.OpenCommentEditor -> commentMessage
        is ArticleAuthAction.SetVote -> if (action.vote == PostVote.Hate) hateMessage else likeMessage
        is ArticleAuthAction.SetCollected -> collectMessage
        is ArticleAuthAction.SetCommentVote -> if (action.vote == CommentVote.Dislike) commentDislikeMessage else commentLikeMessage
    }
    val currentCanInteract by rememberUpdatedState(canInteractNow)
    // 点火、点踩失败时在发起点击的底栏上提示（正文页或评论页）。
    var voteSnackbarHostState by remember { mutableStateOf(articleSnackbarHostState) }
    fun submit(action: ArticleAuthAction) {
        if (!actionsEnabled || !currentCanInteract()) return
        when (authState) {
            AuthState.Guest -> {
                if (action is ArticleAuthAction.OpenCommentEditor) {
                    onRequireLogin(
                        OpenCommentEditorAuthAction(action.postId, action.parentId, action.rootCommentId,
                            action.authorName, action.excerpt, action.imageCount),
                        commentMessage,
                    )
                } else onRequireLogin(action, loginMessage(action))
            }
            // 同向点击也交给 ViewModel：先静默回查，回查后仍同向才提示“已经点赞了”。
            is AuthState.Authenticated -> viewModel.performInteraction(action, authState.userId) { currentCanInteract() }
            AuthState.Restoring -> Unit
        }
    }
    fun submitVote(vote: PostVote, snackbarHostState: SnackbarHostState) {
        if (!voteEnabled) return
        voteSnackbarHostState = snackbarHostState
        articleId.toLongOrNull()?.let { submit(ArticleAuthAction.SetVote(it, vote)) }
    }

    LaunchedEffect(userId, presentation.interactive, uiState.isLoading) {
        if (userId != null && presentation.interactive && !uiState.isLoading && authResult == null &&
            currentCanInteract()) {
            viewModel.syncInteraction(userId)
        }
    }
    LaunchedEffect(authResult?.request?.requestId, userId, presentation.interactive, uiState.isLoading, interaction.isBusy) {
        // 评论赞踩的续接由 rememberArticleCommentVoteBinding 认领，不受文章加载和互动 isBusy 影响。
        if (authResult?.request?.continuation is OpenCommentEditorAuthAction ||
            authResult?.request?.continuation is ArticleAuthAction.OpenCommentEditor ||
            authResult?.request?.continuation is ArticleAuthAction.SetCommentVote ||
            authResult?.request?.continuation == UserRelationshipAuthAction) return@LaunchedEffect
        if (presentation.interactive && authResult != null && userId == authResult.userId &&
            viewModel.canAcceptInteraction(authResult.userId)) {
            if (!currentCanInteract()) return@LaunchedEffect
            val claimed = onTakeAuthResult(authResult) ?: return@LaunchedEffect
            val action = when (val continuation = claimed.request.continuation) {
                is OpenCommentEditorAuthAction -> ArticleAuthAction.OpenCommentEditor(
                    continuation.postId, continuation.parentId, continuation.rootCommentId,
                    continuation.authorName, continuation.excerpt, continuation.imageCount,
                )
                is ArticleAuthAction -> continuation
                else -> null
            }
            if (action != null) {
                viewModel.performInteraction(action, claimed.userId, resumedAfterLogin = true) { currentCanInteract() }
            }
        }
    }
    LaunchedEffect(interactionFeedback, presentation.interactive) {
        val pending = interactionFeedback ?: return@LaunchedEffect
        if (!presentation.interactive || !currentCanInteract()) return@LaunchedEffect
        val feedback = viewModel.takeInteractionFeedback(pending) ?: return@LaunchedEffect
        // 认领后再显示：显示期间 interactionFeedback 变为 null 会取消本协程，但提示已经认领，不会重复。
        coroutineScope.launch {
            when (feedback) {
                is PostInteractionFeedback.LoginRequired -> {
                    val action = feedback.intent.toAuthAction()
                    onRequireLogin(action, loginMessage(action))
                }
                is PostInteractionFeedback.AlreadyVoted -> voteSnackbarHostState.showSnackbar(
                    if (feedback.vote == PostVote.Like) alreadyLikedMessage else alreadyHatedMessage,
                )
                PostInteractionFeedback.SyncFailed -> articleSnackbarHostState.showSnackbar(
                    getString(Res.string.article_interaction_sync_failed),
                )
                is PostInteractionFeedback.WriteFailed -> articleSnackbarHostState.showSnackbar(
                    (feedback.error as? DataError.Business)?.retMsg?.takeIf { it.isNotBlank() }
                        ?: getString(Res.string.article_interaction_failed),
                )
            }
        }
    }
    LocalBlocklistFeedback(
        localBlocklistActions.feedback,
        presentation.interactive && !presentation.repliesVisible && !commentActionsVisible && !cardDialogVisible,
        commentsSnackbarHostState, viewModel::consumeLocalBlocklistFeedback,
    )
    CommentEditorFeedback(
        editor, presentation.interactive && !presentation.repliesVisible && !commentActionsVisible,
        editorSnackbarHostState,
    ) { target ->
        onRequireLogin(target.toAuthAction(), commentMessage)
    }
    ArticlePaneHost(
        modifier = Modifier.blur(if (cardDialogVisible) 24.dp else 0.dp),
        uiState = uiState,
        commentsState = commentsState,
        localBlocklist = localBlocklist,
        pendingUnblockUserIds = localBlocklistActions.pendingUserIds,
        onRetryLocalBlocklist = viewModel::retryLocalBlocklist,
        onUnblockUser = { userId ->
            if (presentation.interactive && !presentation.repliesVisible && !commentActionsVisible && !cardDialogVisible) {
                viewModel.unblockUser(userId)
            }
        },
        replyNum = resolvedReplyNum,
        likeNum = resolvedLikeNum,
        vote = viewer?.vote ?: PostVote.None,
        collected = viewer?.collected == true,
        interactionEnabled = actionsEnabled,
        voteEnabled = voteEnabled,
        writeEnabled = writeEnabled,
        isVoteCoolingDown = interaction.isVoteCoolingDown,
        voteCooldownProgress = { voteCooldownProgress.value },
        presentation = presentation,
        commentActionsVisible = commentActionsVisible,
        commentActionsContent = { menu?.invoke() },
        onBack = onBack,
        onMoreClicked = viewModel::onMoreClicked,
        readingState = viewModel.readingState,
        onRetry = viewModel::loadArticle,
        onContentRendered = viewModel::markArticleRead,
        onImageClick = onImageClick,
        onDeckLinkClick = onDeckLinkClick,
        onViewReplies = { commentId ->
            viewModel.commentActions.dismiss()
            onViewReplies(commentId)
        },
        onCardOpen = onCardOpen,
        onCommunityPostOpen = onCommunityPostOpen,
        onScanningCardOpen = ::openScanningCard,
        onLoadComments = viewModel::loadComments,
        onCommentOrderSelected = viewModel::selectCommentOrder,
        commentVotes = commentVotes,
        cardDialogVisible = cardDialogVisible,
        articleSnackbarHostState = articleSnackbarHostState,
        commentsSnackbarHostState = commentsSnackbarHostState,
        onCommentMoreClicked = { comment, parentId ->
            if (presentation.interactive && !presentation.repliesVisible && !cardDialogVisible &&
                !editorState.visible && authResult == null && currentCanInteract()
            ) viewModel.commentActions.open(comment, parentId)
        },
        editor = editor, editorState = editorState, mutations = mutations,
        onOpenEditor = openEditor, editorSnackbarHostState = editorSnackbarHostState,
        onFireClick = { snackbarHostState -> submitVote(PostVote.Like, snackbarHostState) },
        onHateClick = { snackbarHostState -> submitVote(PostVote.Hate, snackbarHostState) },
        onFavoriteClick = { articleId.toLongOrNull()?.let { submit(ArticleAuthAction.SetCollected(it, viewer?.collected != true)) } },
    )
    if (cardDialogVisible) cardState?.let { state ->
        HearthstoneCardDialog(
            state = state,
            onDismiss = viewModel::dismissHearthstoneCard,
            onRetry = viewModel::retryHearthstoneCard,
        )
    }
}
