package com.graveyard.feature.cards.ui.deckDetail.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.graveyard.core.model.card.HearthstoneDeckDetail
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.cards.generated.resources.Res
import yingdilite.feature.cards.generated.resources.cards_card_count
import yingdilite.feature.cards.generated.resources.cards_card_mana
import yingdilite.feature.cards.generated.resources.cards_deck_card_types
import yingdilite.feature.cards.generated.resources.cards_deck_card_types_empty
import yingdilite.feature.cards.generated.resources.cards_deck_mana_curve
import yingdilite.feature.cards.generated.resources.cards_deck_mana_high
import yingdilite.feature.cards.generated.resources.cards_deck_mana_summary
import yingdilite.feature.cards.generated.resources.cards_type_hero
import yingdilite.feature.cards.generated.resources.cards_type_location
import yingdilite.feature.cards.generated.resources.cards_type_minion
import yingdilite.feature.cards.generated.resources.cards_type_other
import yingdilite.feature.cards.generated.resources.cards_type_spell
import yingdilite.feature.cards.generated.resources.cards_type_weapon

@Composable
internal fun DeckCharts(
    detail: HearthstoneDeckDetail,
    sideBySide: Boolean,
    modifier: Modifier,
) {
    if (sideBySide) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ManaCurve(detail.manaCurve, Modifier.weight(1f))
            CardTypes(detail.cardTypes, Modifier.weight(1f))
        }
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ManaCurve(detail.manaCurve, Modifier.fillMaxWidth())
            CardTypes(detail.cardTypes, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ManaCurve(curve: List<Int>, modifier: Modifier) {
    val palette = MaterialTheme.colorScheme
    val maxCount = curve.maxOrNull()?.coerceAtLeast(1) ?: 1
    OutlinedCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChartTitle(stringResource(Res.string.cards_deck_mana_curve))
            Box {
                Canvas(
                    Modifier.matchParentSize().padding(bottom = 22.dp),
                ) {
                    for (line in 0..3) {
                        val y = size.height - 1.dp.toPx() - line * 24.dp.toPx()
                        drawLine(palette.outlineVariant.copy(alpha = .45f), Offset(0f, y), Offset(size.width, y))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    curve.forEachIndexed { index, count ->
                        val label = if (index == 7) "7+" else index.toString()
                        val manaLabel = if (index == 7) {
                            stringResource(Res.string.cards_deck_mana_high)
                        } else {
                            stringResource(Res.string.cards_card_mana, index)
                        }
                        val countLabel = pluralStringResource(Res.plurals.cards_card_count, count, count)
                        val accessibleLabel = stringResource(Res.string.cards_deck_mana_summary, manaLabel, countLabel)
                        Column(
                            modifier = Modifier.weight(1f).clearAndSetSemantics {
                                contentDescription = accessibleLabel
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(Modifier.fillMaxWidth().height(108.dp), contentAlignment = Alignment.BottomCenter) {
                                val barHeight = if (count == 0) 2.dp else 72.dp * (count.toFloat() / maxCount)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        count.toString(),
                                        color = if (count == 0) palette.onSurfaceVariant else palette.primary,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                    Box(
                                        Modifier.widthIn(max = 28.dp).fillMaxWidth(.78f).height(barHeight).background(
                                            color = when (count) {
                                                0 -> palette.outlineVariant
                                                maxCount -> palette.primary
                                                else -> palette.primary.copy(alpha = .55f)
                                            },
                                            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                                        ),
                                    )
                                }
                            }
                            Text(
                                label,
                                Modifier.padding(top = 4.dp),
                                color = palette.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardTypes(types: Map<String, Int>, modifier: Modifier) {
    val palette = MaterialTheme.colorScheme
    val colors = listOf(palette.primary, palette.tertiary, palette.secondary, Color(0xFFAD8063), Color(0xFF8F7CAD))
    val entries = types.entries.sortedByDescending { it.value }
    val total = entries.sumOf { it.value }
    OutlinedCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ChartTitle(stringResource(Res.string.cards_deck_card_types))
            if (total <= 0) {
                Text(
                    stringResource(Res.string.cards_deck_card_types_empty),
                    color = palette.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(78.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.matchParentSize()) {
                            val line = 15.dp.toPx()
                            val diameter = size.minDimension - line
                            var start = -90f
                            entries.forEachIndexed { index, (_, count) ->
                                val sweep = 360f * count / total
                                drawArc(
                                    color = colors[index % colors.size],
                                    startAngle = start,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = Offset(line / 2, line / 2),
                                    size = Size(diameter, diameter),
                                    style = Stroke(width = line),
                                )
                                start += sweep
                            }
                        }
                        Text(total.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        entries.forEachIndexed { index, (type, count) ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(8.dp).background(colors[index % colors.size], CircleShape))
                                Text(cardTypeLabel(type), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                Text(
                                    pluralStringResource(Res.plurals.cards_card_count, count, count),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun cardTypeLabel(type: String): String = when (type.lowercase()) {
    "随从", "minion" -> stringResource(Res.string.cards_type_minion)
    "法术", "spell" -> stringResource(Res.string.cards_type_spell)
    "武器", "weapon" -> stringResource(Res.string.cards_type_weapon)
    "英雄", "英雄牌", "hero" -> stringResource(Res.string.cards_type_hero)
    "地标", "location" -> stringResource(Res.string.cards_type_location)
    "其他", "other" -> stringResource(Res.string.cards_type_other)
    else -> type
}

@Composable
private fun ChartTitle(title: String) {
    Text(
        title,
        Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
    )
}
