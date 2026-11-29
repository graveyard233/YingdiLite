package com.graveyard.core.model.card

/** Hearthstone card details with a plain-text rule for callers that do not render formatting. */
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
    val relatedCards: List<HearthstoneCard> = emptyList(),
    val faction: String = "",
    val description: String = "",
    val artist: String = "",
    val standard: Boolean = false,
    val wild: Boolean = false,
    val forge: Int? = null,
    val goldForge: Int? = null,
    val decompose: Int? = null,
    val goldDecompose: Int? = null,
    val ruleParts: List<HearthstoneCardRulePart> = emptyList(),
) : CardDetail

data class HearthstoneCardRulePart(val text: String, val bold: Boolean)
