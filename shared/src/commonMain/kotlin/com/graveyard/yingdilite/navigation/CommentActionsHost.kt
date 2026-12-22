package com.graveyard.yingdilite.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.graveyard.core.data.comment.CommentActionResult
import com.graveyard.core.data.comment.CommentActionsController
import com.graveyard.core.data.comment.CommentMenu
import com.graveyard.core.data.result.DataError
import com.graveyard.core.designsystem.component.comment.CommentActionStrings
import com.graveyard.core.designsystem.component.comment.CommentActionsHost
import com.graveyard.core.designsystem.component.comment.CommentActionsSheet
import com.graveyard.core.designsystem.component.comment.CommentSheetContent
import com.graveyard.core.designsystem.component.comment.OwnCommentActionsSheetContent
import com.graveyard.core.designsystem.component.comment.UserRelationshipSheetContent
import com.graveyard.core.designsystem.navigation.auth.UserRelationshipAuthAction
import com.graveyard.core.model.user.RelationshipAction
import kotlinx.coroutines.flow.filterNotNull
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Collect once in the originating entry, even when the pager composes both pages. */
internal val commentActionsHost: CommentActionsHost<CommentActionsController> = {
    controller, interactive, snackbar, result, takeResult, canInteract, login ->
    val menu by controller.menu.collectAsState()
    val account by controller.account.collectAsState()
    val currentCanInteract by rememberUpdatedState(canInteract)
    LaunchedEffect(result, interactive, account) {
        if (result != null && result.request.continuation == UserRelationshipAuthAction &&
            interactive && result.userId == account.userId && currentCanInteract()
        ) {
            takeResult(result)?.let { controller.resumeLogin(it.userId) }
        }
    }
    LaunchedEffect(controller, interactive, snackbar) {
        if (interactive) controller.feedback.filterNotNull().collect { event ->
            if (controller.consume(event) && currentCanInteract()) {
                val message = when (event.result) {
                    CommentActionResult.Deleted -> CommentActionStrings.deleted
                    CommentActionResult.Followed -> CommentActionStrings.followed
                    CommentActionResult.Unfollowed -> CommentActionStrings.unfollowed
                    CommentActionResult.Blocked -> CommentActionStrings.blocked
                    CommentActionResult.Unblocked -> CommentActionStrings.unblocked
                    CommentActionResult.LocallyBlocked -> CommentActionStrings.locallyBlocked
                    CommentActionResult.LocallyUnblocked -> CommentActionStrings.locallyUnblocked
                }
                snackbar.showSnackbar(getString(message))
            }
        }
    }
    menu?.let { target ->
        val enabled = interactive && result == null && target.current
        val sheet: CommentSheetContent = {
            key(target) {
                val dismiss = { if (target.current) controller.dismiss() }
                NavigationBackHandler(
                    state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
                    isBackEnabled = enabled,
                    onBackCompleted = dismiss,
                )
                CommentActionsSheet(enabled, dismiss) {
                    CommentMenuContent(target, enabled, currentCanInteract, login)
                }
            }
        }
        sheet
    }
}

@Composable
private fun CommentMenuContent(
    menu: CommentMenu,
    interactive: Boolean,
    canInteract: () -> Boolean,
    login: (String) -> Unit,
) {
    val relationship = menu.relationship
    if (relationship == null) {
        val deletions by menu.deletions.collectAsState()
        val error by menu.deleteError.collectAsState()
        OwnCommentActionsSheetContent(
            commentId = menu.target.id,
            interactive = interactive,
            busy = menu.target.id in deletions.pendingIds,
            error = error?.message(),
            onDelete = { if (canInteract()) menu.delete() },
        )
        return
    }
    val state by relationship.state.collectAsState()
    val local by relationship.local.state.collectAsState()
    val actions by relationship.local.actions.collectAsState()
    val locallyBlocked = local.snapshot?.blockedUserIds?.contains(menu.target.authorId)
    UserRelationshipSheetContent(
        interactive = interactive,
        guest = menu.guest,
        loading = state.loading,
        followed = state.relationship?.isFollowed,
        blocked = state.relationship?.isBlocked,
        confirmingBlock = state.confirmingBlock,
        changingFollow = state.pending == RelationshipAction.Follow || state.pending == RelationshipAction.Unfollow,
        changingBlock = state.pending == RelationshipAction.Block || state.pending == RelationshipAction.Unblock,
        error = state.error?.message(),
        locallyBlocked = locallyBlocked,
        localBusy = menu.target.authorId in actions.pendingUserIds,
        localLoadFailed = local.error != null,
        localWriteFailed = actions.feedback?.error != null,
        onLogin = { if (canInteract() && menu.requestLogin()) login(it) },
        onRetry = relationship::load,
        onFollow = { if (canInteract()) relationship.toggleFollow() },
        onBlock = { if (canInteract()) relationship.toggleBlock() },
        onConfirmBlock = { if (canInteract()) relationship.confirmBlock() },
        onCancelBlock = relationship::cancelBlock,
        onRetryLocal = relationship.local::retry,
        onLocalBlock = {
            if (canInteract()) {
                if (locallyBlocked == true) relationship.unblockLocally() else relationship.blockLocally()
            }
        },
    )
}

@Composable
private fun DataError.message(): String {
    (this as? DataError.Business)?.retMsg?.takeIf { it.isNotBlank() }?.let { return it }
    return stringResource(when (this) {
        DataError.Network -> CommentActionStrings.network
        DataError.Timeout -> CommentActionStrings.timeout
        else -> CommentActionStrings.failure
    })
}
