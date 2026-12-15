package com.graveyard.core.data.repository

import androidx.paging.PagingData
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentRepliesMetadata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** A paging session for one main comment and one reply ordering. */
data class CommentRepliesFeed(
    val replies: Flow<PagingData<Comment>>,
    val state: StateFlow<CommentRepliesFeedState>,
)

/** Keeps the latest successful main comment across refreshes, guarded by source generation. */
data class CommentRepliesFeedState(
    val metadata: CommentRepliesMetadata? = null,
    val generation: Long = 0,
)
