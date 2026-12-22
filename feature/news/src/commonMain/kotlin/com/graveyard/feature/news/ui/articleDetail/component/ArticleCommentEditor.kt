package com.graveyard.feature.news.ui.articleDetail.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.graveyard.core.data.result.DataError
import com.graveyard.core.designsystem.component.ReplyEditorHost
import com.graveyard.core.designsystem.component.ReplyTarget
import com.graveyard.feature.news.navigation.ArticleAuthAction
import com.graveyard.core.designsystem.navigation.auth.OpenCommentEditorAuthAction
import com.graveyard.feature.news.ui.newsList.component.newsErrorMessage
import com.graveyard.feature.news.viewmodel.CommentEditorController
import com.graveyard.feature.news.viewmodel.CommentEditorState
import com.graveyard.feature.news.viewmodel.CommentMessage
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.getString
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_comment_operation_failed
import yingdilite.feature.news.generated.resources.article_comment_published

internal fun ReplyTarget.toAuthAction() = OpenCommentEditorAuthAction(
    postId.toLong(), parentId, rootCommentId, authorName, excerpt, imageCount,
)

@Composable
internal fun ArticleCommentEditor(
    controller: CommentEditorController,
    state: CommentEditorState,
    interactive: Boolean,
    snackbar: SnackbarHostState,
) {
    Box(Modifier.fillMaxSize()) {
        state.target?.let { target ->
            ReplyEditorHost(
                visible = state.visible && interactive, target = target, text = state.text, attachments = state.attachments,
                onTextChange = controller::edit, onAddAttachments = controller::add, onRemoveAttachment = controller::remove,
                onDismiss = controller::dismiss, onSend = controller::send, modifier = Modifier.fillMaxSize(),
                isSending = state.isSending, errorMessage = state.error?.newsErrorMessage(),
            )
        }
        if (interactive) SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

@Composable
internal fun CommentEditorFeedback(
    controller: CommentEditorController,
    interactive: Boolean,
    snackbar: SnackbarHostState,
    onLogin: (ReplyTarget) -> Unit,
) {
    val requestLogin by rememberUpdatedState(onLogin)
    LaunchedEffect(controller, interactive) {
        if (!interactive) return@LaunchedEffect
        controller.state.map { it.feedback }.distinctUntilChanged().collect { pending ->
            val feedback = pending?.let { controller.consumeFeedback(it.id) } ?: return@collect
            val target = feedback.loginTarget
            if (target != null) { requestLogin(target); return@collect }
            val message = when (feedback.message) {
                CommentMessage.Published -> getString(Res.string.article_comment_published)
                CommentMessage.Submitted -> "评论已提交"
                CommentMessage.Failed -> (feedback.error as? DataError.Business)?.retMsg?.takeIf { it.isNotBlank() }
                    ?: getString(Res.string.article_comment_operation_failed)
                null -> null
            }
            if (message != null) snackbar.showSnackbar(message)
        }
    }
}
