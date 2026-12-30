package com.graveyard.core.designsystem.icons.animated

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private const val CollectMillis = 320
private const val UncollectMillis = 150

/** 仅在本按钮发起的收藏状态变化后播放动效，首次加载和外部同步直接显示结果。 */
@Composable
fun AnimatedFavoriteStarButton(
    collected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LocalContentColor.current,
    collectedTint: Color = MaterialTheme.colorScheme.primary,
) {
    var requested by remember { mutableStateOf<Boolean?>(null) }
    // 在状态变化的首帧决定起点，避免先闪出最终图标。请求结束重新启用时清除未成功的点击。
    val progress = remember(collected) { Animatable(if (requested == collected) 0f else 1f) }
    LaunchedEffect(collected, enabled) {
        if (enabled || requested == collected) requested = null
    }
    LaunchedEffect(progress) {
        if (progress.value < 1f) {
            val duration = if (collected) CollectMillis else UncollectMillis
            progress.animateTo(1f, tween(duration, easing = LinearEasing))
        }
    }

    IconButton(
        onClick = {
            requested = !collected
            onClick()
        },
        enabled = enabled,
        modifier = modifier.size(48.dp).semantics {
            this.contentDescription = contentDescription
            selected = collected
        },
        colors = IconButtonDefaults.iconButtonColors(contentColor = tint),
    ) {
        FavoriteStarIcon(
            collected = collected,
            progress = { progress.value },
            tint = LocalContentColor.current,
            collectedTint = if (enabled) collectedTint else LocalContentColor.current,
        )
    }
}

@Composable
private fun FavoriteStarIcon(
    collected: Boolean,
    progress: () -> Float,
    tint: Color,
    collectedTint: Color,
) {
    // 中央 24dp 放主星，外侧留给五道短光。路径和方向向量只在绘制缓存重建时计算。
    Spacer(
        Modifier.size(40.dp).drawWithCache {
            val unit = size.minDimension / 40f
            val directions = List(10) { index ->
                val angle = index * PI / 5
                Offset(sin(angle).toFloat(), -cos(angle).toFloat())
            }
            val star = Path().apply {
                directions.forEachIndexed { index, direction ->
                    val point = direction * (if (index % 2 == 0) 10.1f else 4.95f)
                    if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
                }
                close()
            }
            val outline = Stroke(width = 1.85f, join = StrokeJoin.Round)
            onDrawBehind {
                val t = progress()
                val fill = if (collected) smooth(t / .49f) else 1f - smooth(t)
                val color = lerp(tint, collectedTint, if (collected) smooth(t / .4f) else fill)
                val bounce = if (collected) collectScale(t) else 1f - .065f * sin(PI.toFloat() * t)
                translate(center.x, center.y + .8f * unit) {
                    scale(unit, unit, pivot = Offset.Zero) {
                        scale(bounce, bounce, pivot = Offset.Zero) {
                            if (fill > 0f) {
                                scale(fill, fill, pivot = Offset.Zero) {
                                    drawPath(star, collectedTint, alpha = if (collected) 1f else fill)
                                }
                            }
                            drawPath(star, color, style = outline)
                        }
                        if (collected && t > .37f && t < 1f) {
                            val q = (t - .37f) / .63f
                            val start = 12f + 6f * smooth(q)
                            val end = 18f - 6f * (1f - q).pow(3)
                            val alpha = sin(PI.toFloat() * q).coerceAtLeast(0f).pow(.65f)
                            for (i in directions.indices step 2) {
                                drawLine(
                                    color = collectedTint,
                                    start = directions[i] * start,
                                    end = directions[i] * end,
                                    strokeWidth = 1.45f,
                                    cap = StrokeCap.Round,
                                    alpha = alpha,
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}

private fun smooth(value: Float): Float {
    val t = value.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun collectScale(t: Float): Float = when {
    t < .16f -> 1f - .07f * smooth(t / .16f)
    t < .49f -> .93f + .17f * smooth((t - .16f) / .33f)
    t < .83f -> 1.1f - .11f * smooth((t - .49f) / .34f)
    else -> .99f + .01f * smooth((t - .83f) / .17f)
}
