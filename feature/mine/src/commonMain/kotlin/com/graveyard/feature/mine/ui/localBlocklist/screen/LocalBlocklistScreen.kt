package com.graveyard.feature.mine.ui.localBlocklist.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.model.user.LocalBlockedUser
import com.graveyard.feature.mine.ui.localBlocklist.format.formatBlockedDate
import com.graveyard.feature.mine.viewmodel.LocalBlocklistUiState
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.mine.generated.resources.Res
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_back
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_count
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_empty_description
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_empty_title
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_joined
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_load_failed
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_load_failed_description
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_loading
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_recent
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_retry
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_scope_description
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_scope_title
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_stale_error
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_title
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_unblock
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_unblock_description
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_unblock_row_failed
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_unblocking_description
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_unknown_date
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_unknown_user

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalBlocklistScreen(
    uiState: LocalBlocklistUiState,
    interactive: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onUnblock: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // The host consumes horizontal safe areas; TopAppBar handles the status bar.
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom),
        topBar = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                TopAppBar(
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                    title = { Text(stringResource(Res.string.mine_local_blocklist_title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack, enabled = interactive) {
                            Icon(
                                AppIcon.ArrowBack.imageVector,
                                contentDescription = stringResource(Res.string.mine_local_blocklist_back),
                            )
                        }
                    },
                )
            }
        },
    ) { contentPadding ->
        Box(
            Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item(key = "scope") { LocalScopeNote() }
                val users = uiState.users
                when {
                    users == null && uiState.readFailed -> item(key = "read-error") {
                        BlocklistMessage(
                            title = stringResource(Res.string.mine_local_blocklist_load_failed),
                            description = stringResource(Res.string.mine_local_blocklist_load_failed_description),
                            onRetry = onRetry,
                            interactive = interactive,
                        )
                    }
                    users == null -> item(key = "loading") {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            CircularProgressIndicator()
                            Text(
                                stringResource(Res.string.mine_local_blocklist_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    else -> {
                        if (uiState.readFailed) item(key = "stale-error") {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text(
                                    stringResource(Res.string.mine_local_blocklist_stale_error),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                TextButton(onClick = onRetry, enabled = interactive) {
                                    Text(stringResource(Res.string.mine_local_blocklist_retry))
                                }
                            }
                        }
                        if (users.isEmpty()) {
                            item(key = "empty") {
                                BlocklistMessage(
                                    title = stringResource(Res.string.mine_local_blocklist_empty_title),
                                    description = stringResource(Res.string.mine_local_blocklist_empty_description),
                                )
                            }
                        } else {
                            item(key = "count") {
                                Row(
                                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        stringResource(Res.string.mine_local_blocklist_count, users.size),
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        stringResource(Res.string.mine_local_blocklist_recent),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            itemsIndexed(users, key = { _, user -> user.userId }, contentType = { _, _ -> "user" }) { index, user ->
                                BlockedUserRow(
                                    user = user,
                                    pending = user.userId in uiState.pendingUserIds,
                                    failed = user.userId in uiState.failedUserIds,
                                    interactive = interactive,
                                    onUnblock = { onUnblock(user.userId) },
                                )
                                if (index != users.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 72.dp, end = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalScopeNote() {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                AppIcon.Info.imageVector,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.mine_local_blocklist_scope_title), style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(Res.string.mine_local_blocklist_scope_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BlockedUserRow(
    user: LocalBlockedUser,
    pending: Boolean,
    failed: Boolean,
    interactive: Boolean,
    onUnblock: () -> Unit,
) {
    val name = user.username.takeIf(String::isNotBlank)
        ?: stringResource(Res.string.mine_local_blocklist_unknown_user, user.userId)
    val date = remember(user.blockedAt) { user.blockedAt.takeIf { it > 0L }?.let(::formatBlockedDate) }
    val supporting = when {
        failed -> stringResource(Res.string.mine_local_blocklist_unblock_row_failed)
        date != null -> stringResource(Res.string.mine_local_blocklist_joined, date)
        else -> stringResource(Res.string.mine_local_blocklist_unknown_date)
    }
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(
        Modifier.fillMaxWidth().heightIn(min = 80.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        // A settings list stays single-column; only its row action reflows on small windows / large text.
        if (maxWidth < 280.dp || fontScale > 1.3f) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    BlockedUserAvatar(user.avatarUrl)
                    BlockedUserIdentity(name, supporting, failed, Modifier.weight(1f))
                }
                UnblockButton(name, pending, interactive, onUnblock, Modifier.align(Alignment.End))
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BlockedUserAvatar(user.avatarUrl)
                BlockedUserIdentity(name, supporting, failed, Modifier.weight(1f))
                UnblockButton(name, pending, interactive, onUnblock)
            }
        }
    }
}

@Composable
private fun BlockedUserAvatar(avatarUrl: String) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (avatarUrl.isBlank()) {
            BlockedUserAvatarPlaceholder()
        } else {
            SubcomposeAsyncImage(
                model = avatarUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = { BlockedUserAvatarPlaceholder() },
                error = { BlockedUserAvatarPlaceholder() },
            )
        }
    }
}

@Composable
private fun BlockedUserAvatarPlaceholder() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(
            AppIcon.AccountCircle.imageVector,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BlockedUserIdentity(name: String, supporting: String, failed: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            supporting,
            style = MaterialTheme.typography.bodySmall,
            color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun UnblockButton(
    name: String,
    pending: Boolean,
    interactive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(
        if (pending) Res.string.mine_local_blocklist_unblocking_description
        else Res.string.mine_local_blocklist_unblock_description,
        name,
    )
    TextButton(
        onClick = onClick,
        enabled = interactive && !pending,
        modifier = modifier.heightIn(min = 48.dp).semantics { contentDescription = description },
    ) {
        Box(Modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            Text(stringResource(Res.string.mine_local_blocklist_unblock), modifier = Modifier.alpha(if (pending) 0f else 1f))
            if (pending) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun BlocklistMessage(
    title: String,
    description: String,
    interactive: Boolean = true,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(Modifier.size(72.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (onRetry == null) AppIcon.VisibilityOff.imageVector else AppIcon.Info.imageVector,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (onRetry != null) {
            TextButton(onClick = onRetry, enabled = interactive, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.mine_local_blocklist_retry))
            }
        }
    }
}
