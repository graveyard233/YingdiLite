package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStoreOwner
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.comment.CommentActionsController
import com.graveyard.core.designsystem.component.comment.CommentActionsHost
import com.graveyard.core.designsystem.component.comment.RepliesScaffold
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthResult
import com.graveyard.core.designsystem.navigation.auth.UserRelationshipAuthAction
import com.graveyard.feature.community.ui.postDetail.component.rememberCommunityCommentActionsBinding
import com.graveyard.feature.community.ui.postDetail.component.rememberCommunityCommentBlocklist
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostContentViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostRepliesViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun CommunityPostRepliesRouteScreen(
    actionsHost: CommentActionsHost<CommentActionsController>,
    postId: Long,
    parentOwner: ViewModelStoreOwner,
    commentId: Long,
    interactive: Boolean,
    authState: AuthState,
    authResult: AuthResult?,
    onTakeAuthResult: (AuthResult) -> AuthResult?,
    onRequireLogin: (AuthContinuation, String) -> Unit,
    canInteractNow: () -> Boolean,
    onBack: () -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
) {
    val content = koinViewModel<CommunityPostContentViewModel>(viewModelStoreOwner = parentOwner) {
        parametersOf(postId)
    }
    val state by content.state.collectAsState()
    val list = rememberLazyListState()
    val viewModel = koinViewModel<CommunityPostRepliesViewModel> {
        parametersOf(commentId, content.state, content.votes)
    }
    val snackbar = remember { SnackbarHostState() }
    val menu = actionsHost(viewModel.actions, interactive, snackbar, authResult, onTakeAuthResult, canInteractNow) {
        onRequireLogin(UserRelationshipAuthAction, it)
    }
    val commentsInteractive = interactive && menu == null
    val commentActions = rememberCommunityCommentActionsBinding(
        viewModel.votes, viewModel.actions, postId, interactive, state.commentsAvailable, authState, authResult,
        onTakeAuthResult, onRequireLogin, canInteractNow, snackbar,
    )
    if (!state.commentsAvailable) {
        RepliesScaffold(listState = list, replyCount = null, onBack = onBack, showReplyBar = false) {
            CommentsUnavailable(it)
        }
        return
    }
    val session by viewModel.uiState.collectAsState()
    val blocklist = rememberCommunityCommentBlocklist(viewModel.blocklist, commentsInteractive, snackbar)
    val metadata by viewModel.metadata.collectAsState()
    val replies = viewModel.replies.collectAsLazyPagingItems()
    var lastOrder by rememberSaveable { mutableStateOf(session.order.name) }
    LaunchedEffect(session.order) {
        // 只在用户切换排序后回顶，图库返回和窗口变化沿用原位置。
        if (lastOrder != session.order.name) {
            list.scrollToItem(0)
            lastOrder = session.order.name
        }
    }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().blur(if (menu == null) 0.dp else 24.dp)) {
            CommunityPostRepliesPage(
                metadata = metadata,
                replies = replies,
                order = session.order,
                list = list,
                blocklist = blocklist,
                commentActions = commentActions.forPane(commentsInteractive),
                interactive = commentsInteractive,
                onBack = { if (commentsInteractive) onBack() },
                snackbarHost = { SnackbarHost(snackbar) },
                onToggleOrder = { if (commentsInteractive) viewModel.toggleOrder() },
                onImageClick = { urls, index -> if (commentsInteractive) onImageClick(urls, index) },
            )
        }
        menu?.invoke()
    }
}
