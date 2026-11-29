package com.graveyard.feature.cards.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.graveyard.core.data.repository.DeckRepository
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.card.DeckDetail
import com.graveyard.core.model.card.Game
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface DeckDetailUiState {
    data object Loading : DeckDetailUiState
    data class Content(val detail: DeckDetail) : DeckDetailUiState
    data object Error : DeckDetailUiState
}

internal class DeckDetailViewModel(
    private val game: Game,
    private val deckId: Long,
    private val repository: DeckRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow<DeckDetailUiState>(DeckDetailUiState.Loading)
    val uiState = mutableUiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() {
        if (mutableUiState.value == DeckDetailUiState.Error) load()
    }

    private fun load() {
        if (loadJob?.isActive == true) return
        mutableUiState.value = DeckDetailUiState.Loading
        loadJob = viewModelScope.launch {
            mutableUiState.value = when (val result = repository.getDeck(game, deckId)) {
                is DataResult.Success -> DeckDetailUiState.Content(result.data)
                is DataResult.Failure -> DeckDetailUiState.Error
            }
        }
    }
}
