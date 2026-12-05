package com.graveyard.feature.community.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.graveyard.core.designsystem.icons.AppIcon

/**
 * 社区图片组件：底层固定为 `surfaceContainerHigh` + 居中线性图片图标，
 * 图片为空、加载中或加载失败时均展示规范占位。
 */
@Composable
internal fun CommunityImage(
    url: String,
    modifier: Modifier = Modifier,
    placeholderIconSize: Dp = 24.dp,
    iconAlignment: Alignment = Alignment.Center,
) {
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clearAndSetSemantics {},
        contentAlignment = iconAlignment,
    ) {
        Icon(
            imageVector = AppIcon.Image.imageVector,
            contentDescription = null,
            modifier = Modifier.size(placeholderIconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
        )
        if (url.isNotBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
internal fun CommunityAvatar(
    url: String,
    username: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
) {
    val colors = MaterialTheme.colorScheme
    val initial = username.trim().firstOrNull()?.uppercaseChar()?.toString()
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.primaryFixed)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (initial != null) {
            Text(
                text = initial,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onPrimaryFixedVariant,
                maxLines = 1,
            )
        } else {
            Icon(
                imageVector = AppIcon.AccountCircle.imageVector,
                contentDescription = null,
                modifier = Modifier.size(size * 0.65f),
                tint = colors.onPrimaryFixedVariant,
            )
        }
        if (url.isNotBlank()) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
