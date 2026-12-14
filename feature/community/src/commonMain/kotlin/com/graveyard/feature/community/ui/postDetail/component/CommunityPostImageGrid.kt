package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.graveyard.feature.community.ui.component.CommunityImage
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.*

/**
 * 原生帖子详情配图：1 张通栏保留完整比例，2 张双列，4 张 2×2，其余固定三列；
 * 网格缩略图统一 1:1 裁剪，完整展示全部图片并保持点击看图顺序。
 */
@Composable
internal fun CommunityPostImageGrid(
    urls: List<String>,
    onImageClick: (List<String>, Int) -> Unit,
) {
    if (urls.isEmpty()) return
    if (urls.size == 1) {
        AsyncImage(
            model = urls[0],
            contentDescription = stringResource(Res.string.community_view_image, 1, 1),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp, max = 640.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable { onImageClick(urls, 0) },
        )
        return
    }
    val columns = if (urls.size == 2 || urls.size == 4) 2 else 3
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        urls.chunked(columns).forEachIndexed { rowIndex, rowUrls ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowUrls.forEachIndexed { columnIndex, _ ->
                    CommunityPostImageCell(
                        urls = urls,
                        index = rowIndex * columns + columnIndex,
                        onImageClick = onImageClick,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(MaterialTheme.shapes.small),
                    )
                }
                repeat(columns - rowUrls.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CommunityPostImageCell(
    urls: List<String>,
    index: Int,
    onImageClick: (List<String>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(Res.string.community_view_image, index + 1, urls.size)
    Box(
        modifier = modifier
            .semantics(mergeDescendants = true) { contentDescription = description }
            .clickable { onImageClick(urls, index) },
    ) {
        CommunityImage(
            url = urls[index],
            modifier = Modifier.fillMaxSize(),
            placeholderIconSize = 20.dp,
        )
    }
}
