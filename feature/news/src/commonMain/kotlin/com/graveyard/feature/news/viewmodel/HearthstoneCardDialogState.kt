package com.graveyard.feature.news.viewmodel

import com.graveyard.core.data.result.DataError
import com.graveyard.core.model.card.HearthstoneCard

/** Transient article-owned state; null in the ViewModel means the dialog is closed. */
internal data class HearthstoneCardDialogState(
    val cardId: Long,
    val cardName: String,
    val imageUrl: String?,
    val isLoading: Boolean = true,
    val card: HearthstoneCard? = null,
    val error: DataError? = null,
)
