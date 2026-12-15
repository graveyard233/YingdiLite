package com.graveyard.feature.news.viewmodel

import com.graveyard.core.data.repository.ArticleContent
import com.graveyard.core.data.result.DataError
import com.graveyard.core.model.author.Author

data class ArticleUiState(
    val articleId: String,
    val articleTitle: String,
    val content: ArticleContent? = null,
    val newsAuthor: Author = Author(),
    val isLoading: Boolean = true,
    val error: DataError? = null,
    val interaction: ArticleInteractionState = ArticleInteractionState(),
    val isVoteCoolingDown: Boolean = false,
    val interactionFeedback: ArticleInteractionFeedback? = null,
)
