package com.graveyard.core.data.mapper

import com.graveyard.core.data.network.model.CommunityPostListItem
import com.graveyard.core.data.network.model.NewsArticleTag
import com.graveyard.core.data.network.model.CommunityTopPost as CommunityTopPostResponse
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.model.community.CommunityDeckSummary
import com.graveyard.core.model.community.CommunityPost
import com.graveyard.core.model.community.CommunityPostKind
import com.graveyard.core.model.community.CommunityPostVote
import com.graveyard.core.model.community.CommunityTopPost
import com.graveyard.core.model.news.NewsAuthor
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val embeddedJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

private val cleartextImageUrl = Regex("(?i)^http://")

internal fun CommunityPostListItem.toCommunityPost(): CommunityPost {
    if (post.id <= 0L) throw DataException(DataError.Parsing)
    return CommunityPost(
        id = post.id,
        author = NewsAuthor(
            id = author.id,
            username = author.username,
            head = author.head,
            credits = author.credits,
            badgeJson = author.badgeJson,
        ),
        title = post.title,
        summary = post.content,
        kind = communityPostKind(post.type),
        rawType = post.type,
        imageUrls = splitCommunityImageUrls(post.imgs),
        cover = post.cover,
        videoUrl = post.videoUrl,
        tags = parseCommunityTagLabels(post.tagJson),
        replyNum = post.replyNum,
        likeNum = post.likeNum,
        deck = parseCommunityDeckSummary(post.deckInfoJson),
        url = post.url,
        showTime = post.showTime,
        ipHome = post.ipHome,
        vote = when (user.action) {
            1 -> CommunityPostVote.Like
            2 -> CommunityPostVote.Hate
            else -> CommunityPostVote.None
        },
    )
}

internal fun CommunityTopPostResponse.toCommunityTopPost(): CommunityTopPost {
    if (id <= 0L) throw DataException(DataError.Parsing)
    return CommunityTopPost(
        id = id,
        title = title,
        kind = communityPostKind(type),
        rawType = type,
        url = url,
        cover = img,
    )
}

/** 类型取值见 `.docs/community/api.txt` 样本：11 普通帖、13 富文本帖、17 带卡组帖。 */
private fun communityPostKind(type: Int): CommunityPostKind = when (type) {
    11 -> CommunityPostKind.Link
    13 -> CommunityPostKind.RichText
    17 -> CommunityPostKind.Deck
    else -> CommunityPostKind.Other
}

/** `imgs` 用反引号分隔多张图片；明文 http 地址改为 https，和评论图片的处理一致。 */
private fun splitCommunityImageUrls(raw: String): List<String> =
    raw.split('`')
        .map(String::trim)
        .filter(String::isNotEmpty)
        .map { cleartextImageUrl.replaceFirst(it, "https://") }

/** 复用新闻 `tag_json` 的元素形状 `{"id": 17, "tag": "炉石传说"}`；解析失败降级为空列表。 */
private fun parseCommunityTagLabels(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        embeddedJson.decodeFromString<List<NewsArticleTag>>(raw)
            .map { it.label.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }.getOrDefault(emptyList())
}

/**
 * `deck_info_json` 的解析目标，只取列表卡片需要的字段。
 *
 * `clazzCount`、`rarityInfo`、`statistic` 等嵌套 JSON 字符串没有建模；
 * 卡组详情页通过 `CardRepository.getDeck` 按 [id] 另行拉取完整数据。
 */
@Serializable
private data class CommunityDeckInfo(
    val id: Long = 0L,
    val name: String = "",
    val player: String = "",
    val faction: String = "",
    val format: String = "",
    @SerialName("deckType")
    val deckType: String = "",
    val price: Int? = null,
    @SerialName("goldPrice")
    val goldPrice: Int? = null,
    @SerialName("deckImg")
    val deckImg: String = "",
    val img: String = "",
    @SerialName("imgCard")
    val imgCard: String = "",
    val code: String = "",
    val remark: String = "",
)

/** 空串表示没有卡组；解析失败或缺少卡组 id 时也返回 null，不让一条坏数据拖垮整页。 */
private fun parseCommunityDeckSummary(raw: String): CommunityDeckSummary? {
    if (raw.isBlank()) return null
    val info = runCatching { embeddedJson.decodeFromString<CommunityDeckInfo>(raw) }.getOrNull()
        ?: return null
    if (info.id <= 0L) return null
    return CommunityDeckSummary(
        id = info.id,
        name = info.name,
        player = info.player,
        faction = info.faction,
        format = info.format,
        deckType = info.deckType,
        price = info.price?.takeIf { it >= 0 },
        goldPrice = info.goldPrice?.takeIf { it >= 0 },
        deckImg = info.deckImg,
        img = info.img,
        imgCard = info.imgCard,
        code = info.code,
        remark = info.remark,
    )
}
