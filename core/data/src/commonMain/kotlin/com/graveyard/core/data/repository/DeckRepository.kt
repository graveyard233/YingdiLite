package com.graveyard.core.data.repository

import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.card.DeckDetail
import com.graveyard.core.model.card.Game

interface DeckRepository {
    suspend fun getDeck(game: Game, deckId: Long): DataResult<DeckDetail>
}
