package com.graveyard.yingdilite.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
internal data class CommentActionsRoute(
    val targetUserId: Long,
    val deleteCommentId: Long? = null,
    val instanceId: String = Uuid.random().toString(),
) : NavKey
