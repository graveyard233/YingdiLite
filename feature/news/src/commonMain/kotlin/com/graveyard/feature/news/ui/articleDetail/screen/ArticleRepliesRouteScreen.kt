package com.graveyard.feature.news.ui.articleDetail.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.comment.CommentActionsController
import com.graveyard.core.designsystem.component.ReplyTarget
import com.graveyard.core.designsystem.component.comment.CommentActionsHost
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthResult
import com.graveyard.core.designsystem.navigation.auth.UserRelationshipAuthAction
import com.graveyard.core.designsystem.navigation.auth.OpenCommentEditorAuthAction
import com.graveyard.core.model.comment.Comment
import com.graveyard.feature.news.navigation.ArticleAuthAction
import com.graveyard.feature.news.navigation.LocalNewsPresentation
import com.graveyard.feature.news.ui.articleDetail.component.ArticleCommentEditor
import com.graveyard.feature.news.ui.articleDetail.component.CommentEditorFeedback
import com.graveyard.feature.news.ui.articleDetail.component.LocalBlocklistFeedback
import com.graveyard.feature.news.ui.articleDetail.component.rememberArticleCommentVoteBinding
import com.graveyard.feature.news.ui.articleDetail.component.toAuthAction
import com.graveyard.feature.news.viewmodel.ArticleReadingSession
import com.graveyard.feature.news.viewmodel.ArticleRepliesViewModel
import com.graveyard.core.data.comment.CommentMutationState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_auth_comment

@Composable
fun ArticleRepliesRouteScreen(
    actionsHost: CommentActionsHost<CommentActionsController>,
    articleId: String,
    commentId: Long,
    readingSession: ArticleReadingSession,
    onBack: () -> Unit,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    authState: AuthState,
    authResult: AuthResult?,
    onTakeAuthResult: (AuthResult) -> AuthResult?,
    onRequireLogin: (AuthContinuation, String) -> Unit,
    canInteractNow: () -> Boolean = { true },
    viewModel: ArticleRepliesViewModel = koinViewModel { parametersOf(articleId, commentId, readingSession) },
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val editorSnackbarHostState = remember { SnackbarHostState() }
    val editor = viewModel.commentEditor
    val editorState by editor.state.collectAsStateWithLifecycle()
    val mutations by viewModel.commentMutationState.collectAsStateWithLifecycle(initialValue = CommentMutationState())
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val localBlocklist by viewModel.localBlocklistState.collectAsStateWithLifecycle()
    val localBlocklistActions by viewModel.localBlocklistActions.collectAsStateWithLifecycle()
    val interactive = LocalNewsPresentation.current.interactive
    val menu = actionsHost(viewModel.commentActions, interactive, snackbarHostState, authResult, onTakeAuthResult, canInteractNow) {
        onRequireLogin(UserRelationshipAuthAction, it)
    }
    val commentActionsVisible = menu != null
    val commentsInteractive = interactive && !commentActionsVisible
    val userId = (authState as? AuthState.Authenticated)?.userId
    val votes = rememberArticleCommentVoteBinding(
        viewModel.commentVotes, articleId.toLongOrNull() ?: 0L, interactive, authState, authResult,
        onTakeAuthResult, onRequireLogin, canInteractNow, snackbarHostState,
    )
    val commentMessage = stringResource(Res.string.article_auth_comment)
    val openEditor: (Comment, Long) -> Unit = open@{ comment, rootId ->
        if (!commentsInteractive || authState == AuthState.Restoring || authResult != null) return@open
        val target = ReplyTarget(articleId, comment.id, comment.author.username, comment.content, comment.imageUrls.size, rootId)
        when (authState) {
            AuthState.Guest -> onRequireLogin(target.toAuthAction(), commentMessage)
            is AuthState.Authenticated -> editor.open(target)
            AuthState.Restoring -> Unit
        }
    }
    val listState = rememberLazyListState()
    var lastOrder by rememberSaveable { mutableStateOf(state.order.name) }
    LaunchedEffect(state.order) {
        if (lastOrder != state.order.name) {
            listState.scrollToItem(0)
            lastOrder = state.order.name
        }
    }
    val replies = viewModel.replies.collectAsLazyPagingItems()
    val editorVisible = editorState.visible
    val backHandlerState = rememberNavigationEventState(
        currentInfo = RepliesNavigationEventInfo,
        backInfo = listOf(RepliesNavigationEventInfo),
        forwardInfo = emptyList(),
    )
    NavigationBackHandler(
        state = backHandlerState,
        isBackEnabled = commentsInteractive && editorVisible,
        onBackCompleted = editor::dismiss,
    )
    LaunchedEffect(authResult?.request?.requestId, userId, interactive) {
        // 评论赞踩的续接由 rememberArticleCommentVoteBinding 认领。
        if (authResult?.request?.continuation is OpenCommentEditorAuthAction ||
            authResult?.request?.continuation is ArticleAuthAction.OpenCommentEditor ||
            authResult?.request?.continuation is ArticleAuthAction.SetCommentVote ||
            authResult?.request?.continuation == UserRelationshipAuthAction) return@LaunchedEffect
        if (interactive && authResult != null && userId == authResult.userId &&
            viewModel.canAcceptInteraction(authResult.userId)) {
            val claimed = onTakeAuthResult(authResult) ?: return@LaunchedEffect
            val continuation = claimed.request.continuation
            val action = when (continuation) {
                is OpenCommentEditorAuthAction -> ArticleAuthAction.OpenCommentEditor(
                    continuation.postId, continuation.parentId, continuation.rootCommentId,
                    continuation.authorName, continuation.excerpt, continuation.imageCount,
                )
                is ArticleAuthAction -> continuation
                else -> null
            }
            action?.let { viewModel.performInteraction(it, claimed.userId) }
        }
    }
    LocalBlocklistFeedback(
        localBlocklistActions.feedback, commentsInteractive, snackbarHostState, viewModel::consumeLocalBlocklistFeedback,
    )
    CommentEditorFeedback(editor, commentsInteractive, editorSnackbarHostState) { target ->
        onRequireLogin(target.toAuthAction(), commentMessage)
    }
    Box(Modifier.fillMaxSize()) {
        ArticleRepliesPage(
            commentId = commentId, state = state, replies = replies, listState = listState, mutations = mutations,
            localBlocklist = localBlocklist,
            pendingUnblockUserIds = localBlocklistActions.pendingUserIds,
            onRetryLocalBlocklist = viewModel::retryLocalBlocklist,
            onUnblockUser = { if (commentsInteractive) viewModel.unblockUser(it) },
            onBack = {
                if (commentsInteractive) {
                    if (editorVisible) editor.dismiss() else onBack()
                }
            }, onLoad = viewModel::loadReplies,
            onOrderSelected = { if (commentsInteractive) viewModel.selectOrder(it) },
            onImageClick = { urls, index -> if (commentsInteractive) onImageClick(urls, index) },
            votes = votes.forPane(commentsInteractive),
            onMoreClicked = { comment, parentId ->
                if (commentsInteractive && !editorVisible && authResult == null && canInteractNow()) {
                    viewModel.commentActions.open(comment, parentId)
                }
            },
            onReplyClick = openEditor,
            composerVisible = editorVisible,
            commentActionsVisible = commentActionsVisible,
            snackbarHostState = snackbarHostState,
        )
        ArticleCommentEditor(editor, editorState, commentsInteractive, editorSnackbarHostState)
        menu?.invoke()
    }
}

private object RepliesNavigationEventInfo : NavigationEventInfo()
