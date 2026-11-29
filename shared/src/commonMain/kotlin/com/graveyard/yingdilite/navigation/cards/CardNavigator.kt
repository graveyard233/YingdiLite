package com.graveyard.yingdilite.navigation.cards

import androidx.navigation3.runtime.NavKey
import com.graveyard.core.designsystem.navigation.Navigator
import com.graveyard.core.model.card.Game
import com.graveyard.feature.cards.navigation.CardDetailRoute
import kotlin.uuid.Uuid

internal fun Navigator.openCard(game: Game, cardId: String, source: NavKey) {
    if (state.currentKey != source) return

    val normalizedId = when (game) {
        Game.Hearthstone -> cardId.toLongOrNull()?.takeIf { it > 0L }?.toString()
    } ?: return

    navigate(CardDetailRoute(game, normalizedId, Uuid.random().toString()))
}
