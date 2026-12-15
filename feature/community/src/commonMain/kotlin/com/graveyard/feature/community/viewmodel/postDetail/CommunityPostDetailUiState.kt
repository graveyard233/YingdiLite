package com.graveyard.feature.community.viewmodel.postDetail

import com.graveyard.core.data.repository.CommentsFeed
import com.graveyard.core.model.comment.CommentOrder

internal data class PostCommentsState(
    val order: CommentOrder,
    val feed: CommentsFeed? = null,
)
