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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.comment.CommentAttachment
import com.graveyard.core.data.comment.CommentEditorController
import com.graveyard.core.data.comment.CommentEditorError
import com.graveyard.core.data.comment.CommentEditorTarget
import com.graveyard.core.data.comment.CommentMessage
import com.graveyard.core.designsystem.component.ReplyAttachment
import com.graveyard.core.designsystem.component.ReplyEditorHost
import com.graveyard.core.designsystem.component.ReplyEditorStrings
import com.graveyard.core.designsystem.component.ReplyLocalImage
import com.graveyard.core.designsystem.component.ReplyTarget
import com.graveyard.core.designsystem.component.comment.CommentEditorBinding
import com.graveyard.core.designsystem.component.comment.CommentEditorHost
import com.graveyard.core.designsystem.component.defaultReplyStickerPacks
import com.graveyard.core.designsystem.navigation.auth.OpenCommentEditorAuthAction
import com.graveyard.core.model.comment.Comment
import com.graveyard.feature.news.navigation.ArticleAuthAction
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

internal val commentEditorHost: CommentEditorHost<CommentEditorController, Comment> = {
    controller, interactive, result, takeResult, canInteract, login ->
    val active = interactive && canInteract()
    val currentCanInteract by rememberUpdatedState(canInteract)
    val currentLogin by rememberUpdatedState(login)
    val loginMessage by rememberUpdatedState(stringResource(ReplyEditorStrings.login))
    val auth by controller.authState.collectAsState()
    val snackbar = remember(controller) { SnackbarHostState() }
    val canOpen = active && auth != AuthState.Restoring && result == null

    LaunchedEffect(controller, result, active, auth) {
        if (result == null || !active || !currentCanInteract() ||
            result.userId != (auth as? AuthState.Authenticated)?.userId
        ) return@LaunchedEffect
        val target = when (val action = result.request.continuation) {
            is OpenCommentEditorAuthAction -> CommentEditorTarget(
                action.postId, action.parentId, action.rootCommentId, action.authorName,
                action.excerpt, action.imageCount, action.authorId,
            )
            // 兼容旧新闻导航栈。
            is ArticleAuthAction.OpenCommentEditor -> CommentEditorTarget(
                action.postId, action.parentId, action.rootCommentId, action.authorName,
                action.excerpt, action.imageCount,
            )
            else -> return@LaunchedEffect
        }
        // 无效目标也要消费，避免残留结果阻塞后续交互。只打开，不自动发送。
        takeResult(result) ?: return@LaunchedEffect
        controller.resumeLogin(target, result.userId)
    }
    LaunchedEffect(controller, active) {
        if (!active) return@LaunchedEffect
        controller.state.map { it.feedback }.distinctUntilChanged().collect { pending ->
            if (!currentCanInteract()) return@collect
            val event = pending?.let { controller.consumeFeedback(it.id) } ?: return@collect
            val target = event.loginTarget
            if (target != null) {
                currentLogin(OpenCommentEditorAuthAction(
                    target.postId, target.parentId, target.rootCommentId, target.authorName,
                    target.excerpt, target.imageCount, target.authorId,
                ), loginMessage)
            } else {
                val message = when (event.message) {
                    CommentMessage.Published -> ReplyEditorStrings.published
                    CommentMessage.Submitted -> ReplyEditorStrings.submitted
                    null -> return@collect
                }
                launch { snackbar.showSnackbar(getString(message)) }
            }
        }
    }
    val state by controller.state.collectAsState()
    CommentEditorBinding<Comment>(
        write = { author, excerpt -> if (canOpen && currentCanInteract()) controller.write(author, excerpt) },
        reply = { comment, rootId -> if (canOpen && currentCanInteract()) controller.reply(comment, rootId) },
        dismiss = controller::dismiss,
        content = { modifier ->
            val target = state.target
            if (active && target != null) {
                val attachments = remember(state.attachments) { state.attachments.map { it.toUi() } }
                ReplyEditorHost(
                    visible = state.visible,
                    target = ReplyTarget(target.postId.toString(), target.parentId, target.authorName,
                        target.excerpt, target.imageCount, target.rootCommentId),
                    text = state.text,
                    attachments = attachments,
                    onTextChange = controller::edit,
                    onAddAttachments = { added -> controller.add(target, added.map { it.toDraft() }) },
                    onRemoveAttachment = { controller.remove(it.id) },
                    onDismiss = controller::dismiss,
                    onSend = { if (currentCanInteract()) controller.send() },
                    modifier = modifier,
                    isSending = state.isSending,
                    errorMessage = state.error?.message(),
                )
            }
        },
        feedbackHost = {
            if (active) Box(Modifier.fillMaxSize()) {
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
            }
        },
        isVisible = active && state.visible,
    )
}

private fun ReplyAttachment.toDraft(): CommentAttachment = when (this) {
    is ReplyAttachment.Local -> CommentAttachment.Local(id, image.bytes, image.mimeType, image.sourceKey)
    is ReplyAttachment.Sticker -> CommentAttachment.Sticker(id, item.packId, item.id, item.remoteUrl)
}

private fun CommentAttachment.toUi(): ReplyAttachment = when (this) {
    is CommentAttachment.Local -> ReplyAttachment.Local(ReplyLocalImage(bytes, mimeType, sourceKey), id)
    is CommentAttachment.Sticker -> {
        // 内存草稿只来自当前面板的内置表情包，附件 ID 与表情 ID 分别保留。
        val pack = defaultReplyStickerPacks.first { it.id == packId }
        ReplyAttachment.Sticker(pack.stickers.first { it.id == stickerId }, id)
    }
}

@Composable
private fun CommentEditorError.message(): String = when (this) {
    CommentEditorError.Empty -> stringResource(ReplyEditorStrings.empty)
    CommentEditorError.UploadFailed -> stringResource(ReplyEditorStrings.uploadFailed)
    CommentEditorError.SendFailed -> stringResource(ReplyEditorStrings.sendFailed)
    CommentEditorError.Unconfirmed -> stringResource(ReplyEditorStrings.unconfirmed)
    CommentEditorError.Unavailable -> stringResource(ReplyEditorStrings.unavailable)
    is CommentEditorError.Server -> message
}
