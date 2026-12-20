package com.graveyard.core.designsystem.component.comment

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.icons.AppIcon
import org.jetbrains.compose.resources.stringResource
import yingdilite.core.designsystem.generated.resources.Res
import yingdilite.core.designsystem.generated.resources.comments_loading_more
import yingdilite.core.designsystem.generated.resources.replies_count
import yingdilite.core.designsystem.generated.resources.replies_empty
import yingdilite.core.designsystem.generated.resources.replies_loading
import yingdilite.core.designsystem.generated.resources.replies_order_ascending
import yingdilite.core.designsystem.generated.resources.replies_order_descending
import yingdilite.core.designsystem.generated.resources.replies_order_switch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RepliesHeader(
    count: Int,
    ascending: Boolean,
    onToggleOrder: () -> Unit,
    enabled: Boolean = true,
) {
    Box(
        Modifier.fillMaxWidth().height(8.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            stringResource(Res.string.replies_count, count),
            modifier = Modifier.align(Alignment.CenterVertically),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.weight(1f))
        RepliesOrderButton(ascending, enabled, onToggleOrder)
    }
}

@Composable
private fun RepliesOrderButton(ascending: Boolean, enabled: Boolean, onToggleOrder: () -> Unit) {
    val ascendingLabel = stringResource(Res.string.replies_order_ascending)
    val descendingLabel = stringResource(Res.string.replies_order_descending)
    val label = if (ascending) ascendingLabel else descendingLabel
    val switchLabel = stringResource(
        Res.string.replies_order_switch,
        if (ascending) descendingLabel else ascendingLabel,
    )
    // Animate only the differing text: Chinese keeps "最" and "优先" stationary.
    val prefix = ascendingLabel.commonPrefixWith(descendingLabel)
    val ascendingRest = ascendingLabel.removePrefix(prefix)
    val descendingRest = descendingLabel.removePrefix(prefix)
    val suffix = ascendingRest.commonSuffixWith(descendingRest)
    val ascendingPart = ascendingRest.removeSuffix(suffix)
    val descendingPart = descendingRest.removeSuffix(suffix)

    TextButton(
        onClick = onToggleOrder,
        enabled = enabled,
        modifier = Modifier.heightIn(min = 48.dp).semantics {
            contentDescription = switchLabel
            stateDescription = label
        },
        shape = CircleShape,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
        ),
        contentPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(prefix, maxLines = 1)
                Box(contentAlignment = Alignment.Center) {
                    // Reserve the larger label's size, including at increased font scales.
                    Text(ascendingPart, modifier = Modifier.alpha(0f), maxLines = 1)
                    Text(descendingPart, modifier = Modifier.alpha(0f), maxLines = 1)
                    AnimatedContent(
                        targetState = ascending,
                        modifier = Modifier.matchParentSize().clipToBounds(),
                        contentAlignment = Alignment.Center,
                        transitionSpec = {
                            val direction = if (!targetState) 1 else -1
                            slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it * direction } togetherWith
                                slideOutVertically(tween(280, easing = FastOutSlowInEasing)) { -it * direction }
                        },
                        label = "Reply order character",
                    ) { isAscending ->
                        Text(
                            if (isAscending) ascendingPart else descendingPart,
                            maxLines = 1,
                        )
                    }
                }
                Text(suffix, maxLines = 1)
            }
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Crossfade(targetState = ascending, animationSpec = tween(180), label = "Reply order icon") { isAscending ->
                    Icon(
                        imageVector = if (isAscending)
                            AppIcon.SortAscending.imageVector else AppIcon.SortDescending.imageVector,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
fun RepliesAppendLoading() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        Text(stringResource(Res.string.comments_loading_more), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun RepliesEmptyState() {
    Text(
        stringResource(Res.string.replies_empty),
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun RepliesSkeleton() {
    val description = stringResource(Res.string.replies_loading)
    Column(Modifier.fillMaxWidth().semantics { contentDescription = description }) {
        repeat(3) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh))
                    Box(Modifier.fillMaxWidth(0.4f).height(16.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh))
                }
                Box(Modifier.fillMaxWidth().height(16.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh))
                Box(Modifier.fillMaxWidth(0.7f).height(16.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh))
            }
        }
    }
}
