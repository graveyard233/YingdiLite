package com.graveyard.feature.community.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.takeOrElse
import com.graveyard.core.designsystem.component.AuthorLevelBadge
import com.graveyard.core.designsystem.component.AuthorNameLine
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.designsystem.theme.AppTheme
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.community.CommunityDeckRarityCounts
import com.graveyard.core.model.community.CommunityDeckSummary
import com.graveyard.core.model.community.CommunityPost
import com.graveyard.core.model.community.CommunityPostKind
import com.graveyard.core.model.community.CommunityPostVote
import com.graveyard.core.model.community.CommunityVoteOption
import com.graveyard.core.model.author.Author
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_article_badge
import yingdilite.feature.community.generated.resources.community_author_fallback
import yingdilite.feature.community.generated.resources.community_deck_copy
import yingdilite.feature.community.generated.resources.community_deck_dust
import yingdilite.feature.community.generated.resources.community_deck_fallback_name
import yingdilite.feature.community.generated.resources.community_more_images
import yingdilite.feature.community.generated.resources.community_pk_option_percent
import yingdilite.feature.community.generated.resources.community_pk_option_percent_right
import yingdilite.feature.community.generated.resources.community_pk_total_votes
import yingdilite.feature.community.generated.resources.community_pk_votes
import yingdilite.feature.community.generated.resources.community_pk_vs
import yingdilite.feature.community.generated.resources.community_qa_badge
import yingdilite.feature.community.generated.resources.community_rarity_common
import yingdilite.feature.community.generated.resources.community_rarity_epic
import yingdilite.feature.community.generated.resources.community_rarity_legendary
import yingdilite.feature.community.generated.resources.community_rarity_rare
import yingdilite.feature.community.generated.resources.community_tag_prefix
import yingdilite.feature.community.generated.resources.community_video_badge
import yingdilite.feature.community.generated.resources.community_view_deck
import yingdilite.feature.community.generated.resources.community_view_image

private const val PostTypeArticleLegacy = 12
private const val PostTypeRichArticle = 13
private const val PostTypeVideo = 14
private const val PostTypePkVote = 15
private const val PostTypeQa = 16

private const val InlineQaBadgeId = "qa_badge"
private const val QaBadgePaddingH = 6f
private const val QaBadgePaddingV = 1f
private const val QaBadgeGapDp = 6f
private const val QaBadgeBaselineFontSize = 11f
private const val MaxVisibleTags = 3
private const val MaxVisiblePostImages = 3

private val LegendaryLight = Color(0xFFF5A623)
private val EpicLight = Color(0xFFA855F7)
private val RareLight = Color(0xFF2575D8)
private val CommonLight = Color(0xFF7A828E)

private val LegendaryDark = Color(0xFFF5A623)
private val EpicDark = Color(0xFFE3B4FF)
private val RareDark = Color(0xFF9CC8FF)
private val CommonDark = Color(0xFF9AA1AC)

private val BannerTitleLight = Color(0xFFF7F9FF)
private val ScrimBase = Color(0xFF181C20)

@Composable
internal fun CommunityPostCard(
    post: CommunityPost,
    nowEpochSeconds: Long,
    onClick: (() -> Unit)?,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onDeckClick: (game: Game, deckId: Long) -> Unit,
    onCopyDeckCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val largeText = density.fontScale > 1.3f
    val isArticleBanner = post.kind == CommunityPostKind.RichText ||
        post.rawType == PostTypeArticleLegacy ||
        post.rawType == PostTypeRichArticle

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val wideLayout = maxWidth >= 520.dp
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
            color = colors.surfaceContainerLow,
            shape = MaterialTheme.shapes.large,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CommunityAuthorHeader(
                    author = post.author,
                    showTime = post.showTime,
                    nowEpochSeconds = nowEpochSeconds,
                )

                if (isArticleBanner) {
                    CommunityArticleBanner(
                        title = post.title,
                        coverUrl = post.cover.ifBlank { post.imageUrls.firstOrNull().orEmpty() },
                        wideLayout = wideLayout,
                        largeText = largeText,
                    )
                } else {
                    CommunityStandardPostBody(
                        post = post,
                        wideLayout = wideLayout,
                        largeText = largeText,
                        onImageClick = onImageClick,
                        onDeckClick = onDeckClick,
                        onCopyDeckCode = onCopyDeckCode,
                    )
                }

                CommunityPostFooter(
                    tags = post.tags,
                    likeNum = post.likeNum,
                    replyNum = post.replyNum,
                )
            }
        }
    }
}

/** 作者头部：`32dp` 头像 + 昵称 + `Lv.` 等级 + 相对发布时间（不展示 IP 属地）。 */
@Composable
internal fun CommunityAuthorHeader(
    author: Author,
    showTime: Long,
    nowEpochSeconds: Long,
) {
    val colors = MaterialTheme.colorScheme
    val displayName = author.username.trim().ifBlank {
        stringResource(Res.string.community_author_fallback)
    }
    val timeText = relativeCommunityTime(showTime, nowEpochSeconds)

    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CommunityAvatar(
            url = author.head,
            username = displayName,
            size = 32.dp,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            AuthorNameLine(
                badges = author.badges,
                tags = { AuthorLevelBadge(level = author.level) },
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (timeText != null) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * `type = 12 / 13` 社区文章纯 Banner 卡片：
 * 封面图 + 底部暗角遮罩 + 标题 + 右下角「社区文章」胶囊标签（不展示正文摘要）。
 */
@Composable
private fun CommunityArticleBanner(
    title: String,
    coverUrl: String,
    wideLayout: Boolean,
    largeText: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val darkTheme = isSystemInDarkTheme()
    val density = LocalDensity.current
    val aspect = if (wideLayout) 2.1f else (16f / 9f)
    val minBannerHeight = (156f * density.fontScale).dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium),
    ) {
        val calculatedHeight = maxOf(maxWidth / aspect, minBannerHeight)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(calculatedHeight),
        ) {
            CommunityImage(
                url = coverUrl,
                modifier = Modifier.fillMaxSize(),
                placeholderIconSize = 28.dp,
                iconAlignment = Alignment.TopCenter,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to ScrimBase.copy(alpha = 0.04f),
                            0.48f to ScrimBase.copy(alpha = 0.48f),
                            1.0f to ScrimBase.copy(alpha = 0.92f),
                        ),
                    )
                    .padding(14.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                val badgeBg = if (darkTheme) colors.primaryFixed else colors.primaryContainer
                val badgeFg = if (darkTheme) colors.onPrimaryFixed else Color.White

                if (largeText && !wideLayout) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ArticleTypeBadge(backgroundColor = badgeBg, contentColor = badgeFg)
                        BannerHeadlineText(title = title, maxLines = 3)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            BannerHeadlineText(title = title, maxLines = if (largeText) 3 else 2)
                        }
                        ArticleTypeBadge(backgroundColor = badgeBg, contentColor = badgeFg)
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerHeadlineText(
    title: String,
    maxLines: Int,
) {
    if (title.isBlank()) return
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.45f),
                offset = Offset(0f, 1f),
                blurRadius = 3f,
            ),
        ),
        color = BannerTitleLight,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ArticleTypeBadge(
    backgroundColor: Color,
    contentColor: Color,
) {
    Row(
        modifier = Modifier
            .background(backgroundColor, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
//        Icon(
//            imageVector = AppIcon.News.imageVector,
//            contentDescription = null,
//            modifier = Modifier.size(14.dp),
//            tint = contentColor,
//        )
        Text(
            text = stringResource(Res.string.community_article_badge),
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
        )
    }
}

/** `type = 11 / 14 / 15 / 16 / 17` 卡片内容区。 */
@Composable
private fun CommunityStandardPostBody(
    post: CommunityPost,
    wideLayout: Boolean,
    largeText: Boolean,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onDeckClick: (game: Game, deckId: Long) -> Unit,
    onCopyDeckCode: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val titleMaxLines = if (largeText) 3 else 2
    val isQa = post.rawType == PostTypeQa
    val isVideo = post.rawType == PostTypeVideo || post.videoUrl.isNotBlank()

    if (post.title.isNotBlank()) {
        if (isQa) {
            CommunityQaTitle(
                title = post.title,
                maxLines = titleMaxLines,
            )
        } else {
            Text(
                text = post.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    if (post.summary.isNotBlank()) {
        Text(
            text = post.summary,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }

    when {
        isVideo -> CommunityVideoCover(
            coverUrl = post.cover.ifBlank { post.imageUrls.firstOrNull().orEmpty() },
            wideLayout = wideLayout,
        )
        post.imageUrls.isNotEmpty() -> CommunityPostImageGrid(
            urls = post.imageUrls,
            wideLayout = wideLayout,
            onImageClick = onImageClick,
        )
    }

    if (post.rawType == PostTypePkVote && post.voteOptions.size >= 2) {
        CommunityPkVoteBox(
            first = post.voteOptions[0],
            second = post.voteOptions[1],
        )
    }

    post.deck?.let { deck ->
        CommunityDeckPanel(
            deck = deck,
            largeText = largeText,
            onDeckClick = onDeckClick,
            onCopyCode = onCopyDeckCode,
        )
    }
}

@Composable
internal fun CommunityQaTitle(
    title: String,
    maxLines: Int,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val qaLabel = stringResource(Res.string.community_qa_badge)
    val badgeStyle = MaterialTheme.typography.labelSmall
    val titleStyle = MaterialTheme.typography.titleMedium
    val measurer = rememberTextMeasurer()
    val annotated = remember(qaLabel, title) {
        buildAnnotatedString {
            appendInlineContent(InlineQaBadgeId, "[$qaLabel]")
            append(title)
        }
    }
    // 占位宽度 = 角标实测文字宽 + 左右内边距 + 与标题的间距，再换算成外层标题字号的 em，
    // 避免旧公式（按字符数 ×1.15em 估）在中英文下都偏宽、把标题顶得很远。
    val badgeWidthEm = remember(qaLabel, badgeStyle, titleStyle, measurer, density) {
        val textWidthPx = measurer.measure(
            text = qaLabel,
            style = badgeStyle,
            maxLines = 1,
            softWrap = false,
        ).size.width
        val chipWidthDp = with(density) {
            textWidthPx.toDp() + (QaBadgePaddingH * 2 + QaBadgeGapDp).dp
        }
        val titleFontSizeDp = with(density) { titleStyle.fontSize.toDp() }
        (chipWidthDp / titleFontSizeDp).em
    }
    val inlineContent = remember(qaLabel, badgeStyle, badgeWidthEm) {
        mapOf(
            InlineQaBadgeId to InlineTextContent(
                Placeholder(
                    width = badgeWidthEm,
                    height = 1.35.em,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
                ),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    QaBadge(fontSize = badgeStyle.fontSize)
                }
            },
        )
    }
    Text(
        text = annotated,
        inlineContent = inlineContent,
        style = titleStyle,
        color = colors.onSurface,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * 详情页 TopAppBar 标题（`type = 16`）：
 * 标题 `Text` 不设置 `style` / `color`，完整继承 AppBar 下发的 `LocalTextStyle`
 * （展开 `headlineMedium`、折叠 `titleLarge`）与 `LocalContentColor`，与其它类型帖子标题排版一致；
 * 仅在标题前放一个问答角标，角标字号按标题字号折算并夹在 11sp~14sp（展开 14sp / 折叠 11sp）。
 */
@Composable
internal fun CommunityQaTopBarTitle(
    title: String,
    maxLines: Int,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val titleFontSize = LocalTextStyle.current.fontSize.takeOrElse { 24.sp }
    // 角标不跟随折叠等比缩小：本项目 titleLarge 只有 18sp，×0.5 = 9sp 太小，
    // 因此夹在 labelSmall(11sp)~14sp：展开 headlineMedium 24sp → 14sp，折叠 titleLarge 18sp → 11sp（与卡片内角标同尺寸）。
    val badgeFontSize = if (titleFontSize.isSp) {
        (titleFontSize.value * 0.6f).coerceIn(11f, 14f).sp
    } else {
        MaterialTheme.typography.labelSmall.fontSize
    }
    val badgeGap = with(density) { badgeFontSize.toDp() * 0.4f }

    Row(modifier = modifier) {
        QaBadge(
            fontSize = badgeFontSize,
            modifier = Modifier.alignByBaseline().padding(end = badgeGap),
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 问答角标（卡片内联版与详情页 AppBar 版共用同一份视觉，仅字号不同）。 */
@Composable
private fun QaBadge(
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    // 内边距以 labelSmall(11sp) 为基准等比缩放，卡片内（11sp）保持 6dp / 1dp 不变。
    val scale = if (fontSize.isSp) fontSize.value / QaBadgeBaselineFontSize else 1f
    Text(
        text = stringResource(Res.string.community_qa_badge),
        modifier = modifier
            .background(colors.tertiaryFixed, MaterialTheme.shapes.extraSmall)
            .padding(
                horizontal = (QaBadgePaddingH * scale).dp,
                vertical = (QaBadgePaddingV * scale).dp,
            ),
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = fontSize,
            lineHeight = fontSize * 1.25f,
        ),
        color = colors.onTertiaryFixedVariant,
        maxLines = 1,
        softWrap = false,
    )
}

/** `type = 11 / 15 / 16 / 17` 配图：单张 16:9（宽屏限宽 420dp），多张取前 3 张网格并在第 3 张叠加 `+N` 遮罩。 */
@Composable
private fun CommunityPostImageGrid(
    urls: List<String>,
    wideLayout: Boolean,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
) {
    if (urls.size == 1) {
        CommunityPostImageCell(
            urls = urls,
            index = 0,
            onImageClick = onImageClick,
            modifier = Modifier
                .then(if (wideLayout) Modifier.widthIn(max = 420.dp) else Modifier)
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.medium),
        )
    } else {
        val visibleCount = minOf(urls.size, MaxVisiblePostImages)
        val cellAspect = if (wideLayout) (4f / 3f) else 1f
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(visibleCount) { index ->
                CommunityPostImageCell(
                    urls = urls,
                    index = index,
                    onImageClick = onImageClick,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(cellAspect)
                        .clip(MaterialTheme.shapes.small),
                )
            }
            repeat(MaxVisiblePostImages - visibleCount) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CommunityPostImageCell(
    urls: List<String>,
    index: Int,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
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
            placeholderIconSize = if (urls.size == 1) 24.dp else 20.dp,
        )
        val extraCount = urls.size - MaxVisiblePostImages
        if (index == MaxVisiblePostImages - 1 && extraCount > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.54f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.community_more_images, extraCount),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

/** `type = 14` 视频帖：16:9 裁切封面（宽屏限宽 460dp）+ 居中播放图标 + 右下角视频角标。 */
@Composable
internal fun CommunityVideoCover(
    coverUrl: String,
    wideLayout: Boolean,
) {
    Box(
        modifier = Modifier
            .then(if (wideLayout) Modifier.widthIn(max = 460.dp) else Modifier)
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center,
    ) {
        CommunityImage(
            url = coverUrl,
            modifier = Modifier.fillMaxSize(),
            placeholderIconSize = 28.dp,
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(ScrimBase.copy(alpha = 0.70f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcon.PlayArrow.imageVector,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = Color.White,
            )
        }
        Text(
            text = stringResource(Res.string.community_video_badge),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .background(ScrimBase.copy(alpha = 0.74f), MaterialTheme.shapes.extraSmall)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
        )
    }
}

/** `type = 15` PK 投票模块：只读双色占比条 + 取整百分比 + 票数对比。 */
@Composable
internal fun CommunityPkVoteBox(
    first: CommunityVoteOption,
    second: CommunityVoteOption,
    maxOptionLines: Int = 2,
) {
    val colors = MaterialTheme.colorScheme
    val (firstPct, secondPct) = calculatePkPercentages(first.voteCount, second.voteCount)
    val totalVotes = first.voteCount.coerceAtLeast(0) + second.voteCount.coerceAtLeast(0)
    // 保底最小权重，避免极端票比（如 2 vs 78）下窄侧色条完全消失。
    val firstWeight = firstPct.coerceAtLeast(4).toFloat()
    val secondWeight = secondPct.coerceAtLeast(4).toFloat()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        Res.string.community_pk_option_percent,
                        first.content,
                        firstPct,
                    ),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                    maxLines = maxOptionLines,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.community_pk_vs),
                    modifier = Modifier
                        .background(colors.surfaceContainerLowest, CircleShape)
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(
                        text = stringResource(
                            Res.string.community_pk_option_percent_right,
                            secondPct,
                            second.content,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.tertiary,
                        maxLines = maxOptionLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainerLowest),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    Modifier
                        .weight(firstWeight)
                        .fillMaxHeight()
                        .background(colors.primaryContainer),
                )
                Box(
                    Modifier
                        .weight(secondWeight)
                        .fillMaxHeight()
                        .background(colors.tertiaryContainer),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        Res.string.community_pk_votes,
                        formatCommunityCount(first.voteCount),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        Res.string.community_pk_total_votes,
                        formatCommunityCount(totalVotes),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        Res.string.community_pk_votes,
                        formatCommunityCount(second.voteCount),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * `type = 17` 卡组子面板（方案 S-3A）：
 * - 顶部：代表卡缩略图 + 卡组名 + 职业/模式/奥术之尘造价 + 右上「复制卡组」胶囊按钮（1.5x 字号下自动折行铺满）；
 * - 底部：传说 / 史诗 / 稀有 / 普通 四色圆点张数胶囊（FlowRow 自适应换行）。
 */
@Composable
internal fun CommunityDeckPanel(
    deck: CommunityDeckSummary,
    largeText: Boolean,
    onDeckClick: (game: Game, deckId: Long) -> Unit,
    onCopyCode: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val darkTheme = isSystemInDarkTheme()
    val deckName = deck.name.ifBlank {
        stringResource(Res.string.community_deck_fallback_name, deck.id)
    }
    val factionText = communityFactionLabel(deck.faction)
    val copyableCode = deck.code.trim()
    val game = deck.supportedGame()
    val deckClick = if (deck.id > 0L && game != null) {
        Modifier.clickable(onClickLabel = stringResource(Res.string.community_view_deck)) {
            onDeckClick(game, deck.id)
        }
    } else Modifier

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = colors.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().then(deckClick).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (largeText) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DeckHeaderInfoRow(
                        deck = deck,
                        deckName = deckName,
                        factionText = factionText,
                    )
                    if (copyableCode.isNotEmpty()) {
                        DeckCopyPillButton(
                            onClick = { onCopyCode(copyableCode) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        DeckHeaderInfoRow(
                            deck = deck,
                            deckName = deckName,
                            factionText = factionText,
                        )
                    }
                    if (copyableCode.isNotEmpty()) {
                        DeckCopyPillButton(onClick = { onCopyCode(copyableCode) })
                    }
                }
            }

            if (deck.rarityCounts.hasAny) {
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    RarityCountChip(
                        dotColor = if (darkTheme) LegendaryDark else LegendaryLight,
                        label = stringResource(
                            Res.string.community_rarity_legendary,
                            deck.rarityCounts.legendary,
                        ),
                    )
                    RarityCountChip(
                        dotColor = if (darkTheme) EpicDark else EpicLight,
                        label = stringResource(
                            Res.string.community_rarity_epic,
                            deck.rarityCounts.epic,
                        ),
                    )
                    RarityCountChip(
                        dotColor = if (darkTheme) RareDark else RareLight,
                        label = stringResource(
                            Res.string.community_rarity_rare,
                            deck.rarityCounts.rare,
                        ),
                    )
                    RarityCountChip(
                        dotColor = if (darkTheme) CommonDark else CommonLight,
                        label = stringResource(
                            Res.string.community_rarity_common,
                            deck.rarityCounts.common,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DeckHeaderInfoRow(
    deck: CommunityDeckSummary,
    deckName: String,
    factionText: String,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CommunityImage(
            url = deck.img,
            modifier = Modifier
                .size(44.dp)
                .clip(MaterialTheme.shapes.small),
            placeholderIconSize = 20.dp,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = deckName,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (factionText.isNotBlank()) {
                    DeckMetaBadge(text = factionText)
                }
                if (deck.format.isNotBlank()) {
                    DeckMetaBadge(text = deck.format)
                }
                deck.price?.let { dust ->
                    Row(
                        modifier = Modifier
                            .background(colors.tertiaryFixed, MaterialTheme.shapes.extraSmall)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = AppIcon.ArcaneDust.imageVector,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = colors.onTertiaryFixedVariant,
                        )
                        Text(
                            text = stringResource(
                                Res.string.community_deck_dust,
                                formatCommunityDust(dust),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onTertiaryFixedVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckMetaBadge(text: String) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        modifier = Modifier
            .background(colors.surfaceContainerLowest, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelSmall,
        color = colors.onSurfaceVariant,
        maxLines = 1,
    )
}

@Composable
private fun DeckCopyPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 34.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Icon(
            imageVector = AppIcon.ContentCopy.imageVector,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(Res.string.community_deck_copy),
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}

@Composable
private fun RarityCountChip(
    dotColor: Color,
    label: String,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .background(colors.surfaceContainerLowest, CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(dotColor, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurface,
            maxLines = 1,
        )
    }
}

/** 卡片底栏：左侧 `#标签` 胶囊组（最多 3 个），右侧点火数与评论数。 */
@Composable
private fun CommunityPostFooter(
    tags: List<String>,
    likeNum: Int,
    replyNum: Int,
) {
    val colors = MaterialTheme.colorScheme
    val visibleTags = tags.take(MaxVisibleTags)

    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (visibleTags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                visibleTags.forEachIndexed { index, tag ->
                    Text(
                        text = stringResource(Res.string.community_tag_prefix, tag),
                        modifier = Modifier
                            .widthIn(max = 148.dp)
                            .background(colors.surfaceContainerHigh, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (index == 0) colors.primary else colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Spacer(Modifier.width(1.dp))
        }

        Row(
            modifier = Modifier.align(Alignment.CenterVertically),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MetricCounter(
                icon = AppIcon.Fire,
                countText = formatCommunityCount(likeNum),
            )
            MetricCounter(
                icon = AppIcon.Comment,
                countText = formatCommunityCount(replyNum),
            )
        }
    }
}

@Composable
private fun MetricCounter(
    icon: AppIcon,
    countText: String,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon.imageVector,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = colors.onSurfaceVariant,
        )
        Text(
            text = countText,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Preview(name = "Compact 360dp", widthDp = 360, showBackground = true, locale = "zh")
@Preview(name = "Wide 600dp", widthDp = 600, showBackground = true, locale = "zh")
@Preview(name = "Large Font 1.5x", widthDp = 360, fontScale = 1.5f, showBackground = true, locale = "zh")
@Composable
private fun CommunityPostCardPreview() {
    val now = 1_796_040_000L
    val articlePost = CommunityPost(
        id = 5834929L,
        author = Author(id = 1L, username = "营地编辑部", credits = 12_000L),
        title = "《暗喻幻想：ReFantazio》NS2版测评 聚集人心的力量迈向王者之路",
        summary = "由世嘉旗下ATLUS公司制作的角色扮演游戏...",
        kind = CommunityPostKind.RichText,
        rawType = 13,
        imageUrls = emptyList(),
        cover = "",
        videoUrl = "",
        tags = listOf("电子游戏"),
        replyNum = 64,
        likeNum = 215,
        deck = null,
        url = "wanxiu://innerlink?type=bbspost_richtext&id=5834929",
        showTime = now - 7_200L,
        ipHome = "浙江",
        vote = CommunityPostVote.None,
    )
    val deckPost = CommunityPost(
        id = 5812313L,
        author = Author(id = 2L, username = "白银之手教官", credits = 5_600L),
        title = "研发了一套报告骑，略有强度",
        summary = "你的解场是有限的，而我的报告源源不绝()",
        kind = CommunityPostKind.Deck,
        rawType = 17,
        imageUrls = emptyList(),
        cover = "",
        videoUrl = "",
        tags = listOf("套牌介绍区"),
        replyNum = 36,
        likeNum = 12_400,
        deck = CommunityDeckSummary(
            id = 100L,
            name = "报告骑",
            player = "白银之手教官",
            faction = "paladin",
            format = "狂野",
            deckType = "hearthstone",
            price = 10_660,
            goldPrice = null,
            rarityCounts = CommunityDeckRarityCounts(
                legendary = 5,
                epic = 6,
                rare = 15,
                common = 14,
            ),
            deckImg = "",
            img = "",
            imgCard = "",
            code = "AAEBAZ8FDu0Pg8cC",
            remark = "",
        ),
        url = "wanxiu://innerlink?type=bbspost_link&id=5812313",
        showTime = now - 10_800L,
        ipHome = "上海",
        vote = CommunityPostVote.None,
    )
    AppTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CommunityPostCard(
                post = articlePost,
                nowEpochSeconds = now,
                onClick = null,
                onImageClick = { _, _ -> },
                onDeckClick = { _, _ -> },
                onCopyDeckCode = {},
            )
            CommunityPostCard(
                post = deckPost,
                nowEpochSeconds = now,
                onClick = null,
                onImageClick = { _, _ -> },
                onDeckClick = { _, _ -> },
                onCopyDeckCode = {},
            )
        }
    }
}
