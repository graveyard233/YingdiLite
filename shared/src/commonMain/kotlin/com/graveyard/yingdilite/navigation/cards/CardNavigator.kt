package com.graveyard.yingdilite.navigation.cards

import androidx.navigation3.runtime.NavKey
import com.graveyard.core.designsystem.navigation.Navigator
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.card.normalizeCardId
import com.graveyard.feature.cards.navigation.CardDetailRoute
import com.graveyard.yingdilite.navigation.community.isCurrentOrParentPost
import kotlin.uuid.Uuid

internal fun Navigator.openCard(game: Game, cardId: String, source: NavKey) {
    if (!isCurrentOrParentPost(source)) return

    val normalizedId = game.normalizeCardId(cardId) ?: return
    if (source is CardDetailRoute && source.game == game && game.normalizeCardId(source.cardId) == normalizedId) return

    navigate(CardDetailRoute(game, normalizedId, Uuid.random().toString()))
}
