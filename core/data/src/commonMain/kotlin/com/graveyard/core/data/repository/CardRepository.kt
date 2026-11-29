package com.graveyard.core.data.repository

import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.card.CardDetail
import com.graveyard.core.model.card.DeckDetail
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.card.HearthstoneCard

interface CardRepository {
    suspend fun getDeck(game: Game, deckId: Long): DataResult<DeckDetail>

    suspend fun getCard(game: Game, cardId: String): DataResult<CardDetail>

    suspend fun getHearthstoneCard(cardId: Long): DataResult<HearthstoneCard>
}
