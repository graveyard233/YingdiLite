package com.graveyard.core.model.card

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Game {
    @SerialName("hearthstone")
    Hearthstone,
}

fun Game.normalizeCardId(cardId: String): String? = when (this) {
    Game.Hearthstone -> cardId.toLongOrNull()?.takeIf { it > 0L }?.toString()
}
