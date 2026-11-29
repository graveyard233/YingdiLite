package com.graveyard.feature.cards.navigation

import androidx.navigation3.runtime.NavKey
import com.graveyard.core.model.card.Game
import kotlinx.serialization.Serializable

@Serializable
data class CardDetailRoute(
    val game: Game,
    val cardId: String,
    val instanceId: String,
) : NavKey
