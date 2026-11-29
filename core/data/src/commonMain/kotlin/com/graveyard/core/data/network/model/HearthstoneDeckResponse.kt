package com.graveyard.core.data.network.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/** Response from GET /hearthstone/deck/{deckId}. */
@Serializable
internal data class HearthstoneDeckResponse(
    val success: Boolean = false,
    val deck: HearthstoneDeckDto? = null,
    val cards: HearthstoneDeckCardsDto? = null,
    @SerialName("like_or_hate")
    val likeOrHate: Int = 0,
    val relatedRes: List<HearthstoneDeckRelatedResourceDto> = emptyList(),
    val collected: Boolean = false,
    val msg: String? = null,
)

@Serializable
internal data class HearthstoneDeckDto(
    val id: Long = 0L,
    val name: String? = null,
    val player: String? = null,
    val user: Long? = null,
    val faction: String? = null,
    val format: String? = null,
    val runeCost: HearthstoneRuneCostDto? = null,
    val price: Int? = null,
    val goldPrice: Int? = null,
    val openTime: Long? = null,
    val updated: Long? = null,
    val tags: String? = null,
    val code: String? = null,
    val remark: String? = null,
    val likes: Int? = null,
    val hates: Int? = null,
    val open: Int? = null,
    val deckImg: String? = null,
    /** JSON object encoded as a string, keyed by card type. */
    val clazzCount: String? = null,
    /** JSON object encoded as a string, including the server's aggregate 7+ bucket. */
    val statistic: String? = null,
)

@Serializable
internal data class HearthstoneDeckCardsDto(
    val manaStatistic: String? = null,
    val typeStatistic: String? = null,
    @SerialName("主牌")
    val mainDeck: Map<String, List<HearthstoneDeckCardEntryDto>> = emptyMap(),
    @SerialName("备牌")
    val sideboard: Map<String, List<HearthstoneDeckCardEntryDto>> = emptyMap(),
)

@Serializable
internal data class HearthstoneDeckRelatedResourceDto(
    val id: Long? = null,
    val did: Long? = null,
    val deckType: String? = null,
    val res: String? = null,
    val resType: String? = null,
    val title: String? = null,
    val link: String? = null,
    val created: Long? = null,
)

@Serializable(with = HearthstoneDeckCardEntrySerializer::class)
internal data class HearthstoneDeckCardEntryDto(
    val count: Int,
    val card: HearthstoneCardDto,
)

/** A deck entry is encoded as ["count", {card}]. */
internal object HearthstoneDeckCardEntrySerializer : KSerializer<HearthstoneDeckCardEntryDto> {
    override val descriptor: SerialDescriptor = JsonArray.serializer().descriptor

    override fun deserialize(decoder: Decoder): HearthstoneDeckCardEntryDto {
        val input = decoder as? JsonDecoder
            ?: throw SerializationException("Hearthstone deck entries require JSON")
        val tuple = input.decodeJsonElement() as? JsonArray
        if (tuple == null || tuple.size != 2) {
            throw SerializationException("Expected a Hearthstone deck entry with a count and card")
        }
        val count = (tuple[0] as? JsonPrimitive)?.intOrNull
            ?: throw SerializationException("Invalid Hearthstone deck card count")
        val card = input.json.decodeFromJsonElement(HearthstoneCardDto.serializer(), tuple[1])
        return HearthstoneDeckCardEntryDto(count, card)
    }

    override fun serialize(encoder: Encoder, value: HearthstoneDeckCardEntryDto) {
        val output = encoder as? JsonEncoder
            ?: throw SerializationException("Hearthstone deck entries require JSON")
        val card = output.json.encodeToJsonElement(HearthstoneCardDto.serializer(), value.card)
        output.encodeJsonElement(JsonArray(listOf(JsonPrimitive(value.count.toString()), card)))
    }
}
