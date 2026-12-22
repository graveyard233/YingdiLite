package com.graveyard.core.designsystem.component.comment

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.icons.AppIcon
import org.jetbrains.compose.resources.stringResource
import yingdilite.core.designsystem.generated.resources.Res
import yingdilite.core.designsystem.generated.resources.comments_retry
import yingdilite.core.designsystem.generated.resources.local_block_action_failed
import yingdilite.core.designsystem.generated.resources.local_block_explanation
import yingdilite.core.designsystem.generated.resources.local_block_load_failed
import yingdilite.core.designsystem.generated.resources.local_block_loading
import yingdilite.core.designsystem.generated.resources.local_block_user
import yingdilite.core.designsystem.generated.resources.local_unblock_user
import yingdilite.core.designsystem.generated.resources.relationship_back
import yingdilite.core.designsystem.generated.resources.relationship_block
import yingdilite.core.designsystem.generated.resources.relationship_block_confirm
import yingdilite.core.designsystem.generated.resources.relationship_block_explanation
import yingdilite.core.designsystem.generated.resources.relationship_follow
import yingdilite.core.designsystem.generated.resources.relationship_load_failed
import yingdilite.core.designsystem.generated.resources.relationship_login
import yingdilite.core.designsystem.generated.resources.relationship_login_hint
import yingdilite.core.designsystem.generated.resources.relationship_unblock
import yingdilite.core.designsystem.generated.resources.relationship_unfollow

/** 平台关系与独立的本地用户屏蔽；由来源评论窗格承载。 */
@Composable
fun UserRelationshipSheetContent(
    interactive: Boolean,
    guest: Boolean,
    loading: Boolean,
    followed: Boolean?,
    blocked: Boolean?,
    confirmingBlock: Boolean,
    changingFollow: Boolean,
    changingBlock: Boolean,
    error: String?,
    locallyBlocked: Boolean?,
    localBusy: Boolean,
    localLoadFailed: Boolean,
    localWriteFailed: Boolean,
    onLogin: (String) -> Unit,
    onRetry: () -> Unit,
    onFollow: () -> Unit,
    onBlock: () -> Unit,
    onConfirmBlock: () -> Unit,
    onCancelBlock: () -> Unit,
    onRetryLocal: () -> Unit,
    onLocalBlock: () -> Unit,
) {
    val busy = changingBlock || changingFollow
    val enabled = interactive && !busy && !localBusy
    val loginMessage = stringResource(Res.string.relationship_login_hint)
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        when {
            loading -> Box(
                Modifier.fillMaxWidth().heightIn(min = 112.dp), contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            guest -> Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(loginMessage)
                Button(onClick = { onLogin(loginMessage) }, enabled = enabled, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(Res.string.relationship_login))
                }
            }
            confirmingBlock -> Column(
                Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(Res.string.relationship_block_confirm), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(Res.string.relationship_block_explanation), style = MaterialTheme.typography.bodyMedium)
                error?.let { RelationshipError(it) }
                Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onCancelBlock, enabled = enabled) {
                        Text(stringResource(Res.string.relationship_back))
                    }
                    Button(
                        onClick = onConfirmBlock, enabled = enabled,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) {
                        if (busy) CircularProgressIndicator(
                            Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onError,
                        )
                        else Text(stringResource(Res.string.relationship_block_confirm))
                    }
                }
            }
            followed != null && blocked != null -> {
                RelationshipRow(
                    text = stringResource(if (followed) Res.string.relationship_unfollow else Res.string.relationship_follow),
                    icon = if (followed) AppIcon.PersonRemove else AppIcon.PersonAdd,
                    enabled = enabled, loading = changingFollow,
                    onClick = onFollow,
                )
                RelationshipRow(
                    text = stringResource(if (blocked) Res.string.relationship_unblock else Res.string.relationship_block),
                    icon = AppIcon.Block, enabled = enabled, loading = changingBlock,
                    onClick = onBlock,
                )
                error?.let { Box(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) { RelationshipError(it) } }
            }
            else -> Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.relationship_load_failed), style = MaterialTheme.typography.titleSmall)
                error?.let { RelationshipError(it) }
                TextButton(onClick = onRetry, enabled = enabled, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(Res.string.comments_retry))
                }
            }
        }
        // 不依赖登录、平台关系查询或平台屏蔽状态。
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        if (locallyBlocked != null) {
            RelationshipRow(
                text = stringResource(if (locallyBlocked) Res.string.local_unblock_user else Res.string.local_block_user),
                icon = AppIcon.Block, enabled = enabled, loading = localBusy,
                onClick = onLocalBlock,
            )
        } else if (!localLoadFailed) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                Text(stringResource(Res.string.local_block_loading))
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(Res.string.local_block_explanation), style = MaterialTheme.typography.bodySmall)
            if (localLoadFailed) {
                Text(
                    stringResource(Res.string.local_block_load_failed),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = onRetryLocal, enabled = enabled, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(Res.string.comments_retry))
                }
            }
            if (localWriteFailed) {
                Text(
                    stringResource(Res.string.local_block_action_failed),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun RelationshipRow(text: String, icon: AppIcon, enabled: Boolean, loading: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp).padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        else Icon(icon.imageVector, contentDescription = null, modifier = Modifier.size(24.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun RelationshipError(error: String) {
    Text(
        error,
        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
    )
}
