package com.graveyard.core.data.repository

import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.card.DeckDetail
import com.graveyard.core.model.card.DeckGame

interface DeckRepository {
    suspend fun getDeck(game: DeckGame, deckId: Long): DataResult<DeckDetail>
}
