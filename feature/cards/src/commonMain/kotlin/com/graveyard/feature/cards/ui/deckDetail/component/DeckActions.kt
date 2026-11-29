package com.graveyard.feature.cards.ui.deckDetail.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.model.card.HearthstoneDeckDetail
import com.graveyard.core.model.card.HearthstoneDeckVote
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.cards.generated.resources.Res
import yingdilite.feature.cards.generated.resources.cards_deck_copy_code
import yingdilite.feature.cards.generated.resources.cards_deck_dislikes
import yingdilite.feature.cards.generated.resources.cards_deck_likes

@Composable
internal fun DeckActions(detail: HearthstoneDeckDetail, interactive: Boolean, onCopy: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainer) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.widthIn(max = 500.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onCopy,
                    enabled = interactive && detail.code != null,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    CopyIcon()
                    Text(
                        stringResource(Res.string.cards_deck_copy_code),
                        Modifier.padding(start = 6.dp),
                        textAlign = TextAlign.Center,
                    )
                }
                Surface(shape = CircleShape, color = colors.surfaceContainerHigh) {
                    Row {
                        Reaction(
                            count = detail.dislikes,
                            active = detail.vote == HearthstoneDeckVote.Dislike,
                            like = false,
                        )
                        Reaction(
                            count = detail.likes,
                            active = detail.vote == HearthstoneDeckVote.Like,
                            like = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Reaction(count: Int, active: Boolean, like: Boolean) {
    val colors = MaterialTheme.colorScheme
    val label = pluralStringResource(
        if (like) Res.plurals.cards_deck_likes else Res.plurals.cards_deck_dislikes,
        count,
        count,
    )
    val shape = if (like) {
        RoundedCornerShape(topEndPercent = 50, bottomEndPercent = 50)
    } else {
        RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50)
    }
    Surface(
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = label
            selected = active
            disabled()
        },
        shape = shape,
        color = when {
            !active -> colors.surfaceContainerHigh
            like -> colors.primaryFixed
            else -> colors.errorContainer
        },
        contentColor = when {
            !active -> colors.onSurfaceVariant
            like -> colors.onPrimaryFixedVariant
            else -> colors.onErrorContainer
        },
    ) {
        Row(
            modifier = Modifier.widthIn(min = 60.dp).heightIn(min = 48.dp).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val icon = if (active) AppIcon.ThumbDownFill else AppIcon.ThumbDown
            Icon(icon.imageVector, contentDescription = null, modifier = Modifier.size(20.dp).scale(1f, if (like) -1f else 1f))
            Text(count.toString(), style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun CopyIcon() {
    val color = LocalContentColor.current
    Canvas(Modifier.size(18.dp)) {
        val unit = size.minDimension / 24f
        val stroke = Stroke(1.7f * unit)
        drawRoundRect(
            color = color,
            topLeft = Offset(8f, 3f) * unit,
            size = Size(11f, 14f) * unit,
            cornerRadius = CornerRadius(2f * unit),
            style = stroke,
        )
        drawLine(color, Offset(5f, 7f) * unit, Offset(5f, 20f) * unit, stroke.width, StrokeCap.Round)
        drawLine(color, Offset(5f, 20f) * unit, Offset(15f, 20f) * unit, stroke.width, StrokeCap.Round)
    }
}
