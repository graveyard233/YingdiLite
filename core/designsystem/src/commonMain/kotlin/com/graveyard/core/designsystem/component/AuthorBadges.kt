package com.graveyard.core.designsystem.component

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

// 站点徽章图为 136×35（链接里的 `w_136,h_35`），固定比例可让图片加载前后占位不变、不跳动。
private const val BadgeAspectRatio = 136f / 35f

/**
 * 作者徽章条：按原顺序横排 `badge_json` 里的徽章图片。
 *
 * 每枚徽章按固定高度、固定比例占位；可用宽度不够时只显示能完整放下的前几枚，
 * 其余整枚不显示，不换行、不缩放、不截半。[urls] 为空时不渲染任何内容。
 *
 * 徽章只是装饰（接口没有徽章名称），因此不提供无障碍描述。
 */
@Composable
fun AuthorBadges(
    urls: List<String>,
    modifier: Modifier = Modifier,
    badgeHeight: Dp = 16.dp,
    spacing: Dp = 4.dp,
) {
    if (urls.isEmpty()) return
    Layout(
        content = {
            urls.forEach { url ->
                key(url) {
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        modifier = Modifier.height(badgeHeight).aspectRatio(BadgeAspectRatio),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        // 徽章按自身尺寸测量，不受可用宽度挤压；随后从左往右只保留能完整放下的徽章，
        // 第一枚放不下的及其后面的都不放置，因此不会出现半截图片。
        val gap = spacing.roundToPx()
        val maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth else Int.MAX_VALUE
        val placeables = buildList {
            var width = 0
            for (measurable in measurables) {
                val placeable = measurable.measure(Constraints())
                val next = if (isEmpty()) placeable.width else width + gap + placeable.width
                if (next > maxWidth) break
                width = next
                add(placeable)
            }
        }
        val contentWidth = placeables.sumOf { it.width } + gap * (placeables.size - 1).coerceAtLeast(0)
        val contentHeight = placeables.maxOfOrNull { it.height } ?: 0
        layout(
            width = contentWidth.coerceIn(constraints.minWidth, constraints.maxWidth),
            height = contentHeight.coerceIn(constraints.minHeight, constraints.maxHeight),
        ) {
            var x = 0
            placeables.forEach { placeable ->
                placeable.placeRelative(x, (contentHeight - placeable.height) / 2)
                x += placeable.width + gap
            }
        }
    }
}

/**
 * 作者名一行：`昵称 · 标签（等级、管理员等）· 徽章条`。
 *
 * 宽度分配优先级：标签按自身宽度先占位，昵称拿剩下的宽度（过长时由昵称自身省略），
 * 徽章条只使用最后剩余的宽度，只显示其中能完整放下的徽章。这样徽章再多也不会挤掉昵称和等级。
 *
 * [name] 应是单个可省略的文本（`maxLines = 1` + `TextOverflow.Ellipsis`），不要再给它加 `weight`。
 * [tags] 中每个子项按出现顺序排在昵称后面，不渲染内容的子项不占位、不留间距。
 */
@Composable
fun AuthorNameLine(
    badges: List<String>,
    modifier: Modifier = Modifier,
    spacing: Dp = 6.dp,
    tags: @Composable () -> Unit = {},
    name: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(name, tags, { AuthorBadges(urls = badges) }),
        modifier = modifier,
    ) { (nameMeasurables, tagMeasurables, badgeMeasurables), constraints ->
        val gap = spacing.roundToPx()
        val bounded = constraints.hasBoundedWidth
        val maxWidth = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)

        val tagPlaceables = tagMeasurables.map { it.measure(loose) }
        val tagsWidth = tagPlaceables.sumOf { it.width + gap }

        // Unbounded width must stay Constraints.Infinity; subtracting from it yields an invalid size.
        val nameMax = if (bounded) (maxWidth - tagsWidth).coerceAtLeast(0) else Constraints.Infinity
        val namePlaceables = nameMeasurables.map { it.measure(loose.copy(maxWidth = nameMax)) }
        val nameWidth = namePlaceables.sumOf { it.width }

        val usedWidth = nameWidth + tagsWidth
        val badgeAvailable = if (bounded) maxWidth - usedWidth - gap else Constraints.Infinity
        val badgePlaceables = if (badgeAvailable > 0) {
            badgeMeasurables.map { it.measure(loose.copy(maxWidth = badgeAvailable)) }
        } else {
            emptyList()
        }
        val badgesWidth = badgePlaceables.sumOf { it.width }

        val contentWidth = usedWidth + if (badgesWidth > 0) gap + badgesWidth else 0
        val all = namePlaceables + tagPlaceables + badgePlaceables
        val contentHeight = all.maxOfOrNull { it.height } ?: 0

        layout(
            width = contentWidth.coerceIn(constraints.minWidth, constraints.maxWidth),
            height = contentHeight.coerceIn(constraints.minHeight, constraints.maxHeight),
        ) {
            var x = 0
            namePlaceables.forEach {
                it.placeRelative(x, (contentHeight - it.height) / 2)
                x += it.width
            }
            tagPlaceables.forEach {
                x += gap
                it.placeRelative(x, (contentHeight - it.height) / 2)
                x += it.width
            }
            if (badgesWidth > 0) {
                x += gap
                badgePlaceables.forEach {
                    it.placeRelative(x, (contentHeight - it.height) / 2)
                    x += it.width
                }
            }
        }
    }
}
