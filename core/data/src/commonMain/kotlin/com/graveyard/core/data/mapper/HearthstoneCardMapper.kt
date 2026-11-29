package com.graveyard.core.data.mapper

import com.fleeksoft.ksoup.Ksoup
import com.graveyard.core.data.network.model.HearthstoneCardDto
import com.graveyard.core.model.card.HearthstoneCard

private const val CARD_LINE_BREAK = "__YINGDI_CARD_LINE_BREAK__"
private val cardBreakTag = Regex("(?i)<br\\s*/?>|</(?:p|div)\\s*>")

internal fun HearthstoneCardDto.toHearthstoneCard(): HearthstoneCard = HearthstoneCard(
    id = id,
    name = cname.orEmpty().trim(),
    englishName = ename.orEmpty().trim(),
    imageUrl = img.toHearthstoneImageUrl(),
    mana = mana,
    attack = attack,
    health = hp,
    type = clazz.orEmpty().trim(),
    race = race.orEmpty().trim(),
    rarity = rarity.orEmpty().trim(),
    rule = Ksoup.parse(rule.orEmpty().replace(cardBreakTag, CARD_LINE_BREAK))
        .text().replace(CARD_LINE_BREAK, "\n").trim(),
    seriesName = seriesName.orEmpty().trim(),
)

internal fun String?.toHearthstoneImageUrl(): String? = this?.trim()?.takeIf {
    it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
}
