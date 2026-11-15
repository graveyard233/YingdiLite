package com.graveyard.feature.news.ui.articleDetail.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.graveyard.core.data.repository.LocalBlocklistState
import com.graveyard.feature.news.viewmodel.CommentBlocklistFeedback
import kotlinx.coroutines.flow.filterNotNull
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.local_block_action_failed
import yingdilite.feature.news.generated.resources.local_block_load_failed
import yingdilite.feature.news.generated.resources.local_block_loading
import yingdilite.feature.news.generated.resources.local_user_blocked
import yingdilite.feature.news.generated.resources.local_user_unblocked
import yingdilite.feature.news.generated.resources.news_retry

/** Wait for known membership before composing comments; keep the last good list on read errors. */
@Composable
internal fun CommentBlocklistGate(
    state: LocalBlocklistState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier) {
        if (state.isLoaded) {
            if (state.error != null) Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(Res.string.local_block_load_failed), modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = onRetry) { Text(stringResource(Res.string.news_retry)) }
            }
            content()
        } else Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.error == null) {
                    CircularProgressIndicator()
                    Text(stringResource(Res.string.local_block_loading))
                } else {
                    Text(stringResource(Res.string.local_block_load_failed), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text(stringResource(Res.string.news_retry)) }
                }
            }
        }
    }
}

/** Item unblocks report to their own page, independently of the menu feedback. */
@Composable
internal fun LocalBlocklistFeedback(
    feedback: CommentBlocklistFeedback?,
    interactive: Boolean,
    snackbar: SnackbarHostState,
    onConsumed: (Long) -> Unit,
) {
    val currentFeedback by rememberUpdatedState(feedback)
    val consume by rememberUpdatedState(onConsumed)
    LaunchedEffect(snackbar, interactive) {
        if (!interactive) return@LaunchedEffect
        snapshotFlow { currentFeedback }.filterNotNull().collect { pending ->
            consume(pending.id)
            val message = getString(when {
                pending.error != null -> Res.string.local_block_action_failed
                pending.isBlocked -> Res.string.local_user_blocked
                else -> Res.string.local_user_unblocked
            })
            snackbar.showSnackbar(message)
        }
    }
}
