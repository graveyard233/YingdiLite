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
import com.graveyard.core.data.comment.CommentEditorController
import com.graveyard.core.designsystem.component.comment.CommentActionsHost
import com.graveyard.core.designsystem.component.comment.CommentEditorHost
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthResult
import com.graveyard.core.designsystem.navigation.auth.UserRelationshipAuthAction
import com.graveyard.core.model.comment.Comment
import com.graveyard.feature.news.navigation.LocalNewsPresentation
import com.graveyard.feature.news.ui.articleDetail.component.LocalBlocklistFeedback
import com.graveyard.feature.news.ui.articleDetail.component.rememberArticleCommentVoteBinding
import com.graveyard.feature.news.viewmodel.ArticleReadingSession
import com.graveyard.feature.news.viewmodel.ArticleRepliesViewModel
import com.graveyard.core.data.comment.CommentMutationState
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ArticleRepliesRouteScreen(
    actionsHost: CommentActionsHost<CommentActionsController>,
    editorHost: CommentEditorHost<CommentEditorController, Comment>,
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
    viewModel: ArticleRepliesViewModel = koinViewModel { parametersOf(commentId, readingSession) },
) {
    val snackbarHostState = remember { SnackbarHostState() }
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
    val votes = rememberArticleCommentVoteBinding(
        viewModel.commentVotes, articleId.toLongOrNull() ?: 0L, interactive, authState, authResult,
        onTakeAuthResult, onRequireLogin, canInteractNow, snackbarHostState,
    )
    val editor = editorHost(
        viewModel.commentEditor, commentsInteractive, authResult, onTakeAuthResult, canInteractNow, onRequireLogin,
    )
    val listState = rememberLazyListState()
    var lastOrder by rememberSaveable { mutableStateOf(state.order.name) }
    LaunchedEffect(state.order) {
        if (lastOrder != state.order.name) {
            listState.scrollToItem(0)
            lastOrder = state.order.name
        }
    }
    val replies = viewModel.replies.collectAsLazyPagingItems()
    val editorVisible = editor.isVisible
    val backHandlerState = rememberNavigationEventState(
        currentInfo = RepliesNavigationEventInfo,
        backInfo = listOf(RepliesNavigationEventInfo),
        forwardInfo = emptyList(),
    )
    NavigationBackHandler(
        state = backHandlerState,
        isBackEnabled = commentsInteractive && editorVisible,
        onBackCompleted = editor.dismiss,
    )
    LocalBlocklistFeedback(
        localBlocklistActions.feedback, commentsInteractive, snackbarHostState, viewModel::consumeLocalBlocklistFeedback,
    )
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
            onReplyClick = editor.reply,
            composerVisible = editorVisible,
            commentActionsVisible = commentActionsVisible,
            snackbarHostState = snackbarHostState,
        )
        editor.content(Modifier.fillMaxSize())
        editor.feedbackHost()
        menu?.invoke()
    }
}

private object RepliesNavigationEventInfo : NavigationEventInfo()
