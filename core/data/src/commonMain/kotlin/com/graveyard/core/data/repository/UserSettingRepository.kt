package com.graveyard.core.data.repository

import com.graveyard.core.data.local.preferences.UserSettings
import com.graveyard.core.model.user.ReadHistoryEntry

/** Shared application settings access, reusing the existing storage and flows. */
class UserSettingRepository(
    private val userSettings: UserSettings,
) {
    val localBlocklistState = userSettings.localBlocklistState
    val localBlockedUsers = userSettings.localBlockedUsers
    val readHistory = userSettings.readHistory

    fun retryLocalBlocklist() = userSettings.retryLocalBlocklist()

    suspend fun blockUser(userId: Long, username: String, avatarUrl: String) =
        userSettings.blockUser(userId, username, avatarUrl)

    suspend fun unblockUser(userId: Long) = userSettings.unblockUser(userId)

    suspend fun mergeReadHistory(entries: List<ReadHistoryEntry>) = userSettings.mergeReadHistory(entries)
}
