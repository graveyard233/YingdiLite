package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.icons.AppIcon
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_comments_fire_count
import yingdilite.feature.community.generated.resources.community_comments_hate
import yingdilite.feature.community.generated.resources.community_comments_to_top
import yingdilite.feature.community.generated.resources.community_tool_jump_comments
import yingdilite.feature.community.generated.resources.community_tool_menu_close
import yingdilite.feature.community.generated.resources.community_tool_menu_open
import yingdilite.feature.community.generated.resources.community_tool_open_web
import yingdilite.feature.community.generated.resources.community_tool_placeholder

private val MenuMotionEasing = CubicBezierEasing(.2f, .78f, .22f, 1f)

@Composable
internal fun CommunityPostBottomBarActions(
    likeNum: Int?,
    enabled: Boolean,
    visible: Boolean,
    collapsedFraction: Float,
    menuExpanded: Boolean,
    onFireClick: (() -> Unit)?,
    onToolsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown by animateFloatAsState(
        targetValue = if (visible || menuExpanded) 1f else 0f,
        animationSpec = tween(180, easing = MenuMotionEasing),
        label = "community bottom actions visibility",
    )
    val colors = MaterialTheme.colorScheme
    val likes = likeNum?.toString() ?: "—"
    val fireDescription = stringResource(Res.string.community_comments_fire_count, likes)
    val openLabel = stringResource(Res.string.community_tool_menu_open)
    val closeLabel = stringResource(Res.string.community_tool_menu_close)
    val menuProgress by animateFloatAsState(
        targetValue = if (menuExpanded) 1f else 0f,
        animationSpec = tween(430, easing = MenuMotionEasing),
        label = "community tool icon rotation",
    )
    Box(modifier.fillMaxWidth().height(CommunityPostBottomBarHeight)) {
        Row(
            modifier = Modifier.align(Alignment.Center)
                .widthIn(max = 406.dp).fillMaxWidth().padding(horizontal = 8.dp)
                .graphicsLayer {
                    alpha = shown
                    translationY = CommunityPostBottomBarHeight.toPx() * collapsedFraction.coerceIn(0f, 1f)
                }
                .then(if (visible || menuExpanded) Modifier else Modifier.clearAndSetSemantics {}),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = { onFireClick?.invoke() },
                enabled = enabled && visible && onFireClick != null,
                modifier = Modifier.widthIn(min = 48.dp, max = 80.dp).height(48.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = fireDescription
                        selected = false
                    },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.onSurfaceVariant),
            ) {
                Icon(AppIcon.Fire.imageVector, contentDescription = null, modifier = Modifier.size(24.dp))
                Text(likes, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    enabled: Boolean,
    onDismiss: () -> Unit,
    onReturnToTop: () -> Unit,
    onJumpToComments: () -> Unit,
    onOpenWeb: () -> Unit,
    onHateClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val transition = updateTransition(targetState = expanded, label = "community post tools menu")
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
                    .clickable(enabled = expanded, onClick = onDismiss),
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
                        label = stringResource(Res.string.community_comments_to_top),
                        enabled = expanded && enabled,
                        contentAlpha = contentAlpha,
                        modifier = Modifier.weight(1f),
                    ) { onDismiss(); onReturnToTop() }
                    MenuTile(
                        icon = AppIcon.Comment,
                        label = stringResource(Res.string.community_tool_jump_comments),
                        enabled = expanded && enabled,
                        contentAlpha = contentAlpha,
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
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    MenuTile(
                        icon = AppIcon.ThumbDown,
                        label = stringResource(Res.string.community_comments_hate),
                        enabled = expanded && enabled && onHateClick != null,
                        contentAlpha = contentAlpha,
                        modifier = Modifier.weight(1f),
                        onClick = { onHateClick?.let { onDismiss(); it() } },
                    )
                    repeat(3) { index ->
                        MenuTile(
                            icon = AppIcon.Add,
                            label = stringResource(Res.string.community_tool_placeholder),
                            enabled = false,
                            contentAlpha = contentAlpha,
                            modifier = Modifier.weight(1f),
                        ) { }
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
