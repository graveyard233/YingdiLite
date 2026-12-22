package com.graveyard.core.data.comment

import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.UserSettingRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.user.RelationshipAction
import com.graveyard.core.model.user.UserRelationship
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CommentRelationshipState(
    val relationship: UserRelationship? = null,
    val loading: Boolean = false,
    val pending: RelationshipAction? = null,
    val confirmingBlock: Boolean = false,
    val error: DataError? = null,
)

/** Platform and device blocklists are independent. A failed profile lookup never prevents local blocking. */
class UserRelationshipController internal constructor(
    private val scope: CoroutineScope,
    private val auth: AuthRepository,
    settings: UserSettingRepository,
    private val target: CommentActionTarget,
    private val viewerId: Long?,
    private val active: (allowBlocked: Boolean) -> Boolean,
    private val completed: (CommentActionResult) -> Unit,
) {
    private val mutableState = MutableStateFlow(CommentRelationshipState())
    val state = mutableState.asStateFlow()
    val local = CommentBlocklistController(scope, settings)

    init {
        if (viewerId != null) load()
        scope.launch {
            local.actions.collect { actions ->
                val feedback = actions.feedback ?: return@collect
                if (feedback.error == null) {
                    completed(if (feedback.isBlocked) CommentActionResult.LocallyBlocked else CommentActionResult.LocallyUnblocked)
                }
            }
        }
    }

    fun load() {
        val userId = viewerId ?: return
        if (state.value.loading || state.value.pending != null) return
        mutableState.value = CommentRelationshipState(loading = true)
        scope.launch {
            val result = auth.getUserInfo(target.authorId, userId)
            ensureActive()
            mutableState.value = when (result) {
                is DataResult.Success -> CommentRelationshipState(
                    relationship = UserRelationship(result.data.isFollowed, result.data.isBlocked),
                )
                is DataResult.Failure -> CommentRelationshipState(error = result.error)
            }
        }
    }

    fun toggleFollow() {
        val current = state.value.relationship ?: return
        perform(if (current.isFollowed) RelationshipAction.Unfollow else RelationshipAction.Follow)
    }

    fun toggleBlock() {
        val current = state.value.relationship ?: return
        if (current.isBlocked) perform(RelationshipAction.Unblock)
        else if (!state.value.confirmingBlock) mutableState.update { it.copy(confirmingBlock = true, error = null) }
    }

    fun confirmBlock() {
        if (state.value.confirmingBlock) perform(RelationshipAction.Block)
    }

    fun cancelBlock() {
        if (state.value.pending == null) mutableState.update { it.copy(confirmingBlock = false, error = null) }
    }

    fun blockLocally() {
        if (active(false) && state.value.pending == null) {
            local.blockUser(target.authorId, target.username, target.avatarUrl)
        }
    }

    fun unblockLocally() {
        if (active(true) && state.value.pending == null) local.unblockUser(target.authorId)
    }

    private fun perform(action: RelationshipAction) {
        val userId = viewerId ?: return
        if (!active(false) || state.value.pending != null || target.authorId in local.actions.value.pendingUserIds) return
        mutableState.update { it.copy(pending = action, error = null) }
        scope.launch {
            val result = auth.operateRelationship(target.authorId, action, userId)
            ensureActive()
            when (result) {
                is DataResult.Success -> completed(when (action) {
                    RelationshipAction.Follow -> CommentActionResult.Followed
                    RelationshipAction.Unfollow -> CommentActionResult.Unfollowed
                    RelationshipAction.Block -> CommentActionResult.Blocked
                    RelationshipAction.Unblock -> CommentActionResult.Unblocked
                })
                is DataResult.Failure -> mutableState.update { it.copy(pending = null, error = result.error) }
            }
        }
    }
}
