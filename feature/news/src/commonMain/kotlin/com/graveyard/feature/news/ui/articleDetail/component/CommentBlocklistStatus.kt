package com.graveyard.feature.news.ui.articleDetail.component

import com.graveyard.core.designsystem.component.comment.CommentActionStrings
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import com.graveyard.core.data.comment.CommentBlocklistFeedback
import kotlinx.coroutines.flow.filterNotNull
import org.jetbrains.compose.resources.getString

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
                pending.error != null -> CommentActionStrings.localFailure
                pending.isBlocked -> CommentActionStrings.locallyBlocked
                else -> CommentActionStrings.locallyUnblocked
            })
            snackbar.showSnackbar(message)
        }
    }
}
