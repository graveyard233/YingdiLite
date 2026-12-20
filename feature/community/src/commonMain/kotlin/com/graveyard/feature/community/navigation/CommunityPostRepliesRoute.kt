package com.graveyard.feature.community.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** 父帖可能从不同 Tab 或同一帖子内重复打开，保留具体导航实例。 */
@Serializable
data class CommunityPostRepliesRoute(
    val post: CommunityPostRoute,
    val commentId: Long,
    val instanceId: String,
) : NavKey
