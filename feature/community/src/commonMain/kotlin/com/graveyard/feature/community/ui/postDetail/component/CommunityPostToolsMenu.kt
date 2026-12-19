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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

private val MenuMotionEasing = CubicBezierEasing(.2f, .78f, .22f, 1f)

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
) {
    val shown by animateFloatAsState(
        targetValue = if (visible || menuExpanded) 1f else 0f,
        animationSpec = tween(180, easing = MenuMotionEasing),
        label = "community bottom actions visibility",
    )
    val colors = MaterialTheme.colorScheme
    val favoriteLabel = stringResource(Res.string.community_comments_favorite)
    val openLabel = stringResource(Res.string.community_tool_menu_open)
    val closeLabel = stringResource(Res.string.community_tool_menu_close)
    val menuProgress by menuTransition.animateFloat(
        transitionSpec = { tween(430, easing = MenuMotionEasing) },
        label = "community tool icon rotation",
    ) { if (it) 1f else 0f }
    BoxWithConstraints(modifier.fillMaxWidth().height(CommunityPostBottomBarHeight)) {
        val compact = maxWidth < 360.dp || LocalDensity.current.fontScale > 1.3f
        val gutter = if (compact) 8.dp else 16.dp
        Row(
            modifier = Modifier.align(Alignment.Center)
                .widthIn(max = 406.dp).fillMaxWidth().padding(horizontal = gutter)
                .graphicsLayer {
                    alpha = shown
                    translationY = CommunityPostBottomBarHeight.toPx() * collapsedFraction.coerceIn(0f, 1f)
                }
                .then(if (visible || menuExpanded) Modifier else Modifier.clearAndSetSemantics {}),
            horizontalArrangement = Arrangement.End,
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
            Box {
                IconButton(
                    onClick = onToolsClick,
                    enabled = enabled && (visible || menuExpanded),
                    modifier = Modifier.size(48.dp).semantics {
                        contentDescription = if (menuExpanded) closeLabel else openLabel
                        selected = menuExpanded
                    },
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcon.Filter.imageVector,
                            contentDescription = null,
                            modifier = Modifier.graphicsLayer {
                                rotationZ = 90f * menuProgress
                                alpha = 1f - menuProgress
                                scaleX = 1f - .35f * menuProgress
                                scaleY = 1f - .35f * menuProgress
                            },
                        )
                        Icon(
                            imageVector = AppIcon.Close.imageVector,
                            contentDescription = null,
                            modifier = Modifier.graphicsLayer {
                                rotationZ = -90f * (1f - menuProgress)
                                alpha = menuProgress
                                scaleX = .7f + .3f * menuProgress
                                scaleY = .7f + .3f * menuProgress
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CommunityPostToolsMenu(
    expanded: Boolean,
    transition: Transition<Boolean>,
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
    val sheetScale by transition.animateFloat(
        transitionSpec = { tween(if (targetState) 470 else 520, easing = MenuMotionEasing) },
        label = "sheet scale",
    ) { if (it) 1f else .22f }
    val sheetAlpha by transition.animateFloat(
        transitionSpec = {
            if (targetState) tween(300, easing = MenuMotionEasing)
            else tween(250, delayMillis = 130)
        },
        label = "sheet opacity",
    ) { if (it) 1f else 0f }
    val contentAlpha by transition.animateFloat(
        transitionSpec = { tween(170, easing = MenuMotionEasing) },
        label = "menu content opacity",
    ) { if (it) 1f else 0f }

    Box(modifier.fillMaxSize()) {
        if (expanded || scrimProgress > 0f) {
            Box(
                Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = .38f * scrimProgress))
                    .clickable(enabled = expanded && enabled, onClick = onDismiss),
            )
        }
        if (expanded || sheetAlpha > 0f) {
            Column(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .widthIn(max = 430.dp).fillMaxWidth()
                    .graphicsLayer {
                        scaleX = sheetScale
                        scaleY = sheetScale
                        alpha = sheetAlpha
                        transformOrigin = TransformOrigin(1f, 1f)
                    }
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(
                        start = 14.dp,
                        end = 14.dp,
                        top = 16.dp,
                        bottom = CommunityPostBottomBarHeight + 12.dp,
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    MenuTile(
                        icon = AppIcon.ToTop,
                        label = stringResource(Res.string.community_tool_return_to_body_top),
                        enabled = expanded && enabled,
                        contentAlpha = contentAlpha,
                        modifier = Modifier.weight(1f),
                    ) { onDismiss(); onReturnToTop() }
                    MenuTile(
                        icon = AppIcon.Comment,
                        label = stringResource(
                            if (commentsActionIsInline) Res.string.community_tool_jump_to_inline_comments
                            else Res.string.community_tool_return_to_comments_top,
                        ),
                        enabled = expanded && enabled && commentsActionEnabled,
                        contentAlpha = if (commentsActionEnabled) contentAlpha else contentAlpha * .38f,
                        modifier = Modifier.weight(1f),
                    ) { onDismiss(); onJumpToComments() }
                    MenuTile(
                        icon = AppIcon.ChevronRight,
                        label = stringResource(Res.string.community_tool_open_web),
                        enabled = expanded && enabled,
                        contentAlpha = contentAlpha,
                        modifier = Modifier.weight(1f),
                    ) { onDismiss(); onOpenWeb() }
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
        modifier = modifier.height(84.dp).graphicsLayer { alpha = contentAlpha },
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
