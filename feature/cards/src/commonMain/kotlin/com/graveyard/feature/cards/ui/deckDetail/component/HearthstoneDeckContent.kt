package com.graveyard.feature.cards.ui.deckDetail.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.graveyard.core.model.card.HearthstoneDeckCard
import com.graveyard.core.model.card.HearthstoneDeckDetail
import com.graveyard.core.model.card.HearthstoneDeckRunes
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.cards.generated.resources.Res
import yingdilite.feature.cards.generated.resources.cards_class_death_knight
import yingdilite.feature.cards.generated.resources.cards_class_demon_hunter
import yingdilite.feature.cards.generated.resources.cards_class_druid
import yingdilite.feature.cards.generated.resources.cards_class_hunter
import yingdilite.feature.cards.generated.resources.cards_class_mage
import yingdilite.feature.cards.generated.resources.cards_class_neutral
import yingdilite.feature.cards.generated.resources.cards_class_paladin
import yingdilite.feature.cards.generated.resources.cards_class_priest
import yingdilite.feature.cards.generated.resources.cards_class_rogue
import yingdilite.feature.cards.generated.resources.cards_class_shaman
import yingdilite.feature.cards.generated.resources.cards_class_warlock
import yingdilite.feature.cards.generated.resources.cards_class_warrior
import yingdilite.feature.cards.generated.resources.cards_deck_cost
import yingdilite.feature.cards.generated.resources.cards_deck_dust
import yingdilite.feature.cards.generated.resources.cards_deck_format_standard
import yingdilite.feature.cards.generated.resources.cards_deck_format_twist
import yingdilite.feature.cards.generated.resources.cards_deck_format_wild
import yingdilite.feature.cards.generated.resources.cards_deck_golden_cost
import yingdilite.feature.cards.generated.resources.cards_deck_id
import yingdilite.feature.cards.generated.resources.cards_deck_name_fallback
import yingdilite.feature.cards.generated.resources.cards_deck_player
import yingdilite.feature.cards.generated.resources.cards_rune_blood
import yingdilite.feature.cards.generated.resources.cards_rune_frost
import yingdilite.feature.cards.generated.resources.cards_rune_separator
import yingdilite.feature.cards.generated.resources.cards_rune_unholy

@Composable
internal fun HearthstoneDeckContent(
    detail: HearthstoneDeckDetail,
    interactive: Boolean,
    onCardClick: (HearthstoneDeckCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
            val expanded = maxWidth >= 840.dp
            val medium = maxWidth >= 600.dp
            val gutter = if (medium) 24.dp else 16.dp
            val contentWidth = maxWidth - gutter * 2
            val cardWidth = if (expanded) (contentWidth - 24.dp) * (2f / 3f) else contentWidth
            val twoColumns = cardWidth >= 304.dp && LocalDensity.current.fontScale < 1.3f

            Column(
                Modifier.fillMaxWidth().padding(horizontal = gutter, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DeckHero(detail)
                if (expanded) {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        DeckCards(detail.mainDeck, twoColumns, interactive, onCardClick, Modifier.weight(2f))
                        DeckCharts(detail, sideBySide = false, modifier = Modifier.weight(1f))
                    }
                } else {
                    DeckCards(detail.mainDeck, twoColumns, interactive, onCardClick, Modifier.fillMaxWidth())
                    DeckCharts(
                        detail,
                        sideBySide = medium && LocalDensity.current.fontScale < 1.3f,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeckHero(detail: HearthstoneDeckDetail) {
    val backdrop = Color(0xFF101B2C)
    val imageUrl = detail.faction.takeIf { it.isNotEmpty() && it.all { char -> char in 'A'..'Z' || char in 'a'..'z' } }
        ?.let { "https://pic.iyingdi.com/yingdiWeb/images/tools/decks/hearthstone/faction/back/$it.jpg" }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = backdrop,
        contentColor = Color(0xFFF7F9FF),
    ) {
        BoxWithConstraints {
            if (imageUrl != null) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.CenterEnd,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    Modifier.matchParentSize().background(
                        Brush.horizontalGradient(
                            0f to backdrop.copy(alpha = .72f),
                            .32f to backdrop.copy(alpha = .56f),
                            .60f to backdrop.copy(alpha = .16f),
                            .78f to backdrop.copy(alpha = 0f),
                            1f to backdrop.copy(alpha = 0f),
                        ),
                    ),
                )
            }
            Column(
                Modifier.fillMaxWidth().padding(
                    horizontal = if (maxWidth >= 600.dp) 20.dp else 14.dp,
                    vertical = 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (detail.format.isNotBlank()) {
                        HeroLabel(formatLabel(detail.format), Color(0xFFD9E8FF), Color(0xFF142C50))
                    }
                    if (detail.faction.isNotBlank()) {
                        HeroLabel(factionLabel(detail.faction), Color(0xFF233D5C), Color(0xFFF1F6FF))
                    }
                    DeckRunes(detail.runes, gemSize = 11)
                }
                Text(
                    detail.name.ifBlank { stringResource(Res.string.cards_deck_name_fallback, detail.id) },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (detail.player.isNotBlank()) {
                    Text(
                        stringResource(Res.string.cards_deck_player, detail.player),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFDCE8FC),
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    detail.price?.let {
                        DeckMetadata(
                            stringResource(Res.string.cards_deck_cost),
                            stringResource(Res.string.cards_deck_dust, formatDust(it)),
                        )
                    }
                    detail.goldPrice?.let {
                        DeckMetadata(
                            stringResource(Res.string.cards_deck_golden_cost),
                            stringResource(Res.string.cards_deck_dust, formatDust(it)),
                            Color(0xFFFFDA95),
                        )
                    }
                    DeckMetadata(stringResource(Res.string.cards_deck_id), detail.id.toString())
                }
                if (detail.remark.isNotBlank()) {
                    Text(detail.remark, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFDCE8FC))
                }
            }
        }
    }
}

@Composable
private fun HeroLabel(text: String, background: Color, foreground: Color) {
    Surface(shape = RoundedCornerShape(8.dp), color = background, contentColor = foreground) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun DeckMetadata(label: String, value: String, color: Color = Color(0xFFF7F9FF)) {
    Column {
        Text(label, color = Color(0xFFD0DEF1), style = MaterialTheme.typography.labelSmall)
        Text(value, color = color, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
internal fun DeckRunes(runes: HearthstoneDeckRunes, gemSize: Int = 8) {
    val groups = listOf(
        Triple(runes.blood, Color(0xFFED6682), Res.plurals.cards_rune_blood),
        Triple(runes.frost, Color(0xFF75C7F6), Res.plurals.cards_rune_frost),
        Triple(runes.unholy, Color(0xFF6EC398), Res.plurals.cards_rune_unholy),
    ).filter { it.first > 0 }
    if (groups.isEmpty()) return
    val separator = stringResource(Res.string.cards_rune_separator) + " "
    val labels = groups.map { (count, _, description) -> pluralStringResource(description, count, count) }
    Row(
        modifier = Modifier.semantics { contentDescription = labels.joinToString(separator) },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for ((count, color) in groups) {
            repeat(count) {
                Canvas(Modifier.size(gemSize.dp)) {
                    val centerX = size.width / 2
                    val centerY = size.height / 2
                    val gem = Path().apply {
                        moveTo(centerX, 0f)
                        lineTo(size.width, centerY)
                        lineTo(centerX, size.height)
                        lineTo(0f, centerY)
                        close()
                    }
                    drawPath(gem, color)
                    drawLine(Color.White.copy(alpha = .5f), Offset(0f, centerY), Offset(centerX, 0f))
                }
            }
        }
    }
}

internal fun formatDust(value: Int): String = value.toString().reversed().chunked(3).joinToString(",").reversed()

@Composable
private fun formatLabel(format: String): String = when (format.lowercase()) {
    "标准", "标准模式", "standard" -> stringResource(Res.string.cards_deck_format_standard)
    "狂野", "狂野模式", "wild" -> stringResource(Res.string.cards_deck_format_wild)
    "幻变", "幻变模式", "twist" -> stringResource(Res.string.cards_deck_format_twist)
    else -> format
}

@Composable
internal fun factionLabel(faction: String): String = when (faction.lowercase()) {
    "deathknight" -> stringResource(Res.string.cards_class_death_knight)
    "demonhunter" -> stringResource(Res.string.cards_class_demon_hunter)
    "druid" -> stringResource(Res.string.cards_class_druid)
    "hunter" -> stringResource(Res.string.cards_class_hunter)
    "mage" -> stringResource(Res.string.cards_class_mage)
    "paladin" -> stringResource(Res.string.cards_class_paladin)
    "priest" -> stringResource(Res.string.cards_class_priest)
    "rogue" -> stringResource(Res.string.cards_class_rogue)
    "shaman" -> stringResource(Res.string.cards_class_shaman)
    "warlock" -> stringResource(Res.string.cards_class_warlock)
    "warrior" -> stringResource(Res.string.cards_class_warrior)
    "neutral" -> stringResource(Res.string.cards_class_neutral)
    else -> faction
}
