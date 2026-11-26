package com.graveyard.yingdilite.navigation.cards

import androidx.navigation3.runtime.NavKey
import com.graveyard.core.designsystem.navigation.Navigator
import com.graveyard.core.model.card.DeckGame
import com.graveyard.feature.cards.navigation.DeckDetailRoute
import kotlin.uuid.Uuid

/** Shared entry point for every feature that can open a supported game's deck. */
internal fun Navigator.openDeck(game: DeckGame, deckId: Long, source: NavKey) {
    if (deckId <= 0L || state.currentKey != source) return
    navigate(DeckDetailRoute(game, deckId, Uuid.random().toString()))
}
