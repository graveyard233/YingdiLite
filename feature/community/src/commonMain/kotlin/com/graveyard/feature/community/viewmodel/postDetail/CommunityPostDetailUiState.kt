package com.graveyard.feature.community.viewmodel.postDetail

import com.graveyard.core.data.repository.ArticleCommentsFeed
import com.graveyard.core.model.news.ArticleCommentOrder

internal data class PostCommentsState(
    val order: ArticleCommentOrder,
    val feed: ArticleCommentsFeed? = null,
)
