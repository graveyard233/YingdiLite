package com.graveyard.feature.cards.navigation

import androidx.navigation3.runtime.NavKey
import com.graveyard.core.model.card.DeckGame
import kotlinx.serialization.Serializable

@Serializable
data class DeckDetailRoute(
    val game: DeckGame,
    val deckId: Long,
    val instanceId: String,
) : NavKey
