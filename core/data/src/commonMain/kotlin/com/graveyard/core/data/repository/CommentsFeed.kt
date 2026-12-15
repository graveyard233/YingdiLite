package com.graveyard.core.data.repository

import androidx.paging.PagingData
import com.graveyard.core.model.comment.CommentThread
import com.graveyard.core.model.comment.CommentsMetadata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** A paging session for one post and one comment ordering. */
data class CommentsFeed(
    val comments: Flow<PagingData<CommentThread>>,
    val state: StateFlow<CommentsFeedState>,
)

/**
 * Metadata of the latest first page that was fetched successfully.
 *
 * The repository only replaces [metadata] when a page of the current session [generation]
 * succeeds, so a failed refresh keeps the previous value and an invalidated source can never
 * overwrite a newer session. Rendering this out of band keeps the paging data a plain list of
 * comments, without a synthetic header entry.
 */
data class CommentsFeedState(
    val metadata: CommentsMetadata? = null,
    val generation: Long = 0,
)
