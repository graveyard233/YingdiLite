package com.graveyard.core.data.network.model

import kotlinx.serialization.Serializable

/** The legacy card API uses success/card rather than the signed Web API envelope. */
@Serializable
internal data class HearthstoneCardResponse(
    val success: Boolean = false,
    val card: HearthstoneCardDto? = null,
    val msg: String? = null,
    val relatedCards: List<HearthstoneCardDto> = emptyList(),
)

@Serializable
internal data class HearthstoneCardDto(
    val id: Long = 0L,
    val cname: String? = null,
    val ename: String? = null,
    val img: String? = null,
    val mana: Int? = null,
    val attack: Int? = null,
    val hp: Int? = null,
    val clazz: String? = null,
    val race: String? = null,
    val rarity: String? = null,
    val rule: String? = null,
    val seriesName: String? = null,
    val thumbnail: String? = null,
    val runeCost: HearthstoneRuneCostDto? = null,
    val faction: String? = null,
    val description: String? = null,
    val artist: String? = null,
    val standard: Int? = null,
    val wild: Int? = null,
    val forge: Int? = null,
    val goldForge: Int? = null,
    val decompose: Int? = null,
    val goldDecompose: Int? = null,
)

@Serializable
internal data class HearthstoneRuneCostDto(
    val blood: Int = 0,
    val frost: Int = 0,
    val unholy: Int = 0,
)
