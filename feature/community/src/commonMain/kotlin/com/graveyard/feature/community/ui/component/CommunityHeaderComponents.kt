package com.graveyard.feature.community.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import yingdilite.feature.community.generated.resources.community_sort_hint_created
import yingdilite.feature.community.generated.resources.community_sort_hint_hot
import yingdilite.feature.community.generated.resources.community_top_error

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
    onPostClick: (CommunityTopPost) -> Unit,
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
                    onClick = { onPostClick(post) },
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
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clickable(onClick = onClick)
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

/**
 * 方案 S-A 轻底线排序指示器栏：左侧「最新发布 / 热门讨论」圆角短底线 Tab，右侧排序状态提示。
 */
@Composable
internal fun CommunityOrderBar(
    order: CommunityPostOrder,
    onSelectOrder: (CommunityPostOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                OrderUnderlineTab(
                    label = stringResource(Res.string.community_latest),
                    selected = order == CommunityPostOrder.Created,
                    onClick = { onSelectOrder(CommunityPostOrder.Created) },
                )
                OrderUnderlineTab(
                    label = stringResource(Res.string.community_hot),
                    selected = order == CommunityPostOrder.Hot,
                    onClick = { onSelectOrder(CommunityPostOrder.Hot) },
                )
            }
            Row(
                modifier = Modifier.padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AppIcon.SwapVert.imageVector,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = colors.onSurfaceVariant,
                )
                Text(
                    text = if (order == CommunityPostOrder.Created) {
                        stringResource(Res.string.community_sort_hint_created)
                    } else {
                        stringResource(Res.string.community_sort_hint_hot)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))
    }
}

@Composable
private fun OrderUnderlineTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(onClick = onClick)
            .semantics {
                role = Role.Tab
                this.selected = selected
            }
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(
                    color = if (selected) colors.primary else colors.surface.copy(alpha = 0f),
                    shape = CircleShape,
                ),
        )
    }
}
