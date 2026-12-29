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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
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
import androidx.compose.ui.util.lerp as lerpFloat
import com.graveyard.core.designsystem.component.contentsearch.contentReadingActionsAlpha
import com.graveyard.core.designsystem.component.contentsearch.contentSearchActionFade
import com.graveyard.core.designsystem.icons.AppIcon
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_comments_favorite
import yingdilite.feature.community.generated.resources.community_tool_copy_link
import yingdilite.feature.community.generated.resources.community_tool_menu_close
import yingdilite.feature.community.generated.resources.community_tool_menu_open
import yingdilite.feature.community.generated.resources.community_tool_open_web
import yingdilite.feature.community.generated.resources.community_tool_jump_to_inline_comments
import yingdilite.feature.community.generated.resources.community_search_close
import yingdilite.feature.community.generated.resources.community_tool_search_body
import yingdilite.feature.community.generated.resources.community_tool_return_to_body_top
import yingdilite.feature.community.generated.resources.community_tool_return_to_comments_top
import yingdilite.feature.community.generated.resources.community_tool_share_post
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

internal val MenuMotionEasing = CubicBezierEasing(.2f, .78f, .22f, 1f)
private val MenuTileHeight = 84.dp
private val MenuTileGap = 9.dp
private val MenuTopPadding = 16.dp
private val MenuBottomPadding = CommunityPostBottomBarHeight + 12.dp
private val MenuActionsPadding = 6.dp
// 右下角两个按钮都是 48dp，图标实际绘制区是居中的 24dp，收起锚点按可见图标外接框算。
private val MenuActionIconInset = 12.dp
private const val MenuSheetFadeEnd = .1f
private const val MenuRevealFadeTail = .1f
private const val MenuRevealMinFade = .1f

@Composable
private fun animatePostToolsVisibility(visible: Boolean) = animateFloatAsState(
    targetValue = if (visible) 1f else 0f,
    animationSpec = tween(180, easing = MenuMotionEasing),
    label = "community bottom actions visibility",
)

@Composable
internal fun rememberPostToolsTransition(expanded: Boolean, backProgress: Float?): Transition<Boolean> {
    val state = remember { SeekableTransitionState(expanded) }
    val transition = rememberTransition(state, label = "community post tools menu")
    LaunchedEffect(expanded, backProgress) {
        when {
            backProgress != null -> state.seekTo(backProgress.coerceIn(0f, 1f), targetState = false)
            expanded && state.currentState && !state.targetState -> {
                val from = state.fraction
                animate(from, 0f, animationSpec = tween((220 * from).toInt())) { value, _ ->
                    launch {
                        if (value == 0f) state.snapTo(true) else state.seekTo(value)
                    }
                }
            }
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
    onOpenWebBounds: ((Rect?) -> Unit)? = null,
    modifier: Modifier = Modifier,
    actionsModifier: Modifier = Modifier,
    searchProgress: Float = 0f,
    searchActive: Boolean = false,
    wide: Boolean = false,
) {
    val actionsAlpha = contentReadingActionsAlpha(searchProgress)
    val shown by animatePostToolsVisibility(visible || menuExpanded)
    val colors = MaterialTheme.colorScheme
    val favoriteLabel = stringResource(Res.string.community_comments_favorite)
    val openLabel = stringResource(Res.string.community_tool_menu_open)
    val closeLabel = stringResource(Res.string.community_tool_menu_close)
    val searchClose = stringResource(Res.string.community_search_close)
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
            contentAlignment = Alignment.Center,
        ) {
            if (onOpenWebBounds != null) {
                // 地球 icon 在菜单层按同一边界裁切露出，这里只保留它的布局占位用于取坐标。
                Spacer(
                    Modifier.align(Alignment.CenterStart).size(48.dp)
                        .onGloballyPositioned { coordinates ->
                            val topLeft = coordinates.localToWindow(Offset.Zero)
                            val bottomRight = coordinates.localToWindow(
                                Offset(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()),
                            )
                            onOpenWebBounds(
                                if (topLeft.isSpecified && bottomRight.isSpecified) Rect(topLeft, bottomRight) else null,
                            )
                        },
                )
            }
            Row(
                modifier = actionsModifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (searchActive && actionsAlpha == 0f) {
                    Spacer(Modifier.size(48.dp))
                } else {
                    IconButton(
                        onClick = { onFavoriteClick?.invoke() },
                        enabled = enabled && visible && onFavoriteClick != null,
                        modifier = Modifier.size(48.dp).contentSearchActionFade(actionsAlpha).semantics { selected = collected },
                        colors = IconButtonDefaults.iconButtonColors(
                            contentColor = if (collected) colors.primary else colors.onSurfaceVariant,
                        ),
                    ) {
                        Icon(
                            imageVector = (if (collected) AppIcon.FavoriteFill else AppIcon.Favorite).imageVector,
                            contentDescription = favoriteLabel,
                        )
                    }
                }
                IconButton(
                    onClick = onToolsClick,
                    enabled = enabled && (visible || menuExpanded),
                    modifier = Modifier.size(48.dp).graphicsLayer {
                        alpha = if (wide) actionsAlpha else 1f
                    }.semantics {
                        contentDescription = when {
                            searchActive && !wide -> searchClose
                            menuExpanded -> closeLabel
                            else -> openLabel
                        }
                        selected = menuExpanded
                    },
                ) {
                    PostToolsMorphIcon {
                        when {
                            wide -> menuProgress
                            searchActive && menuTransition.currentState -> 1f
                            else -> maxOf(menuProgress, searchProgress)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PostToolsMorphIcon(progress: () -> Float) {
    val tint = LocalContentColor.current
    Spacer(
        Modifier.size(24.dp).drawWithCache {
            val path = Path()
            val unit = size.minDimension / 24f
            val pivot = Offset(12f, 12f)
            val closeLength = 12.59f * sqrt(2f)
            val closeThickness = 1.41f * sqrt(2f)
            onDrawBehind {
                val fraction = progress().coerceIn(0f, 1f)
                val angle = fraction * (PI.toFloat() / 4f)
                val thickness = lerpFloat(2f, closeThickness, fraction)
                val remaining = 1f - fraction
                val merge = 1f - remaining * remaining

                path.reset()
                path.addToolIconBar(lerpFloat(7f, 12f, fraction), lerpFloat(18f, closeLength, fraction), thickness, angle)
                path.addToolIconBar(12f, lerpFloat(12f, closeLength, fraction), thickness, -angle)
                path.addToolIconBar(lerpFloat(17f, 12f, merge), 4f, thickness, -angle)

                scale(scaleX = unit, scaleY = unit, pivot = Offset.Zero) {
                    rotate(degrees = 90f * fraction, pivot = pivot) { drawPath(path, tint) }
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

private data class MenuItem(
    val icon: AppIcon,
    val label: String,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

@Composable
internal fun CommunityPostToolsMenu(
    expanded: Boolean,
    transition: Transition<Boolean>,
    actionsBoundsInWindow: () -> Rect?,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onReturnToTop: () -> Unit,
    showReturnToTop: Boolean,
    commentsActionIsInline: Boolean,
    commentsActionEnabled: Boolean,
    showJumpToComments: Boolean,
    onJumpToComments: () -> Unit,
    onSearch: () -> Unit,
    showSearch: Boolean,
    searchEnabled: Boolean,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    onOpenWeb: (() -> Unit)? = null,
    openWebBoundsInWindow: () -> Rect? = { null },
    modifier: Modifier = Modifier,
) {
    val searchLabel = stringResource(Res.string.community_tool_search_body)
    val shareLabel = stringResource(Res.string.community_tool_share_post)
    val copyLabel = stringResource(Res.string.community_tool_copy_link)
    val webLabel = stringResource(Res.string.community_tool_open_web)
    val menuItems = buildList {
        if (showReturnToTop) add(MenuItem(AppIcon.ToTop, stringResource(Res.string.community_tool_return_to_body_top), enabled) {
            onDismiss()
            onReturnToTop()
        })
        if (showJumpToComments) add(
            MenuItem(
                AppIcon.Comment,
                stringResource(
                    if (commentsActionIsInline) Res.string.community_tool_jump_to_inline_comments
                    else Res.string.community_tool_return_to_comments_top,
                ),
                enabled && commentsActionEnabled,
            ) {
                onDismiss()
                onJumpToComments()
            },
        )
        if (showSearch) add(
            MenuItem(AppIcon.Search, searchLabel, enabled && searchEnabled) {
                onDismiss()
                onSearch()
            },
        )
        add(MenuItem(AppIcon.Share, shareLabel, enabled) { onDismiss(); onShare() })
        add(MenuItem(AppIcon.Link, copyLabel, enabled) { onDismiss(); onCopyLink() })
    }
    val rows = ((menuItems.size + 2) / 3).coerceAtLeast(1)
    val sheetHeight = MenuTopPadding + MenuTileHeight * rows + MenuTileGap * (rows - 1) + MenuBottomPadding
    val scrimProgress by transition.animateFloat(
        transitionSpec = { tween(if (targetState) 300 else 620, easing = MenuMotionEasing) },
        label = "scrim opacity",
    ) { if (it) 1f else 0f }
    val sheetMotion by transition.animateFloat(
        transitionSpec = { tween(if (targetState) 470 else 520, easing = MenuMotionEasing) },
        label = "sheet bounds",
    ) { if (it) 1f else 0f }
    val sheetProgress = sheetMotion.coerceIn(0f, 1f)
    // 轮廓尺寸的推进比面板透明度更早收敛，避免收起尾段顶部仍明显高于图标外接框。
    val boundsProgress = sheetProgress * sheetProgress
    val sheetAlpha = (sheetProgress / MenuSheetFadeEnd).coerceIn(0f, 1f)
    val sheetColor = MaterialTheme.colorScheme.surfaceContainerLow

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
                            val actionsPadding = Offset(MenuActionsPadding.toPx(), MenuActionsPadding.toPx())
                            val iconInset = Offset(MenuActionIconInset.toPx(), MenuActionIconInset.toPx())
                            val collapsedRadius = 12.dp.toPx()
                            val expandedRadius = 30.dp.toPx()
                            val expandedBounds = Rect(0f, 0f, size.width, size.height)
                            onDrawWithContent {
                                val coordinates = sheetCoordinates
                                val actions = actionsBoundsInWindow()
                                if (coordinates?.isAttached != true || actions == null) return@onDrawWithContent
                                val topLeft = coordinates.windowToLocal(actions.topLeft)
                                val bottomRight = coordinates.windowToLocal(actions.bottomRight)
                                if (!topLeft.isSpecified || !bottomRight.isSpecified) return@onDrawWithContent
                                val collapsedBounds = Rect(
                                    topLeft + iconInset - actionsPadding,
                                    bottomRight - iconInset + actionsPadding,
                                )
                                if (collapsedBounds.isEmpty || expandedBounds.isEmpty) return@onDrawWithContent
                                val bounds = androidx.compose.ui.geometry.lerp(collapsedBounds, expandedBounds, boundsProgress)
                                val radius = lerp(collapsedRadius, expandedRadius, boundsProgress)
                                outline.reset()
                                outline.addRoundRect(RoundRect(bounds, radius, radius))
                                drawPath(outline, sheetColor, alpha = sheetAlpha)
                                clipPath(outline) { this@onDrawWithContent.drawContent() }
                            }
                        }
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                        .height(sheetHeight),
                ) {
                    val density = LocalDensity.current
                    val revealCoordinates = sheetCoordinates
                    val revealActionBounds = actionsBoundsInWindow()
                    val revealCollapsedBounds = if (
                        revealCoordinates != null && revealCoordinates.isAttached && revealActionBounds != null
                    ) {
                        val topLeft = revealCoordinates.windowToLocal(revealActionBounds.topLeft)
                        val bottomRight = revealCoordinates.windowToLocal(revealActionBounds.bottomRight)
                        if (topLeft.isSpecified && bottomRight.isSpecified) {
                            val padding = with(density) { MenuActionsPadding.toPx() }
                            val iconInset = with(density) { MenuActionIconInset.toPx() }
                            Rect(
                                topLeft.x + iconInset - padding,
                                topLeft.y + iconInset - padding,
                                bottomRight.x - iconInset + padding,
                                bottomRight.y - iconInset + padding,
                            )
                        } else null
                    } else null

                    fun axisWindow(
                        collapsedMin: Float,
                        collapsedMax: Float,
                        expandedMax: Float,
                        lo: Float,
                        hi: Float,
                    ): Pair<Float, Float> {
                        // 轮廓从收起区域向展开区域线性外扩；返回这一轴刚碰到 / 完全盖住元素的进度。
                        val touch = maxOf(
                            if (hi < collapsedMin && collapsedMin > 0f) (collapsedMin - hi) / collapsedMin else 0f,
                            if (lo > collapsedMax && expandedMax > collapsedMax) {
                                (lo - collapsedMax) / (expandedMax - collapsedMax)
                            } else 0f,
                        )
                        val cover = maxOf(
                            if (lo < collapsedMin && collapsedMin > 0f) (collapsedMin - lo) / collapsedMin else 0f,
                            if (hi > collapsedMax && expandedMax > collapsedMax) {
                                (hi - collapsedMax) / (expandedMax - collapsedMax)
                            } else 0f,
                        )
                        return touch to cover
                    }

                    fun revealAlpha(bounds: Rect): Float {
                        val collapsed = revealCollapsedBounds ?: return 1f
                        val coordinates = revealCoordinates ?: return 1f
                        val (touchX, coverX) = axisWindow(
                            collapsed.left, collapsed.right, coordinates.size.width.toFloat(), bounds.left, bounds.right,
                        )
                        val (touchY, coverY) = axisWindow(
                            collapsed.top, collapsed.bottom, coordinates.size.height.toFloat(), bounds.top, bounds.bottom,
                        )
                        val touch = maxOf(touchX, touchY)
                        val fadeEnd = maxOf(
                            maxOf(coverX, coverY) + MenuRevealFadeTail,
                            touch + MenuRevealMinFade,
                        ).coerceAtMost(1f)
                        if (fadeEnd <= touch) return 1f
                        val fraction = ((boundsProgress - touch) / (fadeEnd - touch)).coerceIn(0f, 1f)
                        return fraction * fraction * (3f - 2f * fraction)
                    }

                    val revealWidth = revealCoordinates?.size?.width?.toFloat() ?: 0f
                    val revealGapPx = with(density) { MenuTileGap.toPx() }
                    val revealTileHeightPx = with(density) { MenuTileHeight.toPx() }
                    val revealTopPaddingPx = with(density) { MenuTopPadding.toPx() }
                    val revealHorizontalPaddingPx = with(density) { 14.dp.toPx() }
                    val revealTileWidthPx = (
                        (revealWidth - revealHorizontalPaddingPx * 2f - revealGapPx * 2f) / 3f
                    ).coerceAtLeast(0f)
                    val itemsEnabled = expanded && enabled && sheetProgress >= 1f
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp)
                            .padding(top = MenuTopPadding, bottom = MenuBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(MenuTileGap),
                    ) {
                        menuItems.chunked(3).forEachIndexed { rowIndex, rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(MenuTileGap),
                            ) {
                                rowItems.forEachIndexed { slot, item ->
                                    val tileTop = revealTopPaddingPx + rowIndex * (revealTileHeightPx + revealGapPx)
                                    val tileLeft = revealHorizontalPaddingPx + slot * (revealTileWidthPx + revealGapPx)
                                    val reveal = revealAlpha(
                                        Rect(tileLeft, tileTop, tileLeft + revealTileWidthPx, tileTop + revealTileHeightPx),
                                    )
                                    MenuTile(
                                        icon = item.icon,
                                        label = item.label,
                                        enabled = itemsEnabled && item.enabled,
                                        contentAlpha = (if (item.enabled) 1f else .38f) * reveal,
                                        modifier = Modifier.weight(1f),
                                        onClick = item.onClick,
                                    )
                                }
                                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                    if (onOpenWeb != null) {
                        val webBounds = openWebBoundsInWindow()
                        val coordinates = sheetCoordinates
                        val webTopLeft = if (webBounds != null && coordinates?.isAttached == true) {
                            coordinates.windowToLocal(webBounds.topLeft)
                        } else {
                            Offset.Unspecified
                        }
                        if (webTopLeft.isSpecified) {
                            val webActionEnabled = expanded && enabled && sheetProgress >= 1f
                            val webSizePx = with(density) { 48.dp.toPx() }
                            val webRevealAlpha = revealAlpha(
                                Rect(webTopLeft.x, webTopLeft.y, webTopLeft.x + webSizePx, webTopLeft.y + webSizePx),
                            )
                            val webButtonColors = IconButtonDefaults.iconButtonColors()
                            IconButton(
                                onClick = onOpenWeb,
                                enabled = webActionEnabled,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset {
                                        IntOffset(webTopLeft.x.roundToInt(), webTopLeft.y.roundToInt())
                                    }
                                    .size(48.dp)
                                    .graphicsLayer { alpha = webRevealAlpha }
                                    .then(
                                        if (webActionEnabled) Modifier.semantics { contentDescription = webLabel }
                                        else Modifier.clearAndSetSemantics {},
                                    ),
                                colors = webButtonColors.copy(disabledContentColor = webButtonColors.contentColor),
                            ) {
                                Icon(AppIcon.Globe.imageVector, contentDescription = null, modifier = Modifier.size(28.dp))
                            }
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
