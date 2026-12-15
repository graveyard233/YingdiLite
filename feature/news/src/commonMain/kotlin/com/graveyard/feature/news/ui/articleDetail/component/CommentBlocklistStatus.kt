package com.graveyard.feature.news.ui.articleDetail.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import com.graveyard.feature.news.viewmodel.CommentBlocklistFeedback
import kotlinx.coroutines.flow.filterNotNull
import org.jetbrains.compose.resources.getString
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.local_block_action_failed
import yingdilite.feature.news.generated.resources.local_user_blocked
import yingdilite.feature.news.generated.resources.local_user_unblocked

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
