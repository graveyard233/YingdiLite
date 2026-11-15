package com.graveyard.core.data.repository

import com.graveyard.core.model.user.LocalBlockedUser

/** One successfully decoded version; membership is derived once, never persisted separately. */
data class LocalBlocklistSnapshot(
    val users: List<LocalBlockedUser>,
) {
    val blockedUserIds: Set<Long> = users.mapTo(HashSet(users.size)) { it.userId }
}

/** A failed read keeps the last good snapshot. A null snapshot is not an empty blocklist. */
data class LocalBlocklistState(
    val snapshot: LocalBlocklistSnapshot? = null,
    val error: Throwable? = null,
) {
    val isLoaded: Boolean get() = snapshot != null
}
