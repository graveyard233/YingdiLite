package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import com.graveyard.core.data.comment.CommentBlocklistController
import com.graveyard.core.data.repository.LocalBlocklistState
import kotlinx.coroutines.flow.filterNotNull
import org.jetbrains.compose.resources.getString
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_unblock_failed
import yingdilite.feature.community.generated.resources.community_user_unblocked

/** 正文和独立评论页只在 Route 收集一次，隐藏的 Pager 页不消费反馈。 */
internal data class CommunityCommentBlocklist(
    val state: LocalBlocklistState,
    val pendingUserIds: Set<Long> = emptySet(),
    val onRetry: () -> Unit,
    val onUnblock: ((Long) -> Unit)? = null,
) {
    val blockedUserIds get() = state.snapshot?.blockedUserIds.orEmpty()

    fun forPane(visible: Boolean) = if (visible) this else copy(onRetry = {}, onUnblock = null)
}

@Composable
internal fun rememberCommunityCommentBlocklist(
    controller: CommentBlocklistController,
    interactive: Boolean,
    snackbar: SnackbarHostState,
): CommunityCommentBlocklist {
    val state by controller.state.collectAsState()
    val actions by controller.actions.collectAsState()
    LaunchedEffect(controller, interactive, snackbar) {
        if (!interactive) return@LaunchedEffect
        snapshotFlow { actions.feedback }.filterNotNull().collect { feedback ->
            controller.consumeFeedback(feedback.id)
            val message = if (feedback.error != null) Res.string.community_unblock_failed
            else Res.string.community_user_unblocked
            snackbar.showSnackbar(getString(message))
        }
    }
    return remember(controller, state, actions.pendingUserIds, interactive) {
        CommunityCommentBlocklist(
            state = state,
            pendingUserIds = actions.pendingUserIds,
            onRetry = { if (interactive) controller.retry() },
            onUnblock = if (interactive) controller::unblockUser else null,
        )
    }
}
