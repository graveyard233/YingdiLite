package com.graveyard.feature.mine.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.graveyard.core.data.repository.UserSettingRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LocalBlocklistViewModel(
    private val userSettingRepository: UserSettingRepository,
) : ViewModel() {
    private data class Actions(
        val pendingUserIds: Set<Long> = emptySet(),
        val failedUserIds: Set<Long> = emptySet(),
    )

    private val actions = MutableStateFlow(Actions())
    private val eventChannel = Channel<LocalBlocklistUiEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    val uiState = combine(userSettingRepository.localBlocklistState, actions) { state, action ->
        LocalBlocklistUiState(
            users = state.snapshot?.users?.sortedByDescending { it.blockedAt },
            readFailed = state.error != null,
            pendingUserIds = action.pendingUserIds,
            failedUserIds = action.failedUserIds,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = userSettingRepository.localBlocklistState.value.let { state ->
            LocalBlocklistUiState(
                users = state.snapshot?.users?.sortedByDescending { it.blockedAt },
                readFailed = state.error != null,
            )
        },
    )

    fun retry() = userSettingRepository.retryLocalBlocklist()

    fun unblockUser(userId: Long) {
        if (userSettingRepository.localBlocklistState.value.snapshot?.blockedUserIds?.contains(userId) != true) return
        val previous = actions.getAndUpdate {
            it.copy(
                pendingUserIds = it.pendingUserIds + userId,
                failedUserIds = it.failedUserIds - userId,
            )
        }
        if (userId in previous.pendingUserIds) return

        viewModelScope.launch {
            try {
                userSettingRepository.unblockUser(userId)
                // Confirmed membership always comes from the repository, never a UI-only removal.
                eventChannel.send(LocalBlocklistUiEvent.UnblockSucceeded)
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                actions.update { it.copy(failedUserIds = it.failedUserIds + userId) }
                eventChannel.send(LocalBlocklistUiEvent.UnblockFailed)
            } finally {
                actions.update { it.copy(pendingUserIds = it.pendingUserIds - userId) }
            }
        }
    }
}
