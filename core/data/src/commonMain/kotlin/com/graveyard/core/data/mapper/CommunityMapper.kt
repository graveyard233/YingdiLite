package com.graveyard.core.data.mapper

import com.graveyard.core.data.network.model.CommunityPostListItem
import com.graveyard.core.data.network.model.NewsArticleTag
import com.graveyard.core.data.network.model.CommunityTopPost as CommunityTopPostResponse
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.model.community.CommunityDeckRarityCounts
import com.graveyard.core.model.community.CommunityDeckSummary
import com.graveyard.core.model.community.CommunityPost
import com.graveyard.core.model.community.CommunityPostKind
import com.graveyard.core.model.community.CommunityPostVote
import com.graveyard.core.model.community.CommunityTopPost
import com.graveyard.core.model.community.CommunityVoteOption
import com.graveyard.core.model.news.NewsAuthor
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

private val embeddedJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

private val cleartextImageUrl = Regex("(?i)^http://")
private val communityImageSeparator = Regex("[;`]")
private val htmlBreakOrBlockEnd = Regex("(?i)<br\\s*/?>|</(?:p|div)\\s*>")
private val htmlTagPattern = Regex("<[^>]+>")
private val whitespaceRun = Regex("\\s+")

internal fun CommunityPostListItem.toCommunityPost(): CommunityPost {
    if (post.id <= 0L) throw DataException(DataError.Parsing)
    val sanitizedHead = author.head.trim().toHttpsImageUrl()
    return CommunityPost(
        id = post.id,
        author = NewsAuthor(
            id = author.id,
            username = author.username,
            head = sanitizedHead,
            credits = author.credits,
            badgeJson = author.badgeJson,
        ),
        title = post.title,
        summary = sanitizeCommunitySummary(post.content),
        kind = communityPostKind(post.type),
        rawType = post.type,
        imageUrls = splitCommunityImageUrls(post.imgs),
        cover = post.cover.trim().toHttpsImageUrl(),
        videoUrl = post.videoUrl.trim(),
        tags = parseCommunityTagLabels(post.tagJson),
        replyNum = post.replyNum,
        likeNum = post.likeNum,
        deck = parseCommunityDeckSummary(post.deckInfoJson),
        voteOptions = parseCommunityVoteOptions(post.voteOptionJson),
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
        cover = img.trim().toHttpsImageUrl(),
    )
}

/** 类型取值见 `.docs/community/list/post-content-format.md`：11 普通帖、13 富文本帖、17 带卡组帖，其余落入 [CommunityPostKind.Other] 并保留 `rawType`。 */
private fun communityPostKind(type: Int): CommunityPostKind = when (type) {
    11 -> CommunityPostKind.Link
    13 -> CommunityPostKind.RichText
    17 -> CommunityPostKind.Deck
    else -> CommunityPostKind.Other
}

private fun String.toHttpsImageUrl(): String =
    if (isEmpty()) "" else cleartextImageUrl.replaceFirst(this, "https://")

/** `imgs` 用反引号分隔多张图片，旧数据兼容分号；明文 http 地址改为 https。 */
internal fun splitCommunityImageUrls(raw: String): List<String> =
    raw.split(communityImageSeparator)
        .map(String::trim)
        .filter(String::isNotEmpty)
        .map(String::toHttpsImageUrl)

/** 清理列表摘要里可能夹带的 `<br>` 等轻量 HTML 片段，压缩为单段纯文本。 */
private fun sanitizeCommunitySummary(raw: String): String {
    if (raw.isBlank()) return ""
    if ('<' !in raw && '&' !in raw) return raw.trim()
    return raw
        .replace(htmlBreakOrBlockEnd, " ")
        .replace(htmlTagPattern, "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace(whitespaceRun, " ")
        .trim()
}

/** 复用新闻 `tag_json` 的元素形状 `{"id": 17, "tag": "炉石传说"}`；解析失败降级为空列表。 */
internal fun parseCommunityTagLabels(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
        embeddedJson.decodeFromString<List<NewsArticleTag>>(raw)
            .map { it.label.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }.getOrDefault(emptyList())
}

@Serializable
private data class CommunityVoteOptionDto(
    val id: Long = 0L,
    val faction: Int = 0,
    val content: String = "",
    val num: Int = 0,
)

/** 解析 `type = 15` 话题 PK 的固定双选项数组；不足两项或解析失败时返回空列表。 */
internal fun parseCommunityVoteOptions(raw: String): List<CommunityVoteOption> {
    if (raw.isBlank()) return emptyList()
    val options = runCatching {
        embeddedJson.decodeFromString<List<CommunityVoteOptionDto>>(raw)
    }.getOrNull() ?: return emptyList()
    if (options.size < 2) return emptyList()
    return options.take(2).mapIndexed { index, dto ->
        CommunityVoteOption(
            id = dto.id.takeIf { it > 0L } ?: (index + 1L),
            faction = dto.faction.takeIf { it > 0 } ?: (index + 1),
            content = dto.content.trim(),
            voteCount = dto.num.coerceAtLeast(0),
        )
    }.takeIf { list -> list.any { it.content.isNotEmpty() } }.orEmpty()
}

/**
 * `deck_info_json` 的解析目标，只取列表卡片需要的字段。
 *
 * `rarityInfo` 为嵌套 JSON 字符串，需二次解析出各稀有度张数；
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
    val build: Int? = null,
    @SerialName("goldPrice")
    val goldPrice: Int? = null,
    @SerialName("rarityInfo")
    val rarityInfo: String = "",
    @SerialName("deckImg")
    val deckImg: String = "",
    val img: String = "",
    @SerialName("imgCard")
    val imgCard: String = "",
    val code: String = "",
    val remark: String = "",
)

private fun parseRarityCounts(raw: String): CommunityDeckRarityCounts {
    if (raw.isBlank()) return CommunityDeckRarityCounts()
    val obj = runCatching { embeddedJson.parseToJsonElement(raw) as? JsonObject }.getOrNull()
        ?: return CommunityDeckRarityCounts()
    fun countOf(vararg keys: String): Int = keys.sumOf { key ->
        ((obj[key] as? JsonPrimitive)?.intOrNull ?: 0).coerceAtLeast(0)
    }
    return CommunityDeckRarityCounts(
        legendary = countOf("传说", "legendary", "Legendary"),
        epic = countOf("史诗", "epic", "Epic"),
        rare = countOf("稀有", "rare", "Rare"),
        common = countOf("普通", "免费", "基本", "common", "Common", "free", "basic"),
    )
}

/** 空串表示没有卡组；解析失败或缺少有效标识时返回 null，不让一条坏数据拖垮整页。 */
internal fun parseCommunityDeckSummary(raw: String): CommunityDeckSummary? {
    if (raw.isBlank()) return null
    val info = runCatching { embeddedJson.decodeFromString<CommunityDeckInfo>(raw) }.getOrNull()
        ?: return null
    if (info.id <= 0L && info.name.isBlank() && info.code.isBlank()) return null
    val resolvedPrice = (info.price ?: info.build)?.takeIf { it >= 0 }
    return CommunityDeckSummary(
        id = info.id,
        name = info.name.trim(),
        player = info.player.trim(),
        faction = info.faction.trim(),
        format = info.format.trim(),
        deckType = info.deckType.trim(),
        price = resolvedPrice,
        goldPrice = info.goldPrice?.takeIf { it >= 0 },
        rarityCounts = parseRarityCounts(info.rarityInfo),
        deckImg = info.deckImg.trim().toHttpsImageUrl(),
        img = info.img.trim().toHttpsImageUrl(),
        imgCard = info.imgCard.trim(),
        code = info.code.trim(),
        remark = info.remark.trim(),
    )
}
