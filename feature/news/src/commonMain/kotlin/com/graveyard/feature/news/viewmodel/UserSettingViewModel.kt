package com.graveyard.feature.news.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.comment.CommentBlocklistController
import com.graveyard.core.data.repository.UserSettingRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.user.RelationshipAction
import com.graveyard.core.model.user.UserRelationship
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class UserSettingUiState(
    val userId: Long? = null,
    val restoring: Boolean = true,
    val relationship: UserRelationship? = null,
    val isLoading: Boolean = false,
    val pendingAction: RelationshipAction? = null,
    val confirmingBlock: Boolean = false,
    val error: DataError? = null,
    val completedAction: RelationshipAction? = null,
)

internal class UserSettingViewModel(
    private val targetUserId: Long,
    private val authRepository: AuthRepository,
    userSettingRepository: UserSettingRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(UserSettingUiState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null
    private val localBlocklist = CommentBlocklistController(viewModelScope, userSettingRepository)
    val localBlocklistState = localBlocklist.state
    val localBlocklistActions = localBlocklist.actions

    fun retryLocalBlocklist() = localBlocklist.retry()

    fun blockUserLocally(username: String, avatarUrl: String) {
        if ((authRepository.state.value as? AuthState.Authenticated)?.userId == targetUserId) return
        localBlocklist.blockUser(targetUserId, username, avatarUrl)
    }

    fun unblockUserLocally() = localBlocklist.unblockUser(targetUserId)

    fun consumeLocalBlocklistFeedback(id: Long) = localBlocklist.consumeFeedback(id)

    init {
        viewModelScope.launch {
            authRepository.state.map { (it as? AuthState.Authenticated)?.userId to (it == AuthState.Restoring) }
                .distinctUntilChanged().collect { (userId, restoring) ->
                    request?.cancel()
                    mutableState.value = UserSettingUiState(userId = userId, restoring = restoring)
                    if (userId != null) load()
                }
        }
    }

    fun load() {
        val current = state.value
        val userId = current.userId ?: return
        if (current.isLoading || current.pendingAction != null) return
        mutableState.update { it.copy(isLoading = true, error = null) }
        request = viewModelScope.launch {
            when (val result = authRepository.getUserInfo(targetUserId, userId)) {
                is DataResult.Success -> mutableState.update {
                    it.copy(
                        relationship = UserRelationship(
                            isFollowed = result.data.isFollowed,
                            isBlocked = result.data.isBlocked,
                        ),
                        isLoading = false,
                    )
                }
                is DataResult.Failure -> mutableState.update { it.copy(error = result.error, isLoading = false) }
            }
        }
    }

    fun select(action: RelationshipAction) {
        if (state.value.relationship == null || state.value.pendingAction != null) return
        if (action == RelationshipAction.Block) {
            mutableState.update { it.copy(confirmingBlock = true, error = null) }
        } else perform(action)
    }

    fun cancelBlock() {
        if (state.value.pendingAction == null) mutableState.update { it.copy(confirmingBlock = false, error = null) }
    }

    fun confirmBlock() {
        if (state.value.confirmingBlock) perform(RelationshipAction.Block)
    }

    private fun perform(action: RelationshipAction) {
        val current = state.value
        val userId = current.userId ?: return
        val relationship = current.relationship ?: return
        if (current.pendingAction != null || userId == targetUserId) return
        mutableState.update { it.copy(pendingAction = action, error = null) }
        request = viewModelScope.launch {
            when (val result = authRepository.operateRelationship(targetUserId, action, userId)) {
                is DataResult.Success -> {
                    val updatedRelationship = when (action) {
                        RelationshipAction.Follow -> relationship.copy(isFollowed = true)
                        RelationshipAction.Unfollow -> relationship.copy(isFollowed = false)
                        RelationshipAction.Block -> relationship.copy(isBlocked = true)
                        RelationshipAction.Unblock -> relationship.copy(isBlocked = false)
                    }
                    mutableState.update {
                        it.copy(relationship = updatedRelationship, pendingAction = null, completedAction = action)
                    }
                }
                is DataResult.Failure -> mutableState.update { it.copy(pendingAction = null, error = result.error) }
            }
        }
    }
}
