package com.graveyard.feature.cards.ui.cardDetail.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.card.HearthstoneCard
import com.graveyard.feature.cards.ui.deckDetail.component.cardTypeLabel
import com.graveyard.feature.cards.ui.deckDetail.component.factionLabel
import com.graveyard.feature.cards.ui.deckDetail.component.formatDust
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.cards.generated.resources.Res
import yingdilite.feature.cards.generated.resources.cards_card_count
import yingdilite.feature.cards.generated.resources.cards_card_detail_artist
import yingdilite.feature.cards.generated.resources.cards_card_detail_attack
import yingdilite.feature.cards.generated.resources.cards_card_detail_background
import yingdilite.feature.cards.generated.resources.cards_card_detail_copy
import yingdilite.feature.cards.generated.resources.cards_card_detail_craft
import yingdilite.feature.cards.generated.resources.cards_card_detail_decompose
import yingdilite.feature.cards.generated.resources.cards_card_detail_dust
import yingdilite.feature.cards.generated.resources.cards_card_detail_effect
import yingdilite.feature.cards.generated.resources.cards_card_detail_formats
import yingdilite.feature.cards.generated.resources.cards_card_detail_golden
import yingdilite.feature.cards.generated.resources.cards_card_detail_health
import yingdilite.feature.cards.generated.resources.cards_card_detail_information
import yingdilite.feature.cards.generated.resources.cards_card_detail_mana
import yingdilite.feature.cards.generated.resources.cards_card_detail_regular
import yingdilite.feature.cards.generated.resources.cards_card_detail_related
import yingdilite.feature.cards.generated.resources.cards_card_detail_series
import yingdilite.feature.cards.generated.resources.cards_card_mana
import yingdilite.feature.cards.generated.resources.cards_card_unknown
import yingdilite.feature.cards.generated.resources.cards_deck_format_standard
import yingdilite.feature.cards.generated.resources.cards_deck_format_wild
import yingdilite.feature.cards.generated.resources.cards_rarity_basic
import yingdilite.feature.cards.generated.resources.cards_rarity_common
import yingdilite.feature.cards.generated.resources.cards_rarity_epic
import yingdilite.feature.cards.generated.resources.cards_rarity_free
import yingdilite.feature.cards.generated.resources.cards_rarity_legendary
import yingdilite.feature.cards.generated.resources.cards_rarity_rare

@Composable
internal fun HearthstoneCardContent(
    card: HearthstoneCard,
    darkTheme: Boolean,
    interactive: Boolean,
    scrollState: LazyGridState,
    onCopyName: (String) -> Unit,
    onOpenRelatedCard: (Game, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val artColor = if (darkTheme) Color(0xFF222A38) else Color(0xFFE7EDF8)
    val relatedColor = if (darkTheme) Color(0xFF222C3B) else Color(0xFFE8EFF9)
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(Modifier.widthIn(max = 960.dp).fillMaxSize()) {
            val regularFont = LocalDensity.current.fontScale < 1.3f
            val gutter = if (maxWidth >= 600.dp) 24.dp else 16.dp
            val gap = 12.dp
            val sideBySide = maxWidth >= 840.dp && regularFont
            val columns = if (regularFont && maxWidth - gutter * 2 - gap >= 360.dp * 2) 2 else 1
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = scrollState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = gutter, top = 12.dp, end = gutter, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                item(key = "card-information", span = { GridItemSpan(maxLineSpan) }) {
                    val cardName = card.displayName()
                    if (sideBySide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                            CardHeroImage(card, cardName, artColor, Modifier.weight(0.9f).height(420.dp))
                            Column(Modifier.weight(1.1f)) {
                                CardInformation(card, cardName, interactive, onCopyName)
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            CardHeroImage(card, cardName, artColor, Modifier.fillMaxWidth().height(310.dp))
                            CardInformation(card, cardName, interactive, onCopyName)
                        }
                    }
                }
                if (card.relatedCards.isNotEmpty()) {
                    item(key = "related-heading", span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SectionTitle(stringResource(Res.string.cards_card_detail_related))
                            Text(
                                pluralStringResource(Res.plurals.cards_card_count, card.relatedCards.size, card.relatedCards.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(card.relatedCards) { related ->
                        RelatedCard(
                            card = related,
                            color = relatedColor,
                            enabled = interactive && related.id > 0L && related.id != card.id,
                            onClick = { onOpenRelatedCard(Game.Hearthstone, related.id.toString()) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardHeroImage(card: HearthstoneCard, cardName: String, color: Color, modifier: Modifier) {
    Box(modifier.clip(MaterialTheme.shapes.small).background(color).padding(12.dp)) {
        CardImage(card.imageUrl, cardName, Modifier.fillMaxSize())
    }
}

@Composable
private fun CardImage(url: String?, description: String?, modifier: Modifier) {
    var failed by remember(url) { mutableStateOf(false) }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (url == null || failed) {
            Icon(
                AppIcon.Image.imageVector,
                contentDescription = description,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            AsyncImage(
                model = url,
                contentDescription = description,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                onError = { failed = true },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardInformation(
    card: HearthstoneCard,
    cardName: String,
    interactive: Boolean,
    onCopyName: (String) -> Unit,
) {
    val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
    val classification = listOf(factionLabel(card.faction), cardTypeLabel(card.type), card.race)
        .filter { it.isNotBlank() }.joinToString(" · ")
    val rarity = rarityLabel(card.rarity)
    val showEffect = card.ruleParts.isNotEmpty() || card.rule.isNotBlank()
    val formats = buildList {
        if (card.standard) add(stringResource(Res.string.cards_deck_format_standard))
        if (card.wild) add(stringResource(Res.string.cards_deck_format_wild))
    }.joinToString(" · ")
    val showDust = listOf(card.forge, card.goldForge, card.decompose, card.goldDecompose).any { it != null && it > 0 }
    val showDetails = showDust || listOf(card.description, card.seriesName, formats, card.artist).any { it.isNotBlank() }
    Column(Modifier.fillMaxWidth()) {
        if (classification.isNotEmpty() || rarity.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (classification.isNotEmpty()) {
                    Text(classification, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                if (rarity.isNotEmpty()) {
                    Text(rarity, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                cardName,
                modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            val copyName = card.name.ifBlank { card.englishName }
            if (copyName.isNotBlank()) {
                IconButton(onClick = { onCopyName(copyName) }, enabled = interactive) {
                    Icon(
                        AppIcon.ContentCopy.imageVector,
                        contentDescription = stringResource(Res.string.cards_card_detail_copy),
                        modifier = Modifier.size(20.dp),
                        tint = if (interactive) MaterialTheme.colorScheme.primary else supportingColor.copy(alpha = .38f),
                    )
                }
            }
        }
        if (card.englishName.isNotBlank() && card.englishName != cardName) {
            Text(card.englishName, style = MaterialTheme.typography.bodyMedium, color = supportingColor)
        }
        val isMinion = card.type.equals("minion", ignoreCase = true) || card.type == "随从"
        if (card.mana.isValidStat() || (isMinion && (card.attack.isValidStat() || card.health.isValidStat()))) {
            FlowRow(
                Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                card.mana?.takeIf { it >= 0 }?.let {
                    CardStat(stringResource(Res.string.cards_card_detail_mana), it, highlighted = true)
                }
                if (isMinion) {
                    card.attack?.takeIf { it >= 0 }?.let { CardStat(stringResource(Res.string.cards_card_detail_attack), it) }
                    card.health?.takeIf { it >= 0 }?.let { CardStat(stringResource(Res.string.cards_card_detail_health), it) }
                }
            }
        }
        if (showEffect) {
            CardInfoDivider()
            SectionTitle(stringResource(Res.string.cards_card_detail_effect))
            CardRule(card, Modifier.padding(top = 6.dp))
        }
        if (showDetails) {
            CardInfoDivider()
            SectionTitle(stringResource(Res.string.cards_card_detail_information))
            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CardFact(stringResource(Res.string.cards_card_detail_background), card.description)
                CardFact(stringResource(Res.string.cards_card_detail_series), card.seriesName)
                CardFact(stringResource(Res.string.cards_card_detail_formats), formats)
                CardFact(stringResource(Res.string.cards_card_detail_artist), card.artist)
                if (showDust) CardDust(card)
            }
        }
    }
}

@Composable
private fun CardInfoDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 12.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun CardStat(label: String, value: Int, highlighted: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = if (highlighted) colors.secondaryContainer else colors.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Text(
                value.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) colors.primary else colors.onSurface,
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
}

@Composable
private fun CardFact(label: String, value: String) {
    if (value.isBlank()) return
    val stackLabel = LocalDensity.current.fontScale >= 1.3f
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    if (stackLabel) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = secondary)
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, Modifier.width(72.dp), style = MaterialTheme.typography.bodySmall, color = secondary)
            Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun CardDust(card: HearthstoneCard) {
    val colors = MaterialTheme.colorScheme
    val placeholder = "—"
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        DustRow(
            stringResource(Res.string.cards_card_detail_dust),
            stringResource(Res.string.cards_card_detail_regular),
            stringResource(Res.string.cards_card_detail_golden),
            colors.onSurfaceVariant,
        )
        DustRow(
            stringResource(Res.string.cards_card_detail_craft),
            card.forge?.takeIf { it > 0 }?.let(::formatDust) ?: placeholder,
            card.goldForge?.takeIf { it > 0 }?.let(::formatDust) ?: placeholder,
            colors.onSurface,
        )
        DustRow(
            stringResource(Res.string.cards_card_detail_decompose),
            card.decompose?.takeIf { it > 0 }?.let(::formatDust) ?: placeholder,
            card.goldDecompose?.takeIf { it > 0 }?.let(::formatDust) ?: placeholder,
            colors.onSurface,
        )
    }
}

@Composable
private fun DustRow(label: String, regular: String, golden: String, color: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val style = MaterialTheme.typography.bodySmall
        Text(label, Modifier.weight(1f), style = style, color = color)
        Text(regular, Modifier.weight(1f), style = style, color = color)
        Text(golden, Modifier.weight(1f), style = style, color = Color(0xFFF5A623))
    }
}

@Composable
private fun RelatedCard(card: HearthstoneCard, color: Color, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = color,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CardImage(card.imageUrl, description = null, modifier = Modifier.size(width = 70.dp, height = 94.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(card.displayName(), style = MaterialTheme.typography.titleSmall)
                val mana = card.mana?.takeIf { it >= 0 }?.let { stringResource(Res.string.cards_card_mana, it) }.orEmpty()
                val subtitle = listOf(mana, cardTypeLabel(card.type)).filter { it.isNotBlank() }.joinToString(" · ")
                val supportingColor = MaterialTheme.colorScheme.onSurfaceVariant
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = supportingColor)
                }
                if (card.ruleParts.isNotEmpty() || card.rule.isNotBlank()) {
                    CardRule(card, modifier = Modifier.padding(top = 2.dp), color = supportingColor)
                }
            }
        }
    }
}

@Composable
private fun CardRule(
    card: HearthstoneCard,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val rule = remember(card.rule, card.ruleParts) {
        buildAnnotatedString {
            if (card.ruleParts.isEmpty()) append(card.rule)
            else card.ruleParts.forEach { part ->
                if (part.bold) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part.text) }
                else append(part.text)
            }
        }
    }
    Text(rule, modifier, style = MaterialTheme.typography.bodyMedium, color = color)
}

@Composable
private fun HearthstoneCard.displayName(): String =
    name.ifBlank { englishName }.ifBlank { stringResource(Res.string.cards_card_unknown) }

private fun Int?.isValidStat() = this != null && this >= 0

@Composable
private fun rarityLabel(rarity: String): String = when (rarity.lowercase()) {
    "无", "none" -> ""
    "免费", "free" -> stringResource(Res.string.cards_rarity_free)
    "基本", "basic" -> stringResource(Res.string.cards_rarity_basic)
    "普通", "common" -> stringResource(Res.string.cards_rarity_common)
    "稀有", "rare" -> stringResource(Res.string.cards_rarity_rare)
    "史诗", "epic" -> stringResource(Res.string.cards_rarity_epic)
    "传说", "legendary" -> stringResource(Res.string.cards_rarity_legendary)
    else -> rarity
}
