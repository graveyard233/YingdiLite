package com.graveyard.core.data.mapper

import com.graveyard.core.model.user.ReadHistoryEntry
import com.graveyard.core.model.user.ReadHistoryKind
import com.graveyard.core.model.user.ReadRecord

fun ReadRecord.toReadHistoryEntry(): ReadHistoryEntry = ReadHistoryEntry(
    postId = post.id.toString(),
    readAt = readAt,
    title = post.title.ifBlank { post.summary.take(160) },
    kind = when (post.type) {
        // TODO: type 13 may also represent a community rich-text post. Replace this
        // with source-aware mapping once read-record-list exposes a reliable source.
        12, 13, 21 -> ReadHistoryKind.News
        11, 16, 17 -> ReadHistoryKind.Community
        else -> ReadHistoryKind.Other
    },
    author = author.nickname,
    cover = post.cover.ifBlank { post.images.substringBefore(',').trim() },
)
