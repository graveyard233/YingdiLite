package com.graveyard.feature.cards.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.graveyard.core.data.repository.CardRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.card.CardDetail
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.card.normalizeCardId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface CardDetailUiState {
    data object Idle : CardDetailUiState
    data object Loading : CardDetailUiState
    data class Content(val detail: CardDetail) : CardDetailUiState
    data class Error(val error: DataError, val canRetry: Boolean) : CardDetailUiState
}

internal class CardDetailViewModel(
    private val game: Game,
    routeCardId: String,
    private val repository: CardRepository,
) : ViewModel() {
    private val cardId = game.normalizeCardId(routeCardId)
    private val mutableUiState = MutableStateFlow<CardDetailUiState>(CardDetailUiState.Idle)
    val uiState = mutableUiState.asStateFlow()

    fun loadIfNeeded() {
        if (mutableUiState.value == CardDetailUiState.Idle) load()
    }

    fun retry() {
        val state = mutableUiState.value
        if (state is CardDetailUiState.Error && state.canRetry) load()
    }

    private fun load() {
        if (cardId == null) {
            mutableUiState.value = CardDetailUiState.Error(DataError.Parsing, canRetry = false)
            return
        }
        mutableUiState.value = CardDetailUiState.Loading
        viewModelScope.launch {
            mutableUiState.value = when (val result = repository.getCard(game, cardId)) {
                is DataResult.Success -> CardDetailUiState.Content(result.data)
                is DataResult.Failure -> CardDetailUiState.Error(result.error, canRetry = true)
            }
        }
    }
}
