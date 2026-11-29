package com.graveyard.core.data.mapper

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Node
import com.fleeksoft.ksoup.nodes.TextNode
import com.graveyard.core.data.network.model.HearthstoneCardDto
import com.graveyard.core.model.card.HearthstoneCard
import com.graveyard.core.model.card.HearthstoneCardRulePart

private const val CARD_LINE_BREAK = "__YINGDI_CARD_LINE_BREAK__"
private val cardBreakTag = Regex("(?i)<br\\s*/?>|</(?:p|div)\\s*>")

internal fun HearthstoneCardDto.toHearthstoneCard(includeRuleFormatting: Boolean = false): HearthstoneCard = HearthstoneCard(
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
    faction = faction.orEmpty().trim(),
    description = description.orEmpty().trim(),
    artist = artist.orEmpty().trim(),
    standard = standard == 1,
    wild = wild == 1,
    forge = forge,
    goldForge = goldForge,
    decompose = decompose,
    goldDecompose = goldDecompose,
    ruleParts = if (includeRuleFormatting) rule.orEmpty().toRuleParts() else emptyList(),
)

private fun String.toRuleParts(): List<HearthstoneCardRulePart> {
    if (isBlank()) return emptyList()
    val parts = mutableListOf<HearthstoneCardRulePart>()

    fun appendBreak() {
        if (parts.lastOrNull()?.text?.trimEnd(' ', '\t')?.endsWith('\n') == false) {
            parts += HearthstoneCardRulePart("\n", bold = false)
        }
    }

    fun visit(node: Node, bold: Boolean) {
        when (node.nodeName()) {
            "br" -> parts += HearthstoneCardRulePart("\n", bold = false)
            "script", "style" -> Unit
            "p", "div" -> {
                appendBreak()
                node.childNodes().forEach { visit(it, bold) }
                appendBreak()
            }
            "b", "strong" -> node.childNodes().forEach { visit(it, bold = true) }
            else -> if (node is TextNode) {
                val text = node.getWholeText().replace("\r\n", "\n").replace('\r', '\n')
                parts += HearthstoneCardRulePart(text, bold)
            } else {
                node.childNodes().forEach { visit(it, bold) }
            }
        }
    }

    visit(Ksoup.parse(this).body(), bold = false)
    val first = parts.indexOfFirst { it.text.isNotBlank() }
    if (first < 0) return emptyList()
    val last = parts.indexOfLast { it.text.isNotBlank() }
    return parts.subList(first, last + 1).mapIndexed { index, part ->
        var text = part.text
        if (index == 0) text = text.trimStart()
        if (index == last - first) text = text.trimEnd()
        part.copy(text = text)
    }
}

internal fun String?.toHearthstoneImageUrl(): String? = this?.trim()?.takeIf {
    it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
}
