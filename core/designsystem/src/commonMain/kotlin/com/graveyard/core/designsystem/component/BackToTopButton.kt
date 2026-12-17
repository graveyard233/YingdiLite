package com.graveyard.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val FlyDurationMillis = 240
private const val RecoverDurationMillis = 220
private const val FadeInDurationMillis = 150
private const val FadeOutDurationMillis = 120

private const val ReturnScrollMinDurationMillis = 200
private const val ReturnScrollMaxDurationMillis = 1150
private const val ReturnScrollBaseDurationMillis = 170f
private const val ReturnScrollMillisPerDp = 0.42f
private const val MinimumScrollStepPx = 0.5f

/** 与 [com.graveyard.core.designsystem.icons.toTop] 相同的 24x24 viewport。 */
private const val IconViewportSize = 24f

/** 箭头行程：箭头原本下沿在 y=21，图标底边是 24，取满 3 个单位即为可用的竖直余量。 */
private const val ArrowTravel = 3f

/**
 * 触线时允许的最小进度：静止时箭头尖端在 y=7，横杠下沿在 y=5，再上移 2 个单位即相接；
 * 按每 1 个 progress 对应 3 个 viewport 单位换算，最小值为 -2/3。再小箭头就会压进横杠。
 */
private const val ToTopMinProgress = -2f / 3f

private val ToTopEnterTransition: EnterTransition =
    fadeIn(tween(FadeInDurationMillis, easing = LinearOutSlowInEasing))
private val ToTopExitTransition: ExitTransition =
    fadeOut(tween(FadeOutDurationMillis, easing = FastOutLinearInEasing))

/** 与预览的 easeInOutCubic 一致；回顶滚动与箭头回程共用这条曲线。 */
private val ReturnScrollEasing = Easing { fraction ->
    if (fraction < 0.5f) {
        4f * fraction * fraction * fraction
    } else {
        val inverse = -2f * fraction + 2f
        1f - inverse * inverse * inverse / 2f
    }
}

/**
 * 带回顶动作的图标按钮：静止与 [com.graveyard.core.designsystem.icons.toTop] 一致，横杠固定，只有箭头移动。
 *
 * 点击时按本次回顶的估算到顶距离分流一次（等价于与“回顶一屏的预计时长”比较）：
 * - 不超过一屏（视口去掉内边距后的主轴尺寸）：立即滚动，箭头随滚动从静止的 0 直接上收到触线位 -2/3；
 * - 更远：箭头先用 240ms 从 0 下移到 1，到 1 后才开始滚动，再随滚动 1 → 0 → -2/3 收回；
 * - 到顶箭头轻触横杠后才开始离场淡出；被打断则从当前进度用 220ms 回到静止位 0。
 *
 * [visible] 表示列表当前的“可回顶”状态；本次回顶期间组件会自己保持可见，直到回顶、回位结束。
 * 目前只接通 [LazyListState]；其他滚动容器（例如新闻 WebView）尚未接入，后续需要提供同等的
 * “预计时长 / 进度 / 完成 / 取消”控制源，不能直接套用同步的 scrollToTop 回调。
 */
@Composable
fun BackToTopButton(
    listState: LazyListState,
    visible: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val progress = remember(listState) { mutableFloatStateOf(0f) }
    var running by remember(listState) { mutableStateOf(false) }

    // 下一次从列表滚出按钮时恢复静止形状；触线后的淡出阶段不重置，保证离场时仍能看到触线。
    LaunchedEffect(visible) {
        if (visible && !running) {
            progress.floatValue = 0f
        }
    }

    AnimatedVisibility(
        visible = visible || running,
        enter = ToTopEnterTransition,
        exit = ToTopExitTransition,
        modifier = modifier,
    ) {
        IconButton(
            onClick = {
                if (!running) {
                    val initialDistancePx = listState.estimatedDistanceToTopPx()
                    if (initialDistancePx > MinimumScrollStepPx) {
                        // 近处 = 到顶不超过一屏。时长随距离单调增长，直接比距离等价于比“回顶一屏的预计时长”，
                        // 还能避开时长上限 clamp 让超大视口下两边相等的问题。
                        val near = initialDistancePx <= listState.contentViewportSizePx()
                        running = true
                        scope.launch {
                            try {
                                runReturnToTop(
                                    listState = listState,
                                    near = near,
                                    density = density,
                                    progress = progress,
                                )
                            } finally {
                                running = false
                            }
                        }
                    }
                }
            },
            enabled = enabled,
        ) {
            AnimatedToTopIcon(
                progress = { progress.floatValue },
                contentDescription = contentDescription,
            )
        }
    }
}

private suspend fun runReturnToTop(
    listState: LazyListState,
    near: Boolean,
    density: Density,
    progress: MutableFloatState,
) {
    try {
        // 整个去程也持有列表的滚动会话：用户一拖动就会取消会话，而不是在去程结束后再和手势抢滚动。
        listState.scroll {
            if (!near) {
                val outbound = Animatable(0f)
                outbound.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(FlyDurationMillis, easing = LinearOutSlowInEasing),
                ) {
                    progress.floatValue = value
                }
            }

            if (!listState.canScrollBackward) {
                progress.floatValue = ToTopMinProgress
                return@scroll
            }

            val startDistancePx = listState.estimatedDistanceToTopPx()
            if (startDistancePx <= MinimumScrollStepPx) {
                progress.floatValue = ToTopMinProgress
                return@scroll
            }

            val returnDurationMillis = returnScrollDurationMillis(startDistancePx, density)
            val startProgress = if (near) 0f else 1f
            progress.floatValue = startProgress
            animateReturnToTop(
                listState = listState,
                startDistancePx = startDistancePx,
                durationMillis = returnDurationMillis,
                startProgress = startProgress,
            ) { value ->
                progress.floatValue = value
            }
        }

        // 估算距离远小于实际距离时，tween 已结束但列表还没完全到顶；让列表自己收尾，箭头保持在触线位。
        if (listState.canScrollBackward) {
            progress.floatValue = ToTopMinProgress
            listState.animateScrollToItem(0)
        }
        progress.floatValue = ToTopMinProgress
    } catch (cancelled: CancellationException) {
        if (!currentCoroutineContext().isActive) throw cancelled
        recoverToRest(progress)
    }
}

/**
 * 在已经取得的列表滚动会话内，用同一个动画时钟按累计行程驱动列表滚动和箭头回程。
 * 初始距离只来自点击时的一次估算；逐帧只累计实际消费的滚动量，避免可见项变化让目标来回跳。
 */
private suspend fun ScrollScope.animateReturnToTop(
    listState: LazyListState,
    startDistancePx: Float,
    durationMillis: Int,
    startProgress: Float,
    onProgress: (Float) -> Unit,
) {
    var movedPx = 0f
    var reachedTop = !listState.canScrollBackward

    if (!reachedTop) {
        val scrollClock = Animatable(0f)
        scrollClock.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis, easing = ReturnScrollEasing),
        ) {
            if (!reachedTop) {
                val targetMoved = startDistancePx * value
                val step = targetMoved - movedPx
                if (step > MinimumScrollStepPx) {
                    val consumed = scrollBy(-step)
                    val movedNow = -consumed
                    movedPx += movedNow
                    if (movedNow + MinimumScrollStepPx < step) {
                        // 实际距离比估算短，提前到顶；滚动停下，但同一时钟继续把箭头平滑送到触线位。
                        reachedTop = true
                    }
                }
                if (!listState.canScrollBackward) {
                    reachedTop = true
                }
            }
            onProgress(startProgress + (ToTopMinProgress - startProgress) * value)
        }
    }

    if (!reachedTop) {
        // 只做有限的余量校正，不再追加第二段固定时长；正常路径下估算误差应在几步内归零。
        var attempts = 0
        while (listState.canScrollBackward && attempts < 4) {
            val remaining = listState.estimatedDistanceToTopPx()
            if (remaining <= MinimumScrollStepPx) break
            val moved = -scrollBy(-remaining)
            if (moved <= MinimumScrollStepPx) break
            attempts += 1
        }
    }

    if (!listState.canScrollBackward) {
        onProgress(ToTopMinProgress)
    }
}

private suspend fun recoverToRest(progress: MutableFloatState) {
    val recovery = Animatable(progress.floatValue.coerceIn(ToTopMinProgress, 1f))
    recovery.animateTo(
        targetValue = 0f,
        animationSpec = tween(RecoverDurationMillis, easing = FastOutSlowInEasing),
    ) {
        progress.floatValue = value
    }
    progress.floatValue = 0f
}

/**
 * 当前到顶距离的估算：与 Compose 默认的 LazyLayoutScrollScope 类似，用可见项平均尺寸外推；
 * 只作为本次滚动动画的初始距离和收尾估算，不用于静止态或把条目高度直接换算成进度。
 */
private fun LazyListState.estimatedDistanceToTopPx(): Float {
    if (firstVisibleItemIndex == 0) {
        return firstVisibleItemScrollOffset.toFloat()
    }
    val info = layoutInfo
    val visible = info.visibleItemsInfo
    if (visible.isEmpty()) return 0f
    val averageItemSize = visible.sumOf { it.size }.toFloat() / visible.size + info.mainAxisItemSpacing
    return averageItemSize * firstVisibleItemIndex + firstVisibleItemScrollOffset
}

/**
 * 近处分流用的“一屏”：列表视口在主轴上去掉前后内边距后的内容尺寸。
 * 随设备、分栏宽高变化自然适配；尚未布局时为 0，此时点击一律走远处流程。
 */
private fun LazyListState.contentViewportSizePx(): Float {
    val info = layoutInfo
    val mainAxisSize = if (info.orientation == Orientation.Vertical) {
        info.viewportSize.height
    } else {
        info.viewportSize.width
    }
    return (mainAxisSize - info.beforeContentPadding - info.afterContentPadding)
        .coerceAtLeast(0)
        .toFloat()
}

private fun returnScrollDurationMillis(distancePx: Float, density: Density): Int {
    val distanceDp = with(density) { distancePx.toDp().value }
    return (ReturnScrollBaseDurationMillis + distanceDp * ReturnScrollMillisPerDp)
        .coerceIn(ReturnScrollMinDurationMillis.toFloat(), ReturnScrollMaxDurationMillis.toFloat())
        .roundToInt()
}

/**
 * [com.graveyard.core.designsystem.icons.toTop] 的进度驱动版：横杠固定作为“顶”，箭头由 [progress] 单独驱动。
 * 只供 [BackToTopButton] 使用；静止场景直接用 toTop 即可。
 *
 * [progress] = 0 时与 toTop 完全重合；0..1 表示箭头向下离开横杠，= 1 时箭头下移满行程，
 * 下沿贴住图标底边。负值表示箭头向上收：最低允许到 [ToTopMinProgress]（约 -0.667），
 * 箭头尖端从 y=7 到 y=5，恰好轻触横杠下沿；更小的值会被裁剪，避免箭头压进横杠。
 *
 * [progress] 用 lambda 传入，由绘制阶段读取；进度变化只重绘、不重组绘制组件，也不读写列表布局。
 */
@Composable
private fun AnimatedToTopIcon(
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
                val unit = size.minDimension / IconViewportSize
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
                    val travel = progress().coerceIn(ToTopMinProgress, 1f) * ArrowTravel
                    scale(scaleX = unit, scaleY = unit, pivot = Offset.Zero) {
                        drawPath(bar, tint)
                        translate(top = travel) { drawPath(arrow, tint) }
                    }
                }
            },
    )
}
