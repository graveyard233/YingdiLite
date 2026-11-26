package com.graveyard.core.data.network.model

import kotlinx.serialization.Serializable

/** The legacy card API uses success/card rather than the signed Web API envelope. */
@Serializable
internal data class HearthstoneCardResponse(
    val success: Boolean = false,
    val card: HearthstoneCardDto? = null,
    val msg: String? = null,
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
)

@Serializable
internal data class HearthstoneRuneCostDto(
    val blood: Int = 0,
    val frost: Int = 0,
    val unholy: Int = 0,
)
