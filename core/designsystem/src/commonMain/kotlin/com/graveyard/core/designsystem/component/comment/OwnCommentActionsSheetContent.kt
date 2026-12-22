package com.graveyard.core.designsystem.component.comment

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.icons.AppIcon
import org.jetbrains.compose.resources.stringResource
import yingdilite.core.designsystem.generated.resources.Res
import yingdilite.core.designsystem.generated.resources.comment_delete
import yingdilite.core.designsystem.generated.resources.comment_delete_cancel
import yingdilite.core.designsystem.generated.resources.comment_delete_confirm

@Composable
fun OwnCommentActionsSheetContent(
    commentId: Long,
    interactive: Boolean,
    busy: Boolean,
    error: String?,
    onDelete: () -> Unit,
) {
    var confirming by rememberSaveable(commentId) { mutableStateOf(false) }
    val enabled = interactive && !busy
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        if (confirming) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Text(stringResource(Res.string.comment_delete_confirm), style = MaterialTheme.typography.titleLarge)
                error?.let { message ->
                    Text(
                        message,
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { confirming = false }, enabled = enabled) {
                        Text(stringResource(Res.string.comment_delete_cancel))
                    }
                    Button(
                        onClick = onDelete, enabled = enabled,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) {
                        if (busy) CircularProgressIndicator(
                            Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onError,
                        ) else Text(stringResource(Res.string.comment_delete))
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
                    stringResource(Res.string.comment_delete),
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
