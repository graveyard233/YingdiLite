package com.graveyard.feature.cards.ui.deckDetail.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.graveyard.core.model.card.HearthstoneDeckCard
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.cards.generated.resources.Res
import yingdilite.feature.cards.generated.resources.cards_card_count
import yingdilite.feature.cards.generated.resources.cards_card_mana
import yingdilite.feature.cards.generated.resources.cards_card_mana_unknown
import yingdilite.feature.cards.generated.resources.cards_card_open_details
import yingdilite.feature.cards.generated.resources.cards_card_unknown
import yingdilite.feature.cards.generated.resources.cards_deck_empty
import yingdilite.feature.cards.generated.resources.cards_rarity_basic
import yingdilite.feature.cards.generated.resources.cards_rarity_common
import yingdilite.feature.cards.generated.resources.cards_rarity_epic
import yingdilite.feature.cards.generated.resources.cards_rarity_free
import yingdilite.feature.cards.generated.resources.cards_rarity_legendary
import yingdilite.feature.cards.generated.resources.cards_rarity_rare
import yingdilite.feature.cards.generated.resources.hs_mana_0
import yingdilite.feature.cards.generated.resources.hs_mana_1
import yingdilite.feature.cards.generated.resources.hs_mana_2
import yingdilite.feature.cards.generated.resources.hs_mana_3
import yingdilite.feature.cards.generated.resources.hs_mana_4
import yingdilite.feature.cards.generated.resources.hs_mana_5
import yingdilite.feature.cards.generated.resources.hs_mana_6
import yingdilite.feature.cards.generated.resources.hs_mana_7
import yingdilite.feature.cards.generated.resources.hs_mana_8
import yingdilite.feature.cards.generated.resources.hs_mana_9
import yingdilite.feature.cards.generated.resources.hs_mana_10

private val cardBackground = Color(0xFF272B31)
private val cardForeground = Color(0xFFF7F8FB)
private const val manaIconBaseUrl = "https://pic.iyingdi.com/static/images/tools/cards/hearthstone/mana"

@Composable
internal fun DeckCards(
    cards: List<HearthstoneDeckCard>,
    twoColumns: Boolean,
    interactive: Boolean,
    onSelect: (HearthstoneDeckCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (cards.isEmpty()) {
        Box(modifier.heightIn(min = 96.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(Res.string.cards_deck_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    if (twoColumns && cards.size > 1) {
        val leftSize = (cards.size + 1) / 2
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DeckCardColumn(cards.subList(0, leftSize), interactive, onSelect, Modifier.weight(1f))
            DeckCardColumn(cards.subList(leftSize, cards.size), interactive, onSelect, Modifier.weight(1f))
        }
    } else {
        DeckCardColumn(cards, interactive, onSelect, modifier)
    }
}

@Composable
private fun DeckCardColumn(
    cards: List<HearthstoneDeckCard>,
    interactive: Boolean,
    onSelect: (HearthstoneDeckCard) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier.semantics { isTraversalGroup = true },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (entry in cards) {
            DeckCardRow(entry, interactive, onClick = { onSelect(entry) })
        }
    }
}

@Composable
private fun DeckCardRow(entry: HearthstoneDeckCard, interactive: Boolean, onClick: () -> Unit) {
    val card = entry.card
    val name = if (Locale.current.language == "zh") {
        card.name.ifBlank { card.englishName }
    } else {
        card.englishName.ifBlank { card.name }
    }.ifBlank { stringResource(Res.string.cards_card_unknown) }
    val mana = card.mana?.takeIf { it >= 0 }
    val rarity = when (card.rarity.lowercase()) {
        "免费", "free" -> Res.string.cards_rarity_free
        "基本", "basic" -> Res.string.cards_rarity_basic
        "普通", "common" -> Res.string.cards_rarity_common
        "稀有", "rare" -> Res.string.cards_rarity_rare
        "史诗", "epic" -> Res.string.cards_rarity_epic
        "传说", "legendary" -> Res.string.cards_rarity_legendary
        else -> null
    }
    val rarityLabel = rarity?.let { stringResource(it) } ?: card.rarity
    val singleLegendary = rarity == Res.string.cards_rarity_legendary && entry.count == 1
    val nameColor = when (rarity) {
        Res.string.cards_rarity_rare -> Color(0xFF9CC8FF)
        Res.string.cards_rarity_epic -> Color(0xFFE3B4FF)
        Res.string.cards_rarity_legendary -> Color(0xFFF5A623)
        else -> cardForeground
    }
    val openDetailsLabel = stringResource(Res.string.cards_card_open_details)
    val countLabel = pluralStringResource(Res.plurals.cards_card_count, entry.count, entry.count)
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(cardBackground)
            .semantics { if (rarityLabel.isNotBlank()) stateDescription = rarityLabel }
            .clickable(enabled = interactive, role = Role.Button, onClickLabel = openDetailsLabel, onClick = onClick),
    ) {
        val compact = maxWidth < 180.dp
        val quantityWidth = if (compact) 22.dp else 26.dp
        val artWidth = (maxWidth * .62f).coerceIn(84.dp, 190.dp)
        entry.thumbnailUrl?.let { url ->
            CardStripArtwork(url, (maxWidth - artWidth).coerceAtLeast(0.dp), quantityWidth)
        }
        Canvas(Modifier.matchParentSize()) {
            val width = quantityWidth.toPx().coerceAtMost(size.width)
            val start = if (layoutDirection == LayoutDirection.Ltr) size.width - width else 0f
            drawRect(Color(0xA8101318), topLeft = Offset(start, 0f), size = Size(width, size.height))
        }
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ManaGem(mana, Modifier.padding(start = 6.dp).size(if (compact) 28.dp else 32.dp))
            Column(
                modifier = Modifier.weight(1f).padding(horizontal = if (compact) 4.dp else 8.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    name,
                    color = nameColor,
                    style = MaterialTheme.typography.labelLarge.copy(
                        shadow = Shadow(Color.Black, offset = Offset(0f, 1f), blurRadius = 3f),
                    ),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                DeckRunes(entry.runes)
            }
            Box(
                modifier = Modifier.width(quantityWidth)
                    .clearAndSetSemantics { contentDescription = countLabel },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (singleLegendary) "★" else entry.count.toString(),
                    color = if (singleLegendary) nameColor else cardForeground,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun BoxScope.CardStripArtwork(url: String, startPadding: Dp, quantityWidth: Dp) {
    // Both passes use the same crop. Clip the blurred pass after drawing so it
    // can sample the artwork immediately to the left of the quantity area.
    Box(Modifier.matchParentSize()) {
        val crop = Modifier.matchParentSize().padding(start = startPadding)
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.CenterEnd,
            modifier = crop,
        )
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.CenterEnd,
            modifier = crop.drawWithContent {
                val width = quantityWidth.toPx().coerceAtMost(size.width)
                val start = if (layoutDirection == LayoutDirection.Ltr) size.width - width else 0f
                clipRect(left = start, right = start + width) {
                    this@drawWithContent.drawContent()
                }
            }.blur(6.dp),
        )
        Canvas(crop) {
            val fromLeft = layoutDirection == LayoutDirection.Ltr
            drawRect(
                brush = Brush.horizontalGradient(
                    0f to cardBackground,
                    .15f to cardBackground.copy(alpha = .96f),
                    .35f to cardBackground.copy(alpha = .75f),
                    .55f to cardBackground.copy(alpha = .42f),
                    .75f to cardBackground.copy(alpha = .13f),
                    1f to cardBackground.copy(alpha = 0f),
                    startX = if (fromLeft) 0f else size.width,
                    endX = size.width * (if (fromLeft) .48f else .52f),
                ),
            )
        }
    }
}

@Composable
private fun ManaGem(mana: Int?, modifier: Modifier) {
    var imageFailed by remember(mana) { mutableStateOf(false) }
    val label = if (mana == null) {
        stringResource(Res.string.cards_card_mana_unknown)
    } else {
        stringResource(Res.string.cards_card_mana, mana)
    }
    // 0-10 费优先使用内置图片，避免首帧等待网络；其余值走远程兜底。
    val localIcon = mana?.let(::manaDrawable)
    Box(modifier.semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        when {
            localIcon != null -> Image(
                painter = painterResource(localIcon),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
            )
            mana != null && !imageFailed -> AsyncImage(
                model = "$manaIconBaseUrl/HS$mana.png",
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                onError = { imageFailed = true },
            )
            else -> Box(Modifier.matchParentSize().background(Color(0xFFD9E8FF), CircleShape), contentAlignment = Alignment.Center) {
                Text(
                    text = mana?.toString() ?: "–",
                    modifier = Modifier.clearAndSetSemantics {},
                    color = Color(0xFF183B67),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private fun manaDrawable(mana: Int): DrawableResource? = when (mana) {
    0 -> Res.drawable.hs_mana_0
    1 -> Res.drawable.hs_mana_1
    2 -> Res.drawable.hs_mana_2
    3 -> Res.drawable.hs_mana_3
    4 -> Res.drawable.hs_mana_4
    5 -> Res.drawable.hs_mana_5
    6 -> Res.drawable.hs_mana_6
    7 -> Res.drawable.hs_mana_7
    8 -> Res.drawable.hs_mana_8
    9 -> Res.drawable.hs_mana_9
    10 -> Res.drawable.hs_mana_10
    else -> null
}
