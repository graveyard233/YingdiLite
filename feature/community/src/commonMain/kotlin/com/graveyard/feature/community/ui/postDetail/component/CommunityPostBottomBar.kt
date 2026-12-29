package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.BottomAppBarScrollBehavior
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FlexibleBottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.component.contentsearch.ContentSearchBarHeight
import com.graveyard.core.designsystem.component.contentsearch.contentReadingActionsAlpha
import com.graveyard.core.designsystem.component.contentsearch.contentSearchActionFade
import com.graveyard.core.designsystem.component.CountActionContent
import com.graveyard.core.designsystem.component.VoteCooldownIcon
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_comments_fire_count
import yingdilite.feature.community.generated.resources.community_comments_hate
import yingdilite.feature.community.generated.resources.community_comments_write_short

internal val CommunityPostBottomBarHeight = ContentSearchBarHeight

/** 右侧叠加层（收藏 + 工具菜单）占用的宽度，主栏用等宽占位把正文动作让开。 */
internal val CommunityPostBottomBarActionsWidth = 96.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CommunityPostBottomBar(
    likeNum: Int?,
    liked: Boolean,
    hated: Boolean,
    enabled: Boolean,
    isVoteCoolingDown: Boolean,
    voteCooldownProgress: () -> Float,
    onWriteCommentClick: (() -> Unit)?,
    onFireClick: (() -> Unit)?,
    onHateClick: (() -> Unit)?,
    scrollBehavior: BottomAppBarScrollBehavior?,
    searchProgress: Float = 0f,
    morphInput: Boolean = false,
    searchWidth: Int = 0,
) {
    val visible = (scrollBehavior?.state?.collapsedFraction ?: 0f) < 1f
    val interactive = enabled && visible
    val actionsAlpha = contentReadingActionsAlpha(searchProgress)
    val likes = likeNum?.toString() ?: "—"
    val fireDescription = stringResource(Res.string.community_comments_fire_count, likes)
    val hateDescription = stringResource(Res.string.community_comments_hate)
    FlexibleBottomAppBar(
        modifier = Modifier.fillMaxWidth().then(if (visible) Modifier else Modifier.clearAndSetSemantics {}),
        expandedHeight = CommunityPostBottomBarHeight,
        horizontalArrangement = Arrangement.Center,
        contentPadding = PaddingValues(0.dp),
        windowInsets = WindowInsets(0, 0, 0, 0),
        scrollBehavior = scrollBehavior,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val compact = maxWidth < 360.dp || LocalDensity.current.fontScale > 1.3f
            val gutter = if (compact) 8.dp else 16.dp
            val gap = if (compact) 0.dp else 4.dp
            val colors = MaterialTheme.colorScheme
            val fieldColor = if (morphInput) Color.Transparent else colors.surfaceContainerLow
            val fireTint = if (liked) colors.error else colors.onSurfaceVariant
            val hateTint = colors.onSurfaceVariant
            Row(
                modifier = Modifier.widthIn(max = 406.dp).fillMaxWidth().padding(horizontal = gutter),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { onWriteCommentClick?.invoke() },
                    enabled = interactive && onWriteCommentClick != null,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).padding(vertical = 3.5.dp)
                        .drawBehind {
                            if (morphInput) {
                                val target = if (searchWidth > 0) searchWidth.toFloat() else size.width
                                val width = size.width + (target - size.width) * searchProgress
                                val height = size.height + (44.dp.toPx() - size.height) * searchProgress
                                drawRoundRect(
                                    color = colors.surfaceContainerLow,
                                    topLeft = androidx.compose.ui.geometry.Offset(0f, (size.height - height) / 2),
                                    size = Size(width, height),
                                    cornerRadius = CornerRadius(16.dp.toPx()),
                                )
                            }
                        }
                        .graphicsLayer { alpha = actionsAlpha },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = fieldColor,
                        contentColor = colors.onSurfaceVariant,
                        disabledContainerColor = fieldColor,
                        disabledContentColor = colors.onSurfaceVariant,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                ) {
                    Icon(AppIcon.Edit.imageVector, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.community_comments_write_short), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.weight(1f))
                }
                TextButton(
                    onClick = { onFireClick?.invoke() },
                    enabled = interactive && onFireClick != null,
                    modifier = Modifier.widthIn(min = 48.dp, max = 80.dp).heightIn(min = 48.dp)
                        .contentSearchActionFade(actionsAlpha)
                        .semantics(mergeDescendants = true) {
                            contentDescription = fireDescription
                            selected = liked
                        },
                    // TextButton 默认用 primary；未点火时跟底栏其他图标一致。
                    colors = ButtonDefaults.textButtonColors(contentColor = fireTint),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                ) {
                    CountActionContent(
                        icon = if (liked) AppIcon.FireFill else AppIcon.Fire,
                        count = likes,
                        voteCoolingDown = isVoteCoolingDown,
                        cooldownProgress = voteCooldownProgress,
                        activeTint = fireTint,
                        disabledTint = fireTint.copy(alpha = fireTint.alpha * 0.38f),
                    )
                }
                IconButton(
                    onClick = { onHateClick?.invoke() },
                    enabled = interactive && onHateClick != null,
                    modifier = Modifier.size(48.dp).contentSearchActionFade(actionsAlpha).semantics { selected = hated },
                    colors = IconButtonDefaults.iconButtonColors(contentColor = colors.onSurfaceVariant),
                ) {
                    VoteCooldownIcon(
                        icon = if (hated) AppIcon.ThumbDownFill else AppIcon.ThumbDown,
                        isCoolingDown = isVoteCoolingDown,
                        progress = voteCooldownProgress,
                        activeTint = hateTint,
                        disabledTint = hateTint.copy(alpha = hateTint.alpha * 0.38f),
                        contentDescription = hateDescription,
                    )
                }
                Spacer(Modifier.width(CommunityPostBottomBarActionsWidth))
            }
        }
    }
}

@Preview(name = "Compact 360dp", widthDp = 360, showBackground = true, locale = "zh")
@Preview(name = "Wide 600dp", widthDp = 600, showBackground = true, locale = "zh")
@Preview(name = "Large Font 1.5x", widthDp = 360, fontScale = 1.5f, showBackground = true, locale = "zh")
@Composable
private fun CommunityPostBottomBarPreview() {
    CommunityPostBottomBarPreviewContent(
        likeNum = 2_340,
        liked = false,
        hated = false,
        collected = false,
        enabled = true,
    )
}

@Preview(name = "Liked and saved", widthDp = 360, showBackground = true, locale = "zh")
@Composable
private fun CommunityPostBottomBarLikedPreview() {
    CommunityPostBottomBarPreviewContent(
        likeNum = 2_340,
        liked = true,
        hated = false,
        collected = true,
        enabled = true,
    )
}

@Preview(name = "Hated", widthDp = 360, showBackground = true, locale = "zh")
@Composable
private fun CommunityPostBottomBarHatedPreview() {
    CommunityPostBottomBarPreviewContent(
        likeNum = 2_340,
        liked = false,
        hated = true,
        collected = false,
        enabled = true,
    )
}

@Preview(name = "Disabled", widthDp = 360, showBackground = true, locale = "zh")
@Composable
private fun CommunityPostBottomBarDisabledPreview() {
    CommunityPostBottomBarPreviewContent(
        likeNum = 2_340,
        liked = false,
        hated = false,
        collected = false,
        enabled = false,
    )
}

@Preview(name = "Empty counts", widthDp = 360, showBackground = true, locale = "zh")
@Composable
private fun CommunityPostBottomBarEmptyPreview() {
    CommunityPostBottomBarPreviewContent(
        likeNum = null,
        liked = false,
        hated = false,
        collected = false,
        enabled = true,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommunityPostBottomBarPreviewContent(
    likeNum: Int?,
    liked: Boolean,
    hated: Boolean,
    collected: Boolean,
    enabled: Boolean,
) {
    AppTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(BottomAppBarDefaults.containerColor),
            contentAlignment = Alignment.BottomCenter,
        ) {
            CommunityPostBottomBar(
                likeNum = likeNum,
                liked = liked,
                hated = hated,
                enabled = enabled,
                isVoteCoolingDown = false,
                voteCooldownProgress = { 1f },
                onWriteCommentClick = {},
                onFireClick = {},
                onHateClick = {},
                scrollBehavior = null,
            )
            CommunityPostBottomBarActions(
                collected = collected,
                enabled = enabled,
                visible = true,
                collapsedFraction = 0f,
                menuExpanded = false,
                menuTransition = rememberPostToolsTransition(expanded = false, backProgress = null),
                onFavoriteClick = {},
                onToolsClick = {},
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
