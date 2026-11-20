package com.graveyard.core.data.repository

import com.graveyard.core.data.local.preferences.UserSettings

/** Shared application settings access, reusing the existing storage and flows. */
class UserSettingRepository(
    private val userSettings: UserSettings,
) {
    val localBlocklistState = userSettings.localBlocklistState
    val localBlockedUsers = userSettings.localBlockedUsers

    fun retryLocalBlocklist() = userSettings.retryLocalBlocklist()

    suspend fun blockUser(userId: Long, username: String, avatarUrl: String) =
        userSettings.blockUser(userId, username, avatarUrl)

    suspend fun unblockUser(userId: Long) = userSettings.unblockUser(userId)

    suspend fun markPostRead(postId: String) = userSettings.markPostRead(postId)
}
