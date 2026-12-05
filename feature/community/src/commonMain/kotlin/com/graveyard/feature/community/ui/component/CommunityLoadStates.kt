package com.graveyard.feature.community.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import com.graveyard.core.designsystem.icons.AppIcon
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_append_error
import yingdilite.feature.community.generated.resources.community_dismiss
import yingdilite.feature.community.generated.resources.community_empty
import yingdilite.feature.community.generated.resources.community_loading_more
import yingdilite.feature.community.generated.resources.community_no_more
import yingdilite.feature.community.generated.resources.community_retry

/** 首屏卡片流骨架屏：模拟 3 条置顶占位 + 排序条占位 + 帖子卡片占位。 */
@Composable
internal fun CommunitySkeletonScreen(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(PaddingValues(horizontal = 16.dp, vertical = 12.dp))
            .clearAndSetSemantics {},
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SkeletonBar(widthFraction = 0.82f, heightDp = 14)
                SkeletonBar(widthFraction = 0.74f, heightDp = 14)
                SkeletonBar(widthFraction = 0.66f, heightDp = 14)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Box(
                Modifier
                    .size(width = 64.dp, height = 16.dp)
                    .background(colors.surfaceContainerHigh, MaterialTheme.shapes.extraSmall),
            )
            Box(
                Modifier
                    .size(width = 64.dp, height = 16.dp)
                    .background(colors.surfaceContainerHigh, MaterialTheme.shapes.extraSmall),
            )
        }
        CommunityPostCardSkeleton(includeMedia = true)
        CommunityPostCardSkeleton(includeMedia = false)
        CommunityPostCardSkeleton(includeMedia = true)
    }
}

@Composable
private fun CommunityPostCardSkeleton(includeMedia: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHigh),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SkeletonBar(widthFraction = 0.38f, heightDp = 14)
                    SkeletonBar(widthFraction = 0.22f, heightDp = 10)
                }
            }
            if (includeMedia) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(MaterialTheme.shapes.medium)
                        .background(colors.surfaceContainerHigh),
                )
            } else {
                SkeletonBar(widthFraction = 0.88f, heightDp = 16)
                SkeletonBar(widthFraction = 0.96f, heightDp = 14)
                SkeletonBar(widthFraction = 0.62f, heightDp = 14)
            }
            SkeletonBar(widthFraction = 0.32f, heightDp = 14)
        }
    }
}

@Composable
private fun SkeletonBar(widthFraction: Float, heightDp: Int) {
    Box(
        Modifier
            .fillMaxWidth(widthFraction)
            .height(heightDp.dp)
            .background(
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.shapes.extraSmall,
            ),
    )
}

@Composable
internal fun CommunityErrorState(
    title: String,
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = if (compact) 12.dp else 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(
            onClick = onRetry,
            shape = MaterialTheme.shapes.small,
        ) {
            Icon(
                imageVector = AppIcon.Refresh.imageVector,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(stringResource(Res.string.community_retry))
        }
    }
}

/** 有已展示缓存帖子但下拉刷新失败时的常驻提示条，支持重试与手动关闭。 */
@Composable
internal fun CommunityRefreshFailureBar(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcon.Refresh.imageVector,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) {
                Text(stringResource(Res.string.community_retry))
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = AppIcon.Close.imageVector,
                    contentDescription = stringResource(Res.string.community_dismiss),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
internal fun CommunityEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = AppIcon.Community.imageVector,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(32.dp),
        )
        Text(
            text = stringResource(Res.string.community_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun CommunityPagingFooter(
    state: LoadState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        LoadState.Loading -> Row(
            modifier = modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Text(
                text = stringResource(Res.string.community_loading_more),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        is LoadState.Error -> CommunityErrorState(
            title = stringResource(Res.string.community_append_error),
            message = state.error.communityErrorMessage(),
            onRetry = onRetry,
            modifier = modifier,
            compact = true,
        )
        is LoadState.NotLoading -> if (state.endOfPaginationReached) {
            Box(
                modifier = modifier.fillMaxWidth().padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.community_no_more),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
