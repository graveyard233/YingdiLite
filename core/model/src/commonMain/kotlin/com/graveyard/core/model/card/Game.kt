package com.graveyard.core.model.card

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Game {
    @SerialName("hearthstone")
    Hearthstone,
}
