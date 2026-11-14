package com.graveyard.feature.news.ui.articleDetail.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.graveyard.core.data.result.DataError
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.feature.news.ui.newsList.component.newsErrorMessage
import com.graveyard.feature.news.viewmodel.ArticleRepliesViewModel
import com.graveyard.feature.news.viewmodel.ArticleViewModel
import com.graveyard.feature.news.viewmodel.CommentEditorController
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_comment_delete
import yingdilite.feature.news.generated.resources.article_comment_delete_cancel
import yingdilite.feature.news.generated.resources.article_comment_delete_confirm

/** 使用来源条目的控制器，删除结果继续进入原有评论反馈和共享列表状态。 */
@Composable
fun OwnCommentActionsSheetContent(
    viewModel: ArticleViewModel,
    commentId: Long,
    interactive: Boolean,
    onClosed: () -> Unit,
) = OwnCommentActionsSheetContent(viewModel.commentEditor, commentId, interactive, onClosed)

@Composable
fun OwnCommentActionsSheetContent(
    viewModel: ArticleRepliesViewModel,
    commentId: Long,
    interactive: Boolean,
    onClosed: () -> Unit,
) = OwnCommentActionsSheetContent(viewModel.commentEditor, commentId, interactive, onClosed)

@Composable
private fun OwnCommentActionsSheetContent(
    controller: CommentEditorController,
    commentId: Long,
    interactive: Boolean,
    onClosed: () -> Unit,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    var confirming by rememberSaveable(commentId) { mutableStateOf(false) }
    val busy = state.deletingId != null
    val enabled = interactive && !busy
    LaunchedEffect(state.actionComment?.id, busy, interactive) {
        if (interactive && !busy && state.actionComment?.id != commentId) onClosed()
    }
    DisposableEffect(controller, commentId) {
        onDispose { controller.dismissActions() }
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        if (confirming) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Text(stringResource(Res.string.article_comment_delete_confirm), style = MaterialTheme.typography.titleLarge)
                state.actionError?.let { error ->
                    Text(
                        (error as? DataError.Business)?.retMsg?.takeIf { it.isNotBlank() } ?: error.newsErrorMessage(),
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { confirming = false }, enabled = enabled) {
                        Text(stringResource(Res.string.article_comment_delete_cancel))
                    }
                    Button(
                        onClick = controller::delete, enabled = enabled,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) {
                        if (busy) CircularProgressIndicator(
                            Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onError,
                        ) else Text(stringResource(Res.string.article_comment_delete))
                    }
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button) { confirming = true }
                    .heightIn(min = 56.dp).padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Icon(
                    AppIcon.Delete.imageVector, contentDescription = null, modifier = Modifier.size(24.dp),
                    tint = MaterialTheme.colorScheme.error,
                )
                Text(
                    stringResource(Res.string.article_comment_delete),
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
