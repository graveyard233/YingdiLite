package com.graveyard.core.model.user

import kotlinx.serialization.Serializable

/** A device-local user block, with saved author details shared across content features. */
@Serializable
data class LocalBlockedUser(
    val userId: Long,
    val username: String = "",
    val avatarUrl: String = "",
    /** Unix timestamp in milliseconds; 0 is reserved for records without a saved date. */
    val blockedAt: Long = 0L,
)
