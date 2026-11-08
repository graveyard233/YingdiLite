package com.graveyard.feature.news.ui.articleDetail.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.graveyard.core.data.result.DataError
import com.graveyard.feature.news.viewmodel.ArticleReadingSession
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.getString
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_interaction_failed

@Composable
internal fun CommentVoteFeedback(
    session: ArticleReadingSession,
    userId: Long?,
    active: Boolean,
    snackbarHostState: SnackbarHostState,
) {
    LaunchedEffect(session, userId, active, snackbarHostState) {
        if (!active || userId == null) return@LaunchedEffect
        session.votes.feedback.map { items -> items.firstOrNull { it.userId == userId } }
            .distinctUntilChanged().collect { pending ->
                val feedback = pending?.let { session.votes.consumeFeedback(it.id) } ?: return@collect
                val message = (feedback.error as? DataError.Business)?.retMsg?.takeIf { it.isNotBlank() }
                    ?: getString(Res.string.article_interaction_failed)
                snackbarHostState.showSnackbar(message)
            }
    }
}
