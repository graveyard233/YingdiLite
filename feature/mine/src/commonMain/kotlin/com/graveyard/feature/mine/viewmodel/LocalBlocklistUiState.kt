package com.graveyard.feature.mine.viewmodel

import com.graveyard.core.model.user.LocalBlockedUser

data class LocalBlocklistUiState(
    // null means no successful read yet, rather than an empty list.
    val users: List<LocalBlockedUser>? = null,
    val readFailed: Boolean = false,
    val pendingUserIds: Set<Long> = emptySet(),
    val failedUserIds: Set<Long> = emptySet(),
)

enum class LocalBlocklistUiEvent {
    UnblockSucceeded,
    UnblockFailed,
}
