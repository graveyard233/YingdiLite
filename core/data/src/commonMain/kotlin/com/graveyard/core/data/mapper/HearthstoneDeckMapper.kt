package com.graveyard.core.data.mapper

import com.graveyard.core.data.network.model.HearthstoneDeckCardsDto
import com.graveyard.core.data.network.model.HearthstoneDeckDto
import com.graveyard.core.data.network.model.HearthstoneRuneCostDto
import com.graveyard.core.model.card.HearthstoneDeckCard
import com.graveyard.core.model.card.HearthstoneDeckDetail
import com.graveyard.core.model.card.HearthstoneDeckRunes
import com.graveyard.core.model.card.HearthstoneDeckVote
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

internal fun HearthstoneDeckDto.toHearthstoneDeckDetail(
    cards: HearthstoneDeckCardsDto,
    likeOrHate: Int,
): HearthstoneDeckDetail {
    val mainDeck = cards.mainDeck.values.flatten().mapNotNull { entry ->
        if (entry.count <= 0) return@mapNotNull null
        HearthstoneDeckCard(
            count = entry.count,
            card = entry.card.toHearthstoneCard(),
            thumbnailUrl = entry.card.thumbnail.toHearthstoneImageUrl(),
            runes = entry.card.runeCost.toDeckRunes(),
        )
    }.sortedBy { it.card.mana?.takeIf { mana -> mana >= 0 } ?: Int.MAX_VALUE }

    return HearthstoneDeckDetail(
        id = id,
        name = name.orEmpty().trim(),
        player = player.orEmpty().trim(),
        faction = faction.orEmpty().trim(),
        format = format.orEmpty().trim(),
        runes = runeCost.toDeckRunes(),
        price = price?.takeIf { it >= 0 },
        goldPrice = goldPrice?.takeIf { it >= 0 },
        remark = remark.orEmpty().trim(),
        code = code?.trim()?.takeIf { it.isNotEmpty() },
        mainDeck = mainDeck,
        manaCurve = statistic.toManaCurve() ?: mainDeck.countByMana(),
        cardTypes = clazzCount.toCardTypes() ?: mainDeck.countByType(),
        likes = (likes ?: 0).coerceAtLeast(0),
        dislikes = (hates ?: 0).coerceAtLeast(0),
        vote = when (likeOrHate) {
            1 -> HearthstoneDeckVote.Like
            2 -> HearthstoneDeckVote.Dislike
            else -> HearthstoneDeckVote.None
        },
    )
}

private fun HearthstoneRuneCostDto?.toDeckRunes() = HearthstoneDeckRunes(
    blood = (this?.blood ?: 0).coerceIn(0, 3),
    frost = (this?.frost ?: 0).coerceIn(0, 3),
    unholy = (this?.unholy ?: 0).coerceIn(0, 3),
)

private fun String?.parseCounts(): Map<String, Int>? {
    if (isNullOrBlank()) return null
    val counts = try {
        Json.parseToJsonElement(this) as? JsonObject
    } catch (_: SerializationException) {
        return null
    } ?: return null
    if (counts.isEmpty()) return null
    return counts.mapValues { (_, value) ->
        (value as? JsonPrimitive)?.intOrNull?.takeIf { it >= 0 } ?: return null
    }
}

private fun String?.toManaCurve(): List<Int>? {
    val counts = parseCounts() ?: return null
    if (counts.keys.any { it != "7+" && (it.toIntOrNull() ?: -1) < 0 }) return null
    val highMana = counts["7+"] ?: counts.entries.sumOf { (key, value) ->
        if ((key.toIntOrNull() ?: 0) >= 7) value else 0
    }
    return List(7) { counts[it.toString()] ?: 0 } + highMana
}

private fun List<HearthstoneDeckCard>.countByMana(): List<Int> {
    val counts = IntArray(8)
    for ((count, card) in this) {
        val mana = card.mana ?: continue
        if (mana >= 0) counts[mana.coerceAtMost(7)] += count
    }
    return counts.toList()
}

private fun String?.toCardTypes(): Map<String, Int>? {
    val counts = parseCounts() ?: return null
    return buildMap {
        for ((type, count) in counts) {
            val label = type.trim().ifBlank { "其他" }
            if (count > 0) put(label, (get(label) ?: 0) + count)
        }
    }
}

private fun List<HearthstoneDeckCard>.countByType(): Map<String, Int> = buildMap {
    for ((count, card) in this@countByType) {
        val type = card.type.ifBlank { "其他" }
        put(type, (get(type) ?: 0) + count)
    }
}
