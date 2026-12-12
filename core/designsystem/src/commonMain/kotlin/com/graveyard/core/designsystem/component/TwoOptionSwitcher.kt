package com.graveyard.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class SwitcherOption<T>(val value: T, val label: String, val icon: ImageVector)

/** Two equal segments with a draggable indicator. Compact mode keeps the 48 dp touch height. */
@Composable
fun <T> TwoOptionSwitcher(
    first: SwitcherOption<T>,
    second: SwitcherOption<T>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    role: Role = Role.Tab,
) {
    val options = listOf(first, second)
    val selectedIndex = when (selected) {
        first.value -> 0
        second.value -> 1
        else -> error("Selection must match one of the two options")
    }
    val colors = MaterialTheme.colorScheme
    val darkTheme = colors.surface.luminance() < 0.5f
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val switchState = remember { SwitcherState(selectedIndex) }
    val coroutineScope = rememberCoroutineScope()
    val currentIndex by rememberUpdatedState(selectedIndex)
    val selectIndex by rememberUpdatedState { index: Int -> onSelected(options[index].value) }

    LaunchedEffect(selectedIndex) {
        // A drag already starts its own spring before publishing the new selection.
        if (!switchState.isDragging && switchState.targetIndex != selectedIndex) {
            switchState.animateTo(selectedIndex, coroutineScope)
        }
    }

    Box(modifier = modifier) {
        // The track follows the measured row. Compact mode only insets its visual bounds.
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(vertical = if (compact) 5.dp else 0.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainer)
                .padding(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(0.5f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = size.width * switchState.indicatorProgress * direction
                    }
                    .shadow(elevation = 2.dp, shape = CircleShape)
                    .background(
                        color = if (darkTheme) colors.surfaceContainerHigh else colors.surfaceContainerLowest,
                        shape = CircleShape,
                    )
                    .then(
                        if (darkTheme) Modifier.border(
                            width = 1.dp,
                            color = colors.outlineVariant.copy(alpha = 0.45f),
                            shape = CircleShape,
                        ) else Modifier,
                    ),
            )
        }

        Row(
            modifier = Modifier
                .padding(horizontal = 4.dp, vertical = if (compact) 0.dp else 4.dp)
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .selectableGroup()
                .pointerInput(direction, enabled) {
                    if (!enabled) return@pointerInput
                    val flingThreshold = 500.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val velocityTracker = VelocityTracker()
                        var trackedPointer = down.id
                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                        var overSlop = 0f
                        // Leave taps to selectable and vertical drags to the page scroll.
                        val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, amount ->
                            change.consume()
                            overSlop = amount
                        } ?: return@awaitEachGesture

                        val travel = (size.width / 2f).coerceAtLeast(1f)
                        switchState.startDrag()
                        try {
                            switchState.dragBy(overSlop * direction / travel)
                            if (drag.id != trackedPointer) {
                                velocityTracker.resetTracking()
                                trackedPointer = drag.id
                            }
                            velocityTracker.addPosition(drag.uptimeMillis, drag.position)
                            val released = horizontalDrag(drag.id) { change ->
                                if (change.id != trackedPointer) {
                                    velocityTracker.resetTracking()
                                    trackedPointer = change.id
                                }
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                switchState.dragBy(change.positionChange().x * direction / travel)
                                change.consume()
                            }

                            if (released) {
                                // Include the up event so pausing before release is not a fling.
                                currentEvent.changes.firstOrNull { it.previousPressed && !it.pressed }
                                    ?.let {
                                        if (it.id != trackedPointer) velocityTracker.resetTracking()
                                        velocityTracker.addPosition(it.uptimeMillis, it.position)
                                        switchState.dragBy(it.positionChange().x * direction / travel)
                                    }
                                val velocity = velocityTracker.calculateVelocity().x * direction
                                val target = when {
                                    velocity >= flingThreshold -> 1
                                    velocity <= -flingThreshold -> 0
                                    switchState.progress >= 0.5f -> 1
                                    else -> 0
                                }
                                switchState.animateTo(
                                    index = target,
                                    scope = coroutineScope,
                                    releaseVelocity = velocity / travel,
                                )
                                if (target != currentIndex) selectIndex(target)
                            } else {
                                switchState.animateTo(currentIndex, coroutineScope, releaseVelocity = 0f)
                            }
                        } finally {
                            // Restore the committed selection if the gesture coroutine is cancelled.
                            if (switchState.isDragging) {
                                switchState.animateTo(currentIndex, coroutineScope, releaseVelocity = 0f)
                            }
                        }
                    }
                },
        ) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colors.primary else colors.secondary,
                    animationSpec = tween(durationMillis = 180),
                    label = "Switcher content",
                )
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .selectable(
                            selected = isSelected,
                            enabled = enabled,
                            interactionSource = interactionSource,
                            // Switching uses the moving capsule; only reselecting shows a ripple.
                            indication = if (isSelected && !switchState.isDragging) {
                                ripple(color = colors.primary)
                            } else null,
                            role = role,
                            onClick = { if (!isSelected) onSelected(option.value) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (compact) 12.dp else 8.dp,
                            vertical = if (compact) 8.dp else 12.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(
                            if (compact) 5.dp else 6.dp,
                            Alignment.CenterHorizontally,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            modifier = Modifier.size(if (compact) 16.dp else 18.dp),
                            tint = contentColor,
                        )
                        Text(
                            text = option.label,
                            color = contentColor,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

private class SwitcherState(initialIndex: Int) {
    var progress by mutableFloatStateOf(initialIndex.toFloat())
        private set
    var isDragging by mutableStateOf(false)
        private set
    var targetIndex = initialIndex
        private set

    private var animationJob: Job? = null

    val indicatorProgress: Float
        get() {
            val bounded = progress.coerceIn(0f, 1f)
            val overflow = progress - bounded
            // Apply the same resistance to dragging and settling, so re-grabbing never jumps.
            // Overscroll approaches, but never exceeds, 8% of one tab's width.
            return bounded + overflow / (1f + abs(overflow) / 0.08f)
        }

    fun startDrag() {
        animationJob?.cancel()
        isDragging = true
    }

    fun dragBy(delta: Float) {
        progress += delta
    }

    fun animateTo(index: Int, scope: CoroutineScope, releaseVelocity: Float? = null) {
        animationJob?.cancel()
        isDragging = false
        targetIndex = index
        val target = index.toFloat()
        val start = progress
        if (start == target) return

        animationJob = scope.launch {
            animate(
                initialValue = start,
                targetValue = target,
                initialVelocity = releaseVelocity?.coerceIn(-4f, 4f) ?: 0f,
                animationSpec = if (releaseVelocity != null) {
                    spring(dampingRatio = 0.86f, stiffness = 500f, visibilityThreshold = 0.001f)
                } else {
                    tween(
                        durationMillis = 380,
                        easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1.06f),
                    )
                },
            ) { value, _ -> progress = value }
            progress = target
        }
    }
}
