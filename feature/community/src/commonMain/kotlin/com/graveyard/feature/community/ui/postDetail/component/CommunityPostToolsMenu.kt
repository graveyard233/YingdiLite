package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.lerp as lerpRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.graveyard.core.designsystem.icons.AppIcon
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_comments_favorite
import yingdilite.feature.community.generated.resources.community_tool_menu_close
import yingdilite.feature.community.generated.resources.community_tool_menu_open
import yingdilite.feature.community.generated.resources.community_tool_jump_to_inline_comments
import yingdilite.feature.community.generated.resources.community_tool_open_web
import yingdilite.feature.community.generated.resources.community_tool_return_to_body_top
import yingdilite.feature.community.generated.resources.community_tool_return_to_comments_top
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private val MenuMotionEasing = CubicBezierEasing(.2f, .78f, .22f, 1f)
private val MenuTileHeight = 84.dp
private val MenuTopPadding = 16.dp
private val MenuBottomPadding = CommunityPostBottomBarHeight + 12.dp
private const val MenuSheetFadeEnd = .1f
private const val MenuContentRevealStart = .78f
private const val MenuContentRevealEnd = .98f

@Composable
private fun animatePostToolsVisibility(visible: Boolean) = animateFloatAsState(
    targetValue = if (visible) 1f else 0f,
    animationSpec = tween(180, easing = MenuMotionEasing),
    label = "community bottom actions visibility",
)

/** 遮罩、面板、菜单项和工具图标共用时间轴，各自保留原来的时长和缓动。 */
@Composable
internal fun rememberPostToolsTransition(expanded: Boolean, backProgress: Float?): Transition<Boolean> {
    val state = remember { SeekableTransitionState(expanded) }
    val transition = rememberTransition(state, label = "community post tools menu")
    LaunchedEffect(expanded, backProgress) {
        when {
            backProgress != null -> state.seekTo(backProgress.coerceIn(0f, 1f), targetState = false)
            expanded && state.currentState && !state.targetState -> {
                // 取消手势时沿关闭时间轴倒放，避免重播入场动画导致内容和图标跳变。
                val from = state.fraction
                animate(from, 0f, animationSpec = tween((220 * from).toInt())) { value, _ ->
                    launch {
                        if (value == 0f) state.snapTo(true) else state.seekTo(value)
                    }
                }
            }
            // 点击和按键直接播放，提交预测返回时从已拖动的位置继续关闭。
            else -> state.animateTo(expanded)
        }
    }
    return transition
}

@Composable
internal fun CommunityPostBottomBarActions(
    collected: Boolean,
    enabled: Boolean,
    visible: Boolean,
    collapsedFraction: Float,
    menuExpanded: Boolean,
    menuTransition: Transition<Boolean>,
    onFavoriteClick: (() -> Unit)?,
    onToolsClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionsModifier: Modifier = Modifier,
) {
    val shown by animatePostToolsVisibility(visible || menuExpanded)
    val colors = MaterialTheme.colorScheme
    val favoriteLabel = stringResource(Res.string.community_comments_favorite)
    val openLabel = stringResource(Res.string.community_tool_menu_open)
    val closeLabel = stringResource(Res.string.community_tool_menu_close)
    val menuProgress by menuTransition.animateFloat(
        transitionSpec = { tween(430, easing = MenuMotionEasing) },
        label = "community tool icon morph",
    ) { if (it) 1f else 0f }
    BoxWithConstraints(modifier.fillMaxWidth().height(CommunityPostBottomBarHeight)) {
        val compact = maxWidth < 360.dp || LocalDensity.current.fontScale > 1.3f
        val gutter = if (compact) 8.dp else 16.dp
        Box(
            modifier = Modifier.align(Alignment.Center)
                .widthIn(max = 406.dp).fillMaxWidth().padding(horizontal = gutter)
                .offset {
                    IntOffset(0, (CommunityPostBottomBarHeight * collapsedFraction.coerceIn(0f, 1f)).roundToPx())
                }
                .graphicsLayer { alpha = shown }
                .then(if (visible || menuExpanded) Modifier else Modifier.clearAndSetSemantics {}),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Row(
                modifier = actionsModifier,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onFavoriteClick?.invoke() },
                    enabled = enabled && visible && onFavoriteClick != null,
                    modifier = Modifier.size(48.dp).semantics { selected = collected },
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = if (collected) colors.primary else colors.onSurfaceVariant,
                    ),
                ) {
                    Icon(
                        imageVector = (if (collected) AppIcon.FavoriteFill else AppIcon.Favorite).imageVector,
                        contentDescription = favoriteLabel,
                    )
                }
                IconButton(
                    onClick = onToolsClick,
                    enabled = enabled && (visible || menuExpanded),
                    modifier = Modifier.size(48.dp).semantics {
                        contentDescription = if (menuExpanded) closeLabel else openLabel
                        selected = menuExpanded
                    },
                ) {
                    PostToolsMorphIcon(progress = { menuProgress })
                }
            }
        }
    }
}

@Composable
private fun PostToolsMorphIcon(progress: () -> Float) {
    val tint = LocalContentColor.current
    Spacer(
        Modifier.size(24.dp).drawWithCache {
            val path = Path()
            val unit = size.minDimension / 24f
            val pivot = Offset(12f, 12f)
            // 从原 Close 图标的斜线端点推导笔画长度和宽度。
            val closeLength = 12.59f * sqrt(2f)
            val closeThickness = 1.41f * sqrt(2f)
            onDrawBehind {
                val fraction = progress().coerceIn(0f, 1f)
                val angle = fraction * (PI.toFloat() / 4f)
                val thickness = lerp(2f, closeThickness, fraction)
                val remaining = 1f - fraction
                val merge = 1f - remaining * remaining

                path.reset()
                path.addToolIconBar(lerp(7f, 12f, fraction), lerp(18f, closeLength, fraction), thickness, angle)
                path.addToolIconBar(12f, lerp(12f, closeLength, fraction), thickness, -angle)
                // 最短的一笔先并入中间一笔，重叠部分作为同一条路径填充。
                path.addToolIconBar(lerp(17f, 12f, merge), 4f, thickness, -angle)

                scale(scaleX = unit, scaleY = unit, pivot = Offset.Zero) {
                    rotate(degrees = 90f * fraction, pivot = pivot) {
                        drawPath(path, tint)
                    }
                }
            }
        },
    )
}

private fun Path.addToolIconBar(centerY: Float, length: Float, thickness: Float, angle: Float) {
    val center = Offset(12f, centerY)
    val direction = Offset(cos(angle), sin(angle))
    val halfLength = direction * (length / 2f)
    val halfThickness = Offset(-direction.y, direction.x) * (thickness / 2f)
    val start = center - halfLength
    val end = center + halfLength
    val topStart = start - halfThickness
    val topEnd = end - halfThickness
    val bottomEnd = end + halfThickness
    val bottomStart = start + halfThickness
    moveTo(topStart.x, topStart.y)
    lineTo(topEnd.x, topEnd.y)
    lineTo(bottomEnd.x, bottomEnd.y)
    lineTo(bottomStart.x, bottomStart.y)
    close()
}

@Composable
internal fun CommunityPostToolsMenu(
    expanded: Boolean,
    transition: Transition<Boolean>,
    actionsBoundsInWindow: () -> Rect?,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onReturnToTop: () -> Unit,
    commentsActionIsInline: Boolean,
    commentsActionEnabled: Boolean,
    onJumpToComments: () -> Unit,
    onOpenWeb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrimProgress by transition.animateFloat(
        transitionSpec = { tween(if (targetState) 300 else 620, easing = MenuMotionEasing) },
        label = "scrim opacity",
    ) { if (it) 1f else 0f }
    val sheetMotion by transition.animateFloat(
        transitionSpec = { tween(if (targetState) 470 else 520, easing = MenuMotionEasing) },
        label = "sheet bounds",
    ) { if (it) 1f else 0f }
    val sheetProgress = sheetMotion.coerceIn(0f, 1f)
    val sheetAlpha = (sheetProgress / MenuSheetFadeEnd).coerceIn(0f, 1f)
    val sheetColor = MaterialTheme.colorScheme.surfaceContainerLow
    val contentAlpha = ((sheetProgress - MenuContentRevealStart) /
        (MenuContentRevealEnd - MenuContentRevealStart)).coerceIn(0f, 1f)

    Box(modifier.fillMaxSize()) {
        if (expanded || scrimProgress > 0f) {
            Box(
                Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = .38f * scrimProgress))
                    .clickable(enabled = expanded && enabled, onClick = onDismiss),
            )
        }
        if (expanded || sheetProgress > 0f) {
            var sheetCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }
            Box(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .widthIn(max = 430.dp).fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .onGloballyPositioned { sheetCoordinates = it }
                        .drawWithCache {
                            val outline = Path()
                            val actionsPadding = Offset(2.dp.toPx(), 2.dp.toPx())
                            val collapsedRadius = 20.dp.toPx()
                            val expandedRadius = 30.dp.toPx()
                            val expandedBounds = Rect(0f, 0f, size.width, size.height)
                            onDrawWithContent {
                                val coordinates = sheetCoordinates
                                val actions = actionsBoundsInWindow()
                                if (coordinates?.isAttached != true || actions == null) return@onDrawWithContent
                                val topLeft = coordinates.windowToLocal(actions.topLeft)
                                val bottomRight = coordinates.windowToLocal(actions.bottomRight)
                                if (!topLeft.isSpecified || !bottomRight.isSpecified) return@onDrawWithContent

                                // 只改变面板轮廓，菜单项按展开后的尺寸绘制。
                                val collapsedBounds = Rect(topLeft - actionsPadding, bottomRight + actionsPadding)
                                if (collapsedBounds.isEmpty || expandedBounds.isEmpty) return@onDrawWithContent
                                val bounds = lerpRect(collapsedBounds, expandedBounds, sheetProgress)
                                val radius = lerp(collapsedRadius, expandedRadius, sheetProgress)
                                outline.reset()
                                outline.addRoundRect(RoundRect(bounds, radius, radius))
                                drawPath(outline, sheetColor, alpha = sheetAlpha)
                                if (contentAlpha > 0f) {
                                    clipPath(outline) { this@onDrawWithContent.drawContent() }
                                }
                            }
                        }
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                        .height(MenuTopPadding + MenuTileHeight + MenuBottomPadding),
                ) {
                    if (contentAlpha > 0f) {
                        val itemsEnabled = expanded && enabled && contentAlpha >= 1f
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = MenuTopPadding),
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            MenuTile(
                                icon = AppIcon.ToTop,
                                label = stringResource(Res.string.community_tool_return_to_body_top),
                                enabled = itemsEnabled,
                                contentAlpha = contentAlpha,
                                modifier = Modifier.weight(1f),
                            ) { onDismiss(); onReturnToTop() }
                            MenuTile(
                                icon = AppIcon.Comment,
                                label = stringResource(
                                    if (commentsActionIsInline) Res.string.community_tool_jump_to_inline_comments
                                    else Res.string.community_tool_return_to_comments_top,
                                ),
                                enabled = itemsEnabled && commentsActionEnabled,
                                contentAlpha = if (commentsActionEnabled) contentAlpha else contentAlpha * .38f,
                                modifier = Modifier.weight(1f),
                            ) { onDismiss(); onJumpToComments() }
                            MenuTile(
                                icon = AppIcon.ChevronRight,
                                label = stringResource(Res.string.community_tool_open_web),
                                enabled = itemsEnabled,
                                contentAlpha = contentAlpha,
                                modifier = Modifier.weight(1f),
                            ) { onDismiss(); onOpenWeb() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuTile(
    icon: AppIcon,
    label: String,
    enabled: Boolean,
    contentAlpha: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(MenuTileHeight).graphicsLayer { alpha = contentAlpha },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon.imageVector, contentDescription = null, modifier = Modifier.size(28.dp))
            Text(
                text = label,
                modifier = Modifier.padding(top = 7.dp),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
