package com.graveyard.feature.news.ui.articleDetail.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import com.graveyard.core.data.repository.ArticleVote
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.result.DataError
import com.graveyard.core.model.news.ArticleComment
import com.graveyard.core.model.news.ArticleCommentVote
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthResult
import com.graveyard.feature.news.navigation.ArticleAuthAction
import com.graveyard.feature.news.navigation.UserRelationshipAuthAction
import com.graveyard.feature.news.navigation.LocalNewsPresentation
import com.graveyard.feature.news.navigation.NewsPresentation
import com.graveyard.core.designsystem.component.ReplyTarget
import com.graveyard.feature.news.ui.articleDetail.component.CommentVoteFeedback
import com.graveyard.feature.news.ui.articleDetail.component.CommentEditorFeedback
import com.graveyard.feature.news.ui.articleDetail.component.CommentActionFeedback
import com.graveyard.feature.news.ui.articleDetail.component.CommentActionsSheet
import com.graveyard.feature.news.ui.articleDetail.component.LocalBlocklistFeedback
import com.graveyard.core.designsystem.webview.article.ArticleScanningCardOpen
import com.graveyard.feature.news.ui.articleDetail.component.HearthstoneCardDialog
import com.graveyard.feature.news.ui.articleDetail.component.toAuthAction
import com.graveyard.feature.news.viewmodel.CommentMutationState
import yingdilite.feature.news.generated.resources.article_auth_comment
import com.graveyard.feature.news.viewmodel.ArticleViewModel
import com.graveyard.feature.news.viewmodel.ArticleInteractionMessage
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.getString
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_auth_like
import yingdilite.feature.news.generated.resources.article_auth_hate
import yingdilite.feature.news.generated.resources.article_auth_collect
import yingdilite.feature.news.generated.resources.article_interaction_sync_failed
import yingdilite.feature.news.generated.resources.article_interaction_failed
import yingdilite.feature.news.generated.resources.article_interaction_saved_sync_failed
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import yingdilite.feature.news.generated.resources.article_already_hated
import yingdilite.feature.news.generated.resources.article_already_liked
import yingdilite.feature.news.generated.resources.article_card_unsupported_game
import yingdilite.feature.news.generated.resources.news_error_parsing

@Composable
fun ArticleRouteScreen(
    articleId: String,
    articleTitle: String,
    onBack: () -> Unit,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onViewReplies: (commentId: Long) -> Unit,
    authState: AuthState,
    authResult: AuthResult?,
    onTakeAuthResult: (AuthResult) -> AuthResult?,
    onRequireLogin: (AuthContinuation, String) -> Unit,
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
    val commentActionsState by viewModel.commentActionsState.collectAsStateWithLifecycle()
    val commentActionMessage by viewModel.commentActionMessage.collectAsStateWithLifecycle()
    val commentActionsVisible = commentActionsState != null && !presentation.repliesVisible
    val voteCooldownProgress = remember { Animatable(1f) }
    LaunchedEffect(uiState.isVoteCoolingDown) {
        if (uiState.isVoteCoolingDown) {
            voteCooldownProgress.snapTo(0f)
            voteCooldownProgress.animateTo(1f, tween(durationMillis = 5_000))
        } else {
            voteCooldownProgress.snapTo(1f)
        }
    }
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val localBlocklist by viewModel.localBlocklistState.collectAsStateWithLifecycle()
    val localBlocklistActions by viewModel.localBlocklistActions.collectAsStateWithLifecycle()
    val userId = (authState as? AuthState.Authenticated)?.userId
    val commentVoteStatesFlow = remember(viewModel, userId) { viewModel.commentVoteStates(userId) }
    val commentVoteStates by commentVoteStatesFlow
        .collectAsStateWithLifecycle(initialValue = emptyMap())
    val parsedContent = uiState.content
    val interaction = uiState.interaction
    val viewer = interaction.viewer.takeIf { userId != null && interaction.userId == userId }
    val coroutineScope = rememberCoroutineScope()
    val remoteReplyNum = parsedContent?.replyNum.orEmpty().ifEmpty { replyNum }
    val resolvedReplyNum = mutations.articleCount?.let { count ->
        maxOf(count, remoteReplyNum.toLongOrNull() ?: 0L).toString()
    } ?: remoteReplyNum
    val resolvedLikeNum = interaction.likeNum.takeIf { userId != null && interaction.userId == userId }
        .orEmpty().ifEmpty { parsedContent?.likeNum.orEmpty().ifEmpty { likeNum } }
    val actionsEnabled = presentation.interactive && authState != AuthState.Restoring &&
        !uiState.isLoading && parsedContent != null && !interaction.isBusy && authResult == null
    val voteEnabled = actionsEnabled && !uiState.isVoteCoolingDown
    val likeMessage = stringResource(Res.string.article_auth_like)
    val hateMessage = stringResource(Res.string.article_auth_hate)
    val collectMessage = stringResource(Res.string.article_auth_collect)
    val commentMessage = stringResource(Res.string.article_auth_comment)
    fun openEditor(target: ReplyTarget) {
        if (!presentation.interactive || authState == AuthState.Restoring || authResult != null) return
        viewModel.dismissCommentActions()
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
        viewModel.dismissCommentActions()
        viewModel.openHearthstoneCard(id, message.cardName, message.imageUrl)
    }
    val alreadyLikedMessage = stringResource(Res.string.article_already_liked)
    val alreadyHatedMessage = stringResource(Res.string.article_already_hated)
    fun loginMessage(action: ArticleAuthAction) = when (action) {
        is ArticleAuthAction.OpenCommentEditor -> commentMessage
        is ArticleAuthAction.SetVote -> if (action.vote == ArticleVote.Hate) hateMessage else likeMessage
        is ArticleAuthAction.SetCollected -> collectMessage
        is ArticleAuthAction.SetCommentVote -> if (action.vote == ArticleCommentVote.Dislike) hateMessage else likeMessage
    }
    fun submit(action: ArticleAuthAction) {
        if (!actionsEnabled) return
        when (authState) {
            AuthState.Guest -> onRequireLogin(action, loginMessage(action))
            is AuthState.Authenticated -> viewModel.performInteraction(action, authState.userId)
            AuthState.Restoring -> Unit
        }
    }
    fun submitVote(vote: ArticleVote, snackbarHostState: SnackbarHostState) {
        if (!voteEnabled) return
        if (viewer?.vote == vote) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    if (vote == ArticleVote.Like) alreadyLikedMessage else alreadyHatedMessage,
                )
            }
            return
        }
        articleId.toLongOrNull()?.let { submit(ArticleAuthAction.SetVote(it, vote)) }
    }
    fun submitCommentVote(comment: ArticleComment, target: ArticleCommentVote) {
        if (!presentation.interactive || authState == AuthState.Restoring || authResult != null) return
        viewModel.cacheCommentSnapshot(comment)
        val postId = articleId.toLongOrNull() ?: return
        when (authState) {
            AuthState.Guest -> onRequireLogin(
                ArticleAuthAction.SetCommentVote(postId, comment.id, target),
                if (target == ArticleCommentVote.Dislike) hateMessage else likeMessage,
            )
            is AuthState.Authenticated -> viewModel.voteComment(comment.id, target, authState.userId)
            AuthState.Restoring -> Unit
        }
    }

    LaunchedEffect(userId, presentation.interactive, uiState.isLoading) {
        if (userId != null && presentation.interactive && !uiState.isLoading && authResult == null) {
            viewModel.syncInteraction()
        }
    }
    LaunchedEffect(authResult?.request?.requestId, userId, presentation.interactive, uiState.isLoading, interaction.isBusy) {
        if (presentation.interactive && authResult != null && userId == authResult.userId &&
            (authResult.request.continuation == UserRelationshipAuthAction ||
                authResult.request.continuation is ArticleAuthAction.OpenCommentEditor ||
                viewModel.canAcceptInteraction(authResult.userId))) {
            val claimed = onTakeAuthResult(authResult) ?: return@LaunchedEffect
            val action = claimed.request.continuation as? ArticleAuthAction
            if (action != null) viewModel.performInteraction(action, claimed.userId)
        }
    }
    CommentVoteFeedback(
        viewModel.readingSession, userId, presentation.interactive && !presentation.repliesVisible && !commentActionsVisible,
        commentsSnackbarHostState,
    )
    val requestLogin by rememberUpdatedState({ action: ArticleAuthAction -> onRequireLogin(action, loginMessage(action)) })
    LaunchedEffect(viewModel, presentation.interactive) {
        if (!presentation.interactive) return@LaunchedEffect
        // Consuming feedback must not cancel the coroutine showing its snackbar.
        viewModel.uiState.map { it.interactionFeedback }.distinctUntilChanged().collect { pending ->
            val consumed = pending?.let { viewModel.consumeInteractionFeedback(it.id) } ?: return@collect
            consumed.requiresLogin?.let(requestLogin)
            val message = when (consumed.message) {
                ArticleInteractionMessage.SyncFailed -> getString(Res.string.article_interaction_sync_failed)
                ArticleInteractionMessage.SavedSyncFailed -> getString(Res.string.article_interaction_saved_sync_failed)
                ArticleInteractionMessage.OperationFailed -> (consumed.error as? DataError.Business)?.retMsg
                    ?.takeIf { it.isNotBlank() } ?: getString(Res.string.article_interaction_failed)
                null -> null
            }
            if (message != null) articleSnackbarHostState.showSnackbar(message)
        }
    }
    CommentActionFeedback(
        commentActionMessage,
        presentation.interactive && !presentation.repliesVisible && !commentActionsVisible,
        commentsSnackbarHostState, viewModel::consumeCommentActionMessage,
    )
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
        vote = viewer?.vote ?: ArticleVote.None,
        collected = viewer?.collected == true,
        interactionEnabled = actionsEnabled,
        voteEnabled = voteEnabled,
        isVoteCoolingDown = uiState.isVoteCoolingDown,
        voteCooldownProgress = { voteCooldownProgress.value },
        presentation = presentation,
        commentActionsVisible = commentActionsVisible,
        commentActionsContent = {
            commentActionsState?.let { state ->
                CommentActionsSheet(
                    state = state, editor = editor,
                    interactive = presentation.interactive && !cardDialogVisible,
                    onDismiss = viewModel::dismissCommentActions,
                    onLogin = { onRequireLogin(UserRelationshipAuthAction, it) },
                    onCompleted = viewModel::completeCommentActions,
                )
            }
        },
        onBack = onBack,
        onMoreClicked = viewModel::onMoreClicked,
        readingState = viewModel.readingState,
        onRetry = viewModel::loadArticle,
        onContentRendered = viewModel::markArticleRead,
        onImageClick = onImageClick,
        onDeckLinkClick = onDeckLinkClick,
        onViewReplies = { commentId ->
            viewModel.dismissCommentActions()
            onViewReplies(commentId)
        },
        onCardOpen = onCardOpen,
        onCommunityPostOpen = onCommunityPostOpen,
        onScanningCardOpen = ::openScanningCard,
        onLoadComments = viewModel::loadComments,
        onCommentOrderSelected = viewModel::selectCommentOrder,
        onCommentLikeClicked = { comment, _ -> submitCommentVote(comment, ArticleCommentVote.Like) },
        onCommentDislikeClicked = { comment, _ -> submitCommentVote(comment, ArticleCommentVote.Dislike) },
        commentVoteStates = commentVoteStates,
        articleSnackbarHostState = articleSnackbarHostState,
        commentsSnackbarHostState = commentsSnackbarHostState,
        onCommentMoreClicked = { comment, _ ->
            if (presentation.interactive && !cardDialogVisible) {
                viewModel.openCommentActions(comment)
            }
        },
        editor = editor, editorState = editorState, mutations = mutations,
        onOpenEditor = ::openEditor, editorSnackbarHostState = editorSnackbarHostState,
        onFireClick = { snackbarHostState -> submitVote(ArticleVote.Like, snackbarHostState) },
        onHateClick = { snackbarHostState -> submitVote(ArticleVote.Hate, snackbarHostState) },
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
