package com.graveyard.feature.community.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object CommunityRoute : NavKey

@Serializable
data object CommunityChildRoute : NavKey

/** A community post opened from any tab in the application. */
@Serializable
data class CommunityPostRoute(
    val postId: Long,
    val title: String = "",
    val rawType: Int = 0,
    /** Distinguishes repeated opens from other pages while list selection keeps a stable identity. */
    val instanceId: String = "",
) : NavKey
