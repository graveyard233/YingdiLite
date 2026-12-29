package com.graveyard.core.designsystem.component.contentsearch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
import kotlin.math.roundToInt

private val SearchMotionEasing = CubicBezierEasing(.2f, .78f, .22f, 1f)

class ContentSearchTransition internal constructor(val progress: Float, active: Boolean) {
    val showSearch = active || progress > 0f
    val showReading = !active || progress < 1f
}

/** 宿主只在返回手势由搜索消费时传入进度。取消手势后从当前位置恢复。 */
@Composable
fun rememberContentSearchTransition(
    search: ContentSearchState,
    backProgress: Float? = null,
): ContentSearchTransition {
    val active = search.active
    val motion = remember(search) { Animatable(if (active) 1f else 0f) }
    LaunchedEffect(search, active, backProgress) {
        if (backProgress != null) {
            motion.snapTo(1f - backProgress)
        } else {
            val target = if (active) 1f else 0f
            val distance = abs(target - motion.value)
            if (distance > 0f) {
                motion.animateTo(target, tween((300 * distance).roundToInt(), easing = SearchMotionEasing))
            }
            if (!active) search.finishExit()
        }
    }
    return ContentSearchTransition(motion.value.coerceIn(0f, 1f), active)
}

fun contentReadingActionsAlpha(progress: Float) = (1f - progress / .6f).coerceIn(0f, 1f)

fun Modifier.contentSearchActionFade(opacity: Float) = graphicsLayer {
    alpha = opacity
    scaleX = .92f + .08f * opacity
    scaleY = scaleX
}
