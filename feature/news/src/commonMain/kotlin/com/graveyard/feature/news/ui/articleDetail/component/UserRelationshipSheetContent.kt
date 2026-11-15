package com.graveyard.feature.news.ui.articleDetail.component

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
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.graveyard.core.data.result.DataError
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.model.user.RelationshipAction
import com.graveyard.feature.news.ui.newsList.component.newsErrorMessage
import com.graveyard.feature.news.viewmodel.UserSettingViewModel
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.news_retry
import yingdilite.feature.news.generated.resources.local_block_user
import yingdilite.feature.news.generated.resources.local_unblock_user
import yingdilite.feature.news.generated.resources.local_block_explanation
import yingdilite.feature.news.generated.resources.local_block_loading
import yingdilite.feature.news.generated.resources.local_block_load_failed
import yingdilite.feature.news.generated.resources.local_block_action_failed
import yingdilite.feature.news.generated.resources.local_user_blocked
import yingdilite.feature.news.generated.resources.local_user_unblocked
import yingdilite.feature.news.generated.resources.relationship_back
import yingdilite.feature.news.generated.resources.relationship_block
import yingdilite.feature.news.generated.resources.relationship_block_confirm
import yingdilite.feature.news.generated.resources.relationship_block_explanation
import yingdilite.feature.news.generated.resources.relationship_blocked
import yingdilite.feature.news.generated.resources.relationship_follow
import yingdilite.feature.news.generated.resources.relationship_followed
import yingdilite.feature.news.generated.resources.relationship_load_failed
import yingdilite.feature.news.generated.resources.relationship_login
import yingdilite.feature.news.generated.resources.relationship_login_hint
import yingdilite.feature.news.generated.resources.relationship_self
import yingdilite.feature.news.generated.resources.relationship_unblock
import yingdilite.feature.news.generated.resources.relationship_unblocked
import yingdilite.feature.news.generated.resources.relationship_unfollow
import yingdilite.feature.news.generated.resources.relationship_unfollowed

/** 平台关系与独立的本地用户屏蔽；由来源评论窗格承载。 */
@Composable
fun UserRelationshipSheetContent(
    targetUserId: Long,
    interactive: Boolean,
    onLogin: (String) -> Unit,
    onCompleted: (String) -> Unit,
    targetUsername: String = "",
    targetAvatarUrl: String = "",
) {
    // 菜单关闭时释放；不占用页面的默认 ViewModelStore，也不复用上一个作者的状态。
    val owner = remember(targetUserId) {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(owner) {
        onDispose { owner.viewModelStore.clear() }
    }
    val viewModel: UserSettingViewModel = koinViewModel(viewModelStoreOwner = owner) { parametersOf(targetUserId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val localBlocklist by viewModel.localBlocklistState.collectAsStateWithLifecycle()
    val localActions by viewModel.localBlocklistActions.collectAsStateWithLifecycle()
    val localFeedback = localActions.feedback
    LaunchedEffect(localFeedback?.id, interactive) {
        if (interactive && localFeedback != null && localFeedback.error == null) {
            val message = getString(
                if (localFeedback.isBlocked) Res.string.local_user_blocked else Res.string.local_user_unblocked,
            )
            viewModel.consumeLocalBlocklistFeedback(localFeedback.id)
            onCompleted(message)
        }
    }
    LaunchedEffect(state.completedAction, interactive) {
        val action = state.completedAction ?: return@LaunchedEffect
        if (interactive) onCompleted(getString(when (action) {
            RelationshipAction.Follow -> Res.string.relationship_followed
            RelationshipAction.Unfollow -> Res.string.relationship_unfollowed
            RelationshipAction.Block -> Res.string.relationship_blocked
            RelationshipAction.Unblock -> Res.string.relationship_unblocked
        }))
    }
    val busy = state.pendingAction != null
    val localBusy = targetUserId in localActions.pendingUserIds
    val enabled = interactive && !busy && !localBusy
    val relationship = state.relationship
    val loginMessage = stringResource(Res.string.relationship_login_hint)
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
        when {
            state.restoring || state.isLoading -> Box(
                Modifier.fillMaxWidth().heightIn(min = 112.dp), contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            state.userId == null -> Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(loginMessage)
                Button(onClick = { onLogin(loginMessage) }, enabled = enabled, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(Res.string.relationship_login))
                }
            }
            state.userId == targetUserId -> Text(
                stringResource(Res.string.relationship_self), modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
            )
            state.confirmingBlock -> Column(
                Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(stringResource(Res.string.relationship_block_confirm), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(Res.string.relationship_block_explanation), style = MaterialTheme.typography.bodyMedium)
                state.error?.let { RelationshipError(it) }
                Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = viewModel::cancelBlock, enabled = enabled) {
                        Text(stringResource(Res.string.relationship_back))
                    }
                    Button(
                        onClick = viewModel::confirmBlock, enabled = enabled,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) {
                        if (busy) CircularProgressIndicator(
                            Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onError,
                        )
                        else Text(stringResource(Res.string.relationship_block_confirm))
                    }
                }
            }
            relationship != null -> {
                val followAction = if (relationship.isFollowed) RelationshipAction.Unfollow else RelationshipAction.Follow
                val blockAction = if (relationship.isBlocked) RelationshipAction.Unblock else RelationshipAction.Block
                RelationshipRow(
                    text = stringResource(if (relationship.isFollowed) Res.string.relationship_unfollow else Res.string.relationship_follow),
                    icon = if (relationship.isFollowed) AppIcon.PersonRemove else AppIcon.PersonAdd,
                    enabled = enabled, loading = state.pendingAction == followAction,
                    onClick = { viewModel.select(followAction) },
                )
                RelationshipRow(
                    text = stringResource(if (relationship.isBlocked) Res.string.relationship_unblock else Res.string.relationship_block),
                    icon = AppIcon.Block, enabled = enabled, loading = state.pendingAction == blockAction,
                    onClick = { viewModel.select(blockAction) },
                )
                state.error?.let { Box(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) { RelationshipError(it) } }
            }
            else -> Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.relationship_load_failed), style = MaterialTheme.typography.titleSmall)
                state.error?.let { RelationshipError(it) }
                TextButton(onClick = viewModel::load, enabled = interactive, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(Res.string.news_retry))
                }
            }
        }
        // 不依赖登录、平台关系查询或平台屏蔽状态。
        if (targetUserId > 0L && state.userId != targetUserId) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            val snapshot = localBlocklist.snapshot
            if (snapshot != null) {
                val isBlocked = targetUserId in snapshot.blockedUserIds
                RelationshipRow(
                    text = stringResource(if (isBlocked) Res.string.local_unblock_user else Res.string.local_block_user),
                    icon = AppIcon.Block, enabled = enabled, loading = localBusy,
                    onClick = {
                        if (isBlocked) viewModel.unblockUserLocally()
                        else viewModel.blockUserLocally(targetUsername, targetAvatarUrl)
                    },
                )
            } else if (localBlocklist.error == null) {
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
                if (localBlocklist.error != null) {
                    Text(
                        stringResource(Res.string.local_block_load_failed),
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = viewModel::retryLocalBlocklist, enabled = enabled, modifier = Modifier.align(Alignment.End)) {
                        Text(stringResource(Res.string.news_retry))
                    }
                }
                if (localFeedback?.error != null) {
                    Text(
                        stringResource(Res.string.local_block_action_failed),
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
                    )
                }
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
private fun RelationshipError(error: DataError) {
    Text(
        (error as? DataError.Business)?.retMsg?.takeIf { it.isNotBlank() } ?: error.newsErrorMessage(),
        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
    )
}
