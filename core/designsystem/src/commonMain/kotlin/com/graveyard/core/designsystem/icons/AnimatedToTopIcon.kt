package com.graveyard.core.designsystem.icons

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** 与 [toTop] 相同的 24x24 viewport。 */
private const val ViewportSize = 24f

/** 箭头行程：箭头原本下沿在 y=21，图标底边是 24，取满 3 个单位即为可用的竖直余量。 */
private const val ArrowTravel = 3f

/**
 * [toTop] 的滚动驱动版：横杠固定作为“顶”，箭头在 [ArrowTravel] 的行程内沿竖直路径下滑。
 *
 * 箭头到横杠的间隙就是距离顶部的距离：[progress] = 0（离顶最近）时与 [toTop] 完全重合，
 * = 1（离顶最远）时箭头下移满行程，下沿贴住图标底边。行程内箭头顶点最低在 y=10，
 * 不会碰到 y=5 的横杠，因此无需裁剪。
 *
 * [progress] 用 lambda 传入，由绘制阶段读取，滚动时只重绘不重组。
 */
@Composable
fun AnimatedToTopIcon(
    progress: () -> Float,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Spacer(
        modifier = modifier
            .size(24.dp)
            .semantics {
                contentDescription?.let { this.contentDescription = it }
                role = Role.Image
            }
            .drawWithCache {
                val unit = size.minDimension / ViewportSize
                val bar = Path().apply {
                    moveTo(4f, 5f)
                    lineTo(4f, 3f)
                    lineTo(20f, 3f)
                    lineTo(20f, 5f)
                    close()
                }
                val arrow = Path().apply {
                    moveTo(11f, 21f)
                    lineTo(11f, 10.8f)
                    lineTo(8.4f, 13.4f)
                    lineTo(7f, 12f)
                    lineTo(12f, 7f)
                    lineTo(17f, 12f)
                    lineTo(15.6f, 13.4f)
                    lineTo(13f, 10.8f)
                    lineTo(13f, 21f)
                    close()
                }
                onDrawBehind {
                    val travel = progress().coerceIn(0f, 1f) * ArrowTravel
                    scale(scaleX = unit, scaleY = unit, pivot = Offset.Zero) {
                        drawPath(bar, tint)
                        translate(top = travel) { drawPath(arrow, tint) }
                    }
                }
            },
    )
}
