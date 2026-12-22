package com.graveyard.yingdilite.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.comment.PostCommentVotes
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.repository.CommunityRepository
import com.graveyard.core.data.repository.CommunityPostResult
import com.graveyard.core.designsystem.component.ReplyEditorHost
import com.graveyard.core.designsystem.component.ReplyTarget
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthResult
import com.graveyard.core.designsystem.navigation.auth.OpenCommentEditorAuthAction
import com.graveyard.core.data.result.DataError
import com.graveyard.feature.news.viewmodel.CommentEditorController
import com.graveyard.feature.news.viewmodel.CommentDraftStore
import com.graveyard.feature.news.viewmodel.CommentMessage
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

internal class CommunityCommentEditorBinding(
    val open: (ReplyTarget) -> Unit,
    val content: @Composable (Modifier) -> Unit,
    val feedbackHost: @Composable () -> Unit,
    val isVisible: Boolean,
    val clearDrafts: () -> Unit,
)

@Composable
internal fun rememberCommunityCommentEditorBinding(
    postId: Long,
    interactive: Boolean,
    authState: AuthState,
    authResult: AuthResult?,
    onTakeAuthResult: (AuthResult) -> AuthResult?,
    onRequireLogin: (AuthContinuation, String) -> Unit,
    canInteractNow: () -> Boolean,
): CommunityCommentEditorBinding {
    val votes = koinInject<PostCommentVotes>()
    val repository = koinInject<CommentRepository>()
    val community = koinInject<CommunityRepository>()
    val draftStore = koinInject<CommentDraftStore>()
    val auth = koinInject<AuthRepository>()
    val scope = rememberCoroutineScope()
    val postVotes = remember(postId, votes) { votes.acquire(postId) }
    androidx.compose.runtime.DisposableEffect(postId, votes) {
        onDispose { votes.release(postId) }
    }
    val controller = remember(postId, postVotes, scope, repository, auth) {
        CommentEditorController(postId, scope, repository, auth, postVotes.mutations,
            countPostReplies = false, draftStore = draftStore, draftScope = "community")
    }
    val state by controller.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val active by rememberUpdatedState(interactive && canInteractNow())
    val currentAuth by rememberUpdatedState(authState)
    val login by rememberUpdatedState(onRequireLogin)
    val take by rememberUpdatedState(onTakeAuthResult)
    val action = authResult?.request?.continuation as? OpenCommentEditorAuthAction
    LaunchedEffect(authResult, action, active, currentAuth) {
        val result = authResult ?: return@LaunchedEffect
        val target = action ?: return@LaunchedEffect
        if (target.postId != postId || !active || result.userId != (currentAuth as? AuthState.Authenticated)?.userId) return@LaunchedEffect
        take(result) ?: return@LaunchedEffect
        controller.open(ReplyTarget(target.postId.toString(), target.parentId, target.authorName,
            target.excerpt, target.imageCount, target.rootCommentId))
    }
    LaunchedEffect(active) {
        if (active) controller.resume()
    }
    LaunchedEffect(controller, active) {
        if (!active) return@LaunchedEffect
        controller.state.map { it.feedback }.distinctUntilChanged().collect { feedback ->
            val result = feedback?.let { controller.consumeFeedback(it.id) } ?: return@collect
            val target = result.loginTarget
            if (target != null) {
                login(OpenCommentEditorAuthAction(
                    target.postId.toLong(), target.parentId, target.rootCommentId,
                    target.authorName, target.excerpt, target.imageCount,
                ), "登录后继续评论")
            } else if (result.message == CommentMessage.Published) {
                snackbar.showSnackbar("评论已发表")
            } else if (result.message == CommentMessage.Submitted) {
                snackbar.showSnackbar("评论已提交")
            } else {
                val message = (result.error as? DataError.Business)?.retMsg?.takeIf { it.isNotBlank() }
                    ?: "评论操作失败"
                snackbar.showSnackbar(message)
            }
            if (result.parentId != null) {
                scope.launch {
                    val userId = (auth.state.value as? AuthState.Authenticated)?.userId
                    val post = community.getPostDetail(postId)
                    if (userId != null && (auth.state.value as? AuthState.Authenticated)?.userId == userId &&
                        post is CommunityPostResult.Content && post.post.id == postId
                    ) postVotes.mutations.recordPostReplyCount(post.post.replyNum.toLong())
                }
            }
        }
    }
    val open: (ReplyTarget) -> Unit = { target ->
        if (active && target.postId.toLongOrNull() == postId) {
            when (currentAuth) {
                AuthState.Guest -> login(
                    OpenCommentEditorAuthAction(postId, target.parentId, target.rootCommentId,
                        target.authorName, target.excerpt, target.imageCount),
                    "登录后继续评论",
                )
                is AuthState.Authenticated -> controller.open(target)
                AuthState.Restoring -> Unit
            }
        }
    }
    return CommunityCommentEditorBinding(open, { modifier ->
        Box(modifier.fillMaxSize()) {
            state.target?.let { target ->
                ReplyEditorHost(
                    visible = state.visible && active,
                    target = target,
                    text = state.text,
                    attachments = state.attachments,
                    onTextChange = controller::edit,
                    onAddAttachments = controller::add,
                    onRemoveAttachment = controller::remove,
                    onDismiss = controller::dismiss,
                    onSend = controller::send,
                    modifier = Modifier.fillMaxSize(),
                    isSending = state.isSending,
                    errorMessage = (state.error as? DataError.Business)?.retMsg,
                )
            }
        }
    }, {
        Box(Modifier.fillMaxSize()) {
            if (active) {
                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                )
            }
        }
    }, state.visible && active) { draftStore.clearPost("community", postId) }
}
