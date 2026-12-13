package com.graveyard.feature.community.ui.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.component.SwitcherOption
import com.graveyard.core.designsystem.component.TwoOptionSwitcher
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.model.community.CommunityPostOrder
import com.graveyard.core.model.community.CommunityTopPost
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_hot
import yingdilite.feature.community.generated.resources.community_latest
import yingdilite.feature.community.generated.resources.community_pinned
import yingdilite.feature.community.generated.resources.community_pinned_collapse
import yingdilite.feature.community.generated.resources.community_pinned_expand
import yingdilite.feature.community.generated.resources.community_retry
import yingdilite.feature.community.generated.resources.community_top_error

internal val CommunityListHorizontalPadding = 16.dp
internal const val PinnedDefaultVisibleCount = 3

/**
 * 版块置顶帖卡片：
 * - 纯文字无图、单行标题省略；
 * - 默认最多展示前 [PinnedDefaultVisibleCount]（3）条，超出时在底部展示展开/收起按钮。
 */
@Composable
internal fun CommunityPinnedSection(
    posts: List<CommunityTopPost>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onPostClick: ((CommunityTopPost) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (posts.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val hasExtra = posts.size > PinnedDefaultVisibleCount
    val visiblePosts = if (expanded || !hasExtra) {
        posts
    } else {
        posts.take(PinnedDefaultVisibleCount)
    }
    val hiddenCount = (posts.size - PinnedDefaultVisibleCount).coerceAtLeast(0)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            visiblePosts.forEachIndexed { index, post ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        color = colors.outlineVariant.copy(alpha = 0.45f),
                    )
                }
                CommunityPinnedRow(
                    title = post.title,
                    onClick = onPostClick?.let { open -> { open(post) } },
                )
            }
            if (hasExtra) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    color = colors.outlineVariant.copy(alpha = 0.45f),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClick = onToggleExpand)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (expanded) {
                            stringResource(Res.string.community_pinned_collapse)
                        } else {
                            stringResource(Res.string.community_pinned_expand, hiddenCount)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                    )
                    Icon(
                        imageVector = AppIcon.ExpandMore.imageVector,
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(if (expanded) 180f else 0f),
                        tint = colors.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun CommunityPinnedRow(
    title: String,
    onClick: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.community_pinned),
            modifier = Modifier
                .background(colors.primaryFixed, MaterialTheme.shapes.extraSmall)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onPrimaryFixedVariant,
            maxLines = 1,
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun CommunityPinnedErrorCard(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.community_top_error),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            TextButton(onClick = onRetry) {
                Text(stringResource(Res.string.community_retry))
            }
        }
    }
}

@Composable
internal fun CommunityOrderBar(
    order: CommunityPostOrder,
    isPinned: Boolean,
    onSelectOrder: (CommunityPostOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = modifier.fillMaxWidth().background(colors.surface)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = CommunityListHorizontalPadding),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // TODO: 左侧预留给后续的列表控件，功能确定后再添加。

            // 真机对比时只保留下面一个调用，A 为分段切换，B 为文字切换。
            // CommunitySegmentedOrderSwitcher(order, onSelectOrder) // A
            CommunityTextOrderSwitcher(order, onSelectOrder) // B
        }
        if (isPinned) {
            HorizontalDivider(
                modifier = Modifier.align(Alignment.BottomCenter),
                color = colors.outlineVariant.copy(alpha = 0.45f),
            )
        }
    }
}

@Composable
private fun CommunitySegmentedOrderSwitcher(
    order: CommunityPostOrder,
    onSelectOrder: (CommunityPostOrder) -> Unit,
) {
    TwoOptionSwitcher(
        first = SwitcherOption(
            CommunityPostOrder.Created,
            stringResource(Res.string.community_latest),
            AppIcon.Clock.imageVector,
        ),
        second = SwitcherOption(
            CommunityPostOrder.Hot,
            stringResource(Res.string.community_hot),
            AppIcon.Fire.imageVector,
        ),
        selected = order,
        onSelected = onSelectOrder,
        modifier = Modifier.width(IntrinsicSize.Max),
        compact = true,
        role = Role.RadioButton,
    )
}

@Composable
private fun CommunityTextOrderSwitcher(
    order: CommunityPostOrder,
    onSelectOrder: (CommunityPostOrder) -> Unit,
) {
    Row(
        modifier = Modifier.width(IntrinsicSize.Max).selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OrderTextOption(
            label = stringResource(Res.string.community_latest),
            selected = order == CommunityPostOrder.Created,
            onClick = { onSelectOrder(CommunityPostOrder.Created) },
            modifier = Modifier.weight(1f),
        )
        VerticalDivider(
            modifier = Modifier.height(14.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )
        OrderTextOption(
            label = stringResource(Res.string.community_hot),
            selected = order == CommunityPostOrder.Hot,
            onClick = { onSelectOrder(CommunityPostOrder.Hot) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun OrderTextOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val color by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
        animationSpec = tween(durationMillis = 180),
        label = "Community order text",
    )
    TextButton(
        onClick = { if (!selected) onClick() },
        modifier = modifier
            .height(36.dp)
            .sizeIn(minWidth = 60.dp)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
        colors = ButtonDefaults.textButtonColors(contentColor = color),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
