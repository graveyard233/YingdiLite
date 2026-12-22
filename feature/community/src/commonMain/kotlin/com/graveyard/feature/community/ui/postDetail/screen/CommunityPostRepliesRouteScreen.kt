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
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.comment.CommentActionsController
import com.graveyard.core.designsystem.component.comment.CommentActionsHost
import com.graveyard.core.designsystem.component.comment.RepliesScaffold
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthResult
import com.graveyard.core.designsystem.navigation.auth.UserRelationshipAuthAction
import com.graveyard.core.data.comment.CommentMutationState
import com.graveyard.core.designsystem.component.ReplyTarget
import com.graveyard.core.model.comment.Comment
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
    onOpenEditor: (ReplyTarget) -> Unit,
    editorContent: (@Composable (Modifier) -> Unit)? = null,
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
    val editorVisible = editorContent != null
    val activeMenu = menu.takeIf { !editorVisible }
    val commentsInteractive = interactive && menu == null && !editorVisible
    val blocklist = rememberCommunityCommentBlocklist(viewModel.blocklist, commentsInteractive, snackbar)
    val commentActions = rememberCommunityCommentActionsBinding(
        viewModel.votes, viewModel.actions, postId, interactive, state.commentsAvailable, authState, authResult,
        onTakeAuthResult, onRequireLogin, canInteractNow, snackbar,
        onReply = { comment, rootId ->
            if (rootId == commentId && comment.id > 0L && comment.isVisible && !comment.authorDelete &&
                comment.author.id !in blocklist.blockedUserIds
            ) {
                val excerpt = comment.content.replace(Regex("<[^>]*>"), "").trim().take(120)
                onOpenEditor(ReplyTarget(postId.toString(), comment.id, comment.author.username, excerpt,
                    comment.imageUrls.size, commentId))
            }
        },
        blockedUserIds = blocklist.blockedUserIds,
    )
    if (!state.commentsAvailable) {
        RepliesScaffold(listState = list, replyCount = null, onBack = onBack, showReplyBar = false) {
            CommentsUnavailable(it)
        }
        return
    }
    val session by viewModel.uiState.collectAsState()
    val metadata by viewModel.metadata.collectAsState()
    val commentMutations by viewModel.commentMutations.collectAsState(initial = CommentMutationState())
    val replies: LazyPagingItems<Comment> = viewModel.replies.collectAsLazyPagingItems()
    var lastOrder by rememberSaveable { mutableStateOf(session.order.name) }
    LaunchedEffect(session.order) {
        // 只在用户切换排序后回顶，图库返回和窗口变化沿用原位置。
        if (lastOrder != session.order.name) {
            list.scrollToItem(0)
            lastOrder = session.order.name
        }
    }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().blur(if (activeMenu == null) 0.dp else 24.dp)) {
            CommunityPostRepliesPage(
                metadata = metadata,
                mutations = commentMutations,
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
                onReplyRoot = metadata?.mainComment?.takeIf {
                    commentsInteractive && it.isVisible && !it.authorDelete &&
                        it.id !in commentActions.deletions.deletedIds && it.id !in commentActions.deletions.pendingIds
                }?.let { root ->
                    { onOpenEditor(ReplyTarget(postId.toString(), root.id, root.author.username,
                        root.content.replace(Regex("<[^>]*>"), "").trim().take(120), root.imageUrls.size, root.id)) }
                },
            )
        }
        activeMenu?.invoke()
        editorContent?.invoke(Modifier.fillMaxSize())
    }
}
