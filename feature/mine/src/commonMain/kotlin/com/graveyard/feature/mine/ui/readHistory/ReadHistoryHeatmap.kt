package com.graveyard.feature.mine.ui.readHistory

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.graveyard.core.designsystem.icons.AppIcon
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.mine.generated.resources.Res
import yingdilite.feature.mine.generated.resources.mine_history_heatmap_collapse
import yingdilite.feature.mine.generated.resources.mine_history_heatmap_day
import yingdilite.feature.mine.generated.resources.mine_history_heatmap_expand
import yingdilite.feature.mine.generated.resources.mine_history_heatmap_less
import yingdilite.feature.mine.generated.resources.mine_history_heatmap_more
import yingdilite.feature.mine.generated.resources.mine_history_recent

private const val MinimumDateContrast = 4.5f
private val HeatmapTintWeights = listOf(0.18f, 0.36f, 0.58f)
private val HeatmapSideTextHeight = 72.dp

internal enum class ReadHistoryHeatmapLayout(
    val dayHeight: Dp,
    val gap: Dp,
    val headerTopPadding: Dp,
    val headerBottomPadding: Dp,
    val bottomPadding: Dp,
    val legendTopPadding: Dp,
) {
    Standard(40.dp, 6.dp, 16.dp, 12.dp, 16.dp, 4.dp),
    Compact(32.dp, 3.dp, 10.dp, 6.dp, 8.dp, 2.dp);

    fun requiredSideHeight(weekCount: Int, fontScale: Float): Dp {
        val paddingHeight = headerTopPadding + headerBottomPadding + bottomPadding + legendTopPadding
        val rowsHeight = dayHeight * weekCount
        val gapsHeight = gap * (weekCount + 1)
        val textHeight = HeatmapSideTextHeight * fontScale.coerceAtLeast(1f)
        return paddingHeight + rowsHeight + gapsHeight + textHeight
    }
}

@Composable
internal fun ReadHistoryHeatmap(
    dates: List<ReadHistoryDate>,
    counts: Map<Long, Int>,
    selectedDay: Long,
    expanded: Boolean,
    interactive: Boolean,
    onToggle: (() -> Unit)?,
    onSelectDay: (Long) -> Unit,
    modifier: Modifier = Modifier,
    layout: ReadHistoryHeatmapLayout = ReadHistoryHeatmapLayout.Standard,
) {
    val colors = MaterialTheme.colorScheme
    val palette = remember(colors) { colors.readHistoryPalette() }
    val title = stringResource(Res.string.mine_history_recent)
    val dateRange = "${dates.first().day} – ${dates.last().day}"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column {
            if (onToggle == null) {
                Column(
                    Modifier.padding(
                        start = 14.dp,
                        top = layout.headerTopPadding,
                        end = 14.dp,
                        bottom = layout.headerBottomPadding,
                    ),
                ) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    Text(dateRange, color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                }
                HeatmapCalendar(
                    dates = dates,
                    counts = counts,
                    selectedDay = selectedDay,
                    palette = palette,
                    interactive = interactive,
                    onSelectDay = onSelectDay,
                    layout = layout,
                )
                return@Column
            }

            val recentDates = remember(dates) { dates.takeLast(7) }
            val arrowRotation by animateFloatAsState(
                targetValue = if (expanded) 180f else 0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
                label = "Read history heatmap arrow",
            )
            val toggleLabel = stringResource(
                if (expanded) Res.string.mine_history_heatmap_collapse else Res.string.mine_history_heatmap_expand,
            )
            Row(
                modifier = Modifier.fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(start = 14.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(Modifier.weight(2f), contentAlignment = Alignment.CenterEnd) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !expanded,
                        modifier = Modifier.widthIn(max = 252.dp).fillMaxWidth(),
                        enter = fadeIn(tween(180, delayMillis = 65)),
                        exit = fadeOut(tween(100)),
                    ) {
                        HeatmapWeek(
                            recentDates, counts, selectedDay, palette, interactive && !expanded, onSelectDay,
                            layout = ReadHistoryHeatmapLayout.Compact,
                            preview = true,
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = expanded,
                        enter = fadeIn(tween(180, delayMillis = 55)),
                        exit = fadeOut(tween(100)),
                    ) {
                        Text(
                            text = dateRange,
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onToggle,
                    enabled = interactive,
                    modifier = Modifier.padding(start = 8.dp).size(48.dp),
                ) {
                    Icon(
                        imageVector = AppIcon.ExpandMore.imageVector,
                        contentDescription = toggleLabel,
                        modifier = Modifier.size(20.dp).rotate(arrowRotation),
                        tint = colors.primary,
                    )
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow), expandFrom = Alignment.Top) +
                    fadeIn(tween(200, delayMillis = 45)),
                exit = shrinkVertically(tween(220), shrinkTowards = Alignment.Top) + fadeOut(tween(135)),
            ) {
                HeatmapCalendar(dates, counts, selectedDay, palette, interactive && expanded, onSelectDay)
            }
        }
    }
}

private fun ColorScheme.readHistoryPalette(): List<Pair<Color, Color>> {
    val card = surfaceContainerLowest
    val dateText = readableDateText(onSurface, card)
    val maximumWeight = HeatmapTintWeights.last()
    fun tinted(weight: Float): Color = surfaceTint.copy(alpha = weight).compositeOver(card)

    val readableWeight = if (contrastRatio(dateText, tinted(maximumWeight)) >= MinimumDateContrast) {
        maximumWeight
    } else {
        // Find the strongest tint that still keeps small date numbers readable.
        var lower = 0f
        var upper = maximumWeight
        repeat(10) {
            val midpoint = (lower + upper) / 2f
            if (contrastRatio(dateText, tinted(midpoint)) >= MinimumDateContrast) lower = midpoint
            else upper = midpoint
        }
        lower
    }
    val empty = surfaceContainerHigh to readableDateText(onSurfaceVariant, surfaceContainerHigh)
    val scale = readableWeight / maximumWeight
    return listOf(empty) + HeatmapTintWeights.map { weight -> tinted(weight * scale) to dateText }
}

private fun readableDateText(preferred: Color, background: Color): Color = when {
    contrastRatio(preferred, background) >= MinimumDateContrast -> preferred
    contrastRatio(Color.Black, background) >= contrastRatio(Color.White, background) -> Color.Black
    else -> Color.White
}

private fun contrastRatio(foreground: Color, background: Color): Float {
    val textLuminance = foreground.compositeOver(background).luminance()
    val backgroundLuminance = background.luminance()
    return (maxOf(textLuminance, backgroundLuminance) + 0.05f) /
        (minOf(textLuminance, backgroundLuminance) + 0.05f)
}

@Composable
private fun HeatmapCalendar(
    dates: List<ReadHistoryDate>,
    counts: Map<Long, Int>,
    selectedDay: Long,
    palette: List<Pair<Color, Color>>,
    interactive: Boolean,
    onSelectDay: (Long) -> Unit,
    layout: ReadHistoryHeatmapLayout = ReadHistoryHeatmapLayout.Standard,
) {
    val weekdays = remember(dates) { dates.take(7).sortedBy(ReadHistoryDate::weekdayIndex) }
    val weeks = remember(dates) {
        val padded = List<ReadHistoryDate?>(dates.first().weekdayIndex) { null } + dates
        padded.chunked(7).map { week -> week + List(7 - week.size) { null } }
    }
    BoxWithConstraints(
        Modifier.fillMaxWidth().padding(
            start = 14.dp,
            end = 14.dp,
            bottom = layout.bottomPadding,
        ),
    ) {
        val wide = maxWidth >= 540.dp
        Column(
            modifier = Modifier.align(Alignment.TopEnd).widthIn(max = 356.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(layout.gap),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(layout.gap)) {
                weekdays.forEach { date ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            text = date.shortWeekday,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            weeks.forEach { week ->
                HeatmapWeek(week, counts, selectedDay, palette, interactive, onSelectDay, layout)
            }
            if (!wide) HeatmapLegend(palette, Modifier.align(Alignment.End).padding(top = layout.legendTopPadding))
        }
        if (wide) HeatmapLegend(palette, Modifier.align(Alignment.BottomStart))
    }
}

@Composable
private fun HeatmapWeek(
    dates: List<ReadHistoryDate?>,
    counts: Map<Long, Int>,
    selectedDay: Long,
    palette: List<Pair<Color, Color>>,
    interactive: Boolean,
    onSelectDay: (Long) -> Unit,
    layout: ReadHistoryHeatmapLayout,
    preview: Boolean = false,
) {
    val shape = RoundedCornerShape(if (layout == ReadHistoryHeatmapLayout.Compact) 6.dp else 8.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(layout.gap)) {
        for (date in dates) {
            val tile = Modifier.weight(1f).heightIn(min = layout.dayHeight)
            if (date == null) {
                Box(tile)
                continue
            }
            val count = counts[date.dayStartEpochSeconds] ?: 0
            val level = when (count) {
                0 -> 0
                in 1..2 -> 1
                in 3..5 -> 2
                else -> 3
            }
            val (background, foreground) = palette[level]
            val isSelected = selectedDay == date.dayStartEpochSeconds
            val outline by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                animationSpec = tween(160),
                label = "Read history date outline",
            )
            val description = if (!preview || (count > 0)) {
                pluralStringResource(Res.plurals.mine_history_heatmap_day, count, date.day, count)
            } else {
                null
            }
            Box(
                modifier = tile.clip(shape).background(background)
                    .then(if (count > 0 && interactive) {
                        Modifier.clickable(role = Role.Button) { onSelectDay(date.dayStartEpochSeconds) }
                    } else {
                        Modifier
                    })
                    .border(1.5.dp, outline, shape)
                    .semantics {
                        description?.let { contentDescription = it }
                        if (count > 0) selected = isSelected
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    modifier = Modifier.clearAndSetSemantics {},
                    color = foreground,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = if (preview) 11.sp else 12.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HeatmapLegend(palette: List<Pair<Color, Color>>, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        val textColor = MaterialTheme.colorScheme.onSurfaceVariant
        val textStyle = MaterialTheme.typography.labelSmall
        Text(stringResource(Res.string.mine_history_heatmap_less), color = textColor, style = textStyle)
        for ((background, _) in palette) {
            Box(Modifier.size(12.dp).background(background, RoundedCornerShape(3.dp)))
        }
        Text(stringResource(Res.string.mine_history_heatmap_more), color = textColor, style = textStyle)
    }
}
