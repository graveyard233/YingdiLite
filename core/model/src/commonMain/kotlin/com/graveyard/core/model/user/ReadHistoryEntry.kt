package com.graveyard.core.model.user

import kotlinx.serialization.Serializable

@Serializable
data class ReadHistoryEntry(
    val postId: String,
    /** Unix seconds. */
    val readAt: Long = 0,
    val title: String = "",
    val kind: ReadHistoryKind = ReadHistoryKind.Other,
    val author: String = "",
    val cover: String = "",
)

@Serializable
enum class ReadHistoryKind { News, Community, Other }
