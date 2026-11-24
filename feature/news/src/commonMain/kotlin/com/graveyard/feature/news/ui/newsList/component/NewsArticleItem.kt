package com.graveyard.feature.news.ui.newsList.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.theme.AppTheme
import com.graveyard.core.model.news.NewsArticle
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.news_comments

@Composable
internal fun NewsArticleItem(
    article: NewsArticle,
    nowEpochSeconds: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    read: Boolean = false,
) {
    val label = article.tags.firstOrNull().orEmpty()
    val time = relativeNewsTime(article.showTime, nowEpochSeconds)
    val replies = commentCount(article.replyNum)
    val metadata = listOfNotNull(
        time,
        replies?.let { stringResource(Res.string.news_comments, it) },
    ).joinToString(" · ")
    val colors = MaterialTheme.colorScheme
    val dimTitle = read && !selected

    BoxWithConstraints {
        val compact = maxWidth < 400.dp || LocalDensity.current.fontScale > 1.3f
        val largeText = LocalDensity.current.fontScale > 1.3f
        val imageHeight = if (compact) 72.dp else 88.dp
        val imageWidth = imageHeight * (124f / 88f)
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(if (selected) colors.secondaryContainer else colors.surfaceContainerLowest)
                .clickable(onClick = onClick)
                .semantics(mergeDescendants = true) { this.selected = selected },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 112.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = imageHeight),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (dimTitle) FontWeight.Medium else null,
                        color = if (dimTitle) colors.onSurfaceVariant.copy(alpha = 0.82f) else colors.onSurface,
                        maxLines = if (largeText) 3 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.heightIn(min = 8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (label.isNotEmpty()) {
                            Text(
                                text = label,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .background(colors.primaryFixed, MaterialTheme.shapes.extraSmall)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onPrimaryFixedVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (metadata.isNotEmpty()) {
                            Text(
                                text = metadata,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                NewsImage(
                    url = article.cover,
                    modifier = Modifier
                        .size(width = imageWidth, height = imageHeight)
                        .clip(MaterialTheme.shapes.small),
                )
            }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))
        }
    }
}


@Preview(name = "Compact", widthDp = 360, showBackground = true, locale = "zh")
@Preview(name = "Wide", widthDp = 600, showBackground = true, locale = "zh")
@Preview(name = "Large font", widthDp = 360, fontScale = 1.5f, showBackground = true, locale = "zh")
@Preview(name = "Wide large font", widthDp = 600, fontScale = 1.5f, showBackground = true, locale = "zh")
@Composable
private fun NewsArticleItemPreview() {
    val article = NewsArticle(
        title = "新版本资讯速递",
        tags = listOf("炉石传说"),
        replyNum = "128",
        showTime = 1_700_000_000L,
    )
    AppTheme {
        Column {
            NewsArticleItem(
                article = article,
                nowEpochSeconds = 1_700_003_600L,
                onClick = {},
            )
            NewsArticleItem(
                article = article.copy(
                    title = "新版本卡牌与玩法前瞻：一起了解本次更新的重点内容和最新活动安排",
                ),
                nowEpochSeconds = 1_700_003_600L,
                onClick = {},
            )
        }
    }
}

@Composable
internal fun NewsArticlePlaceholder() {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics {},
    ) {
        val compact = maxWidth < 400.dp || LocalDensity.current.fontScale > 1.3f
        val imageHeight = if (compact) 72.dp else 88.dp
        val imageWidth = imageHeight * (124f / 88f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clearAndSetSemantics {},
        ) {
            val horizontalPadding = 16.dp.toPx()
            val verticalPadding = 12.dp.toPx()
            val gap = 12.dp.toPx()
            val imageHeightPx = imageHeight.toPx()
            val imageWidthPx = imageWidth.toPx()
            val contentWidth = size.width - horizontalPadding * 2f
            val textWidth = contentWidth - imageWidthPx - gap
            val skeletonColor = colors.surfaceContainerHigh
            val smallCorner = CornerRadius(4.dp.toPx())

            drawRoundRect(
                color = skeletonColor,
                topLeft = Offset(horizontalPadding, verticalPadding),
                size = Size(textWidth, 16.dp.toPx()),
                cornerRadius = smallCorner,
            )
            drawRoundRect(
                color = skeletonColor,
                topLeft = Offset(horizontalPadding, verticalPadding + 24.dp.toPx()),
                size = Size(textWidth * 0.7f, 16.dp.toPx()),
                cornerRadius = smallCorner,
            )

            val metadataTop = size.height - verticalPadding - 16.dp.toPx()
            drawRoundRect(
                color = skeletonColor,
                topLeft = Offset(horizontalPadding, metadataTop),
                size = Size(64.dp.toPx(), 16.dp.toPx()),
                cornerRadius = smallCorner,
            )
            drawRoundRect(
                color = skeletonColor,
                topLeft = Offset(horizontalPadding + 72.dp.toPx(), metadataTop + 2.dp.toPx()),
                size = Size(80.dp.toPx(), 12.dp.toPx()),
                cornerRadius = smallCorner,
            )
            drawRoundRect(
                color = skeletonColor,
                topLeft = Offset(
                    size.width - horizontalPadding - imageWidthPx,
                    (size.height - imageHeightPx) / 2f,
                ),
                size = Size(imageWidthPx, imageHeightPx),
                cornerRadius = CornerRadius(8.dp.toPx()),
            )
            drawLine(
                color = colors.outlineVariant.copy(alpha = 0.45f),
                start = Offset(0f, size.height - 0.5f),
                end = Offset(size.width, size.height - 0.5f),
            )
        }
    }
}
