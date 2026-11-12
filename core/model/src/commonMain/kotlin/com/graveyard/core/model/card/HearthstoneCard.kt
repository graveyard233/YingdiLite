package com.graveyard.core.model.card

/** Hearthstone card details; other games use their own models. Rules are plain text. */
data class HearthstoneCard(
    val id: Long,
    val name: String,
    val englishName: String,
    val imageUrl: String?,
    val mana: Int?,
    val attack: Int?,
    val health: Int?,
    val type: String,
    val race: String,
    val rarity: String,
    val rule: String,
    val seriesName: String,
)
