package com.graveyard.core.data.network.networkData

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Document
import com.fleeksoft.ksoup.nodes.Entities
import com.fleeksoft.ksoup.safety.Safelist
import com.graveyard.core.data.mapper.parseCommunityDeckSummary
import com.graveyard.core.data.mapper.parseCommunityTagLabels
import com.graveyard.core.data.mapper.parseCommunityVoteOptions
import com.graveyard.core.data.mapper.splitCommunityImageUrls
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.model.community.CommunityPostDetail
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** 移动页的 DOM 可能只有空的图文容器。只读取 Nuxt 数据，校验目标帖子后再分派正文。 */
internal fun parseCommunityPostPage(document: Document, postId: Long, json: Json): CommunityPostDetail {
    val (author, fields) = document.select("script").asSequence()
        .map { it.data() }
        .filter { "__NUXT__" in it }
        .mapNotNull { NuxtPageReader(it, json).readCommunityPost() }
        .firstOrNull { it.second["id"]?.toLongOrNull() == postId }
        ?: throw DataException(DataError.Parsing)
    if (fields["visible"] == "0") throw DataException(DataError.Parsing)
    fun field(name: String) = fields[name].orEmpty().trim()
    fun count(name: String) = field(name).toIntOrNull()?.coerceAtLeast(0) ?: 0
    val type = count("type")
    val content = field("content").replace("\r\n", "\n").replace('\r', '\n').replace('\u0000', '\n')
    // 旧文章的 content 还包着一层 JSON。未知类型也先辨认结构，避免把序列化数据当作正文。
    val structured = if (content.startsWith("[") || content.startsWith("{")) {
        try {
            json.parseToJsonElement(content)
        } catch (_: IllegalArgumentException) {
            // 普通的“[活动] 正文”也以方括号开头，不能一概视为 JSON。
            null
        }
    } else null
    val markup = when {
        structured is JsonArray -> legacyArticleHtml(structured)
        structured != null || type == 12 -> null
        type == 13 || (type !in 11..17 && richTag.containsMatchIn(content)) -> content
        else -> null
    }
    val html = markup?.let(::cleanArticleHtml)?.takeIf { it.isNotBlank() }
    val text = if (structured != null || type == 12 || html != null) "" else {
        // wholeText 保留空行和缩进，卡组导出文本不能像列表摘要一样压成一行。
        Ksoup.parseBodyFragment(content.replace(blockEnd, "\n")).body().wholeText().trim()
    }
    return CommunityPostDetail(
        id = postId,
        rawType = type,
        title = Entities.unescape(field("title")),
        author = author.copy(head = author.head.mediaUrl()),
        created = field("created").toLongOrNull() ?: 0L,
        ipHome = field("iphome"),
        tags = parseCommunityTagLabels(field("tag_json")),
        replyNum = count("reply_num"),
        likeNum = count("like_num"),
        text = text,
        html = html,
        imageUrls = splitCommunityImageUrls(field("imgs")).filter { it.mediaUrl().isNotEmpty() },
        videoUrl = field("video_url").mediaUrl(),
        cover = field("cover").mediaUrl(),
        voteOptions = parseCommunityVoteOptions(field("vote_option_json")),
        deck = parseCommunityDeckSummary(field("deck_info_json")),
    )
}

private val blockEnd = Regex("(?i)<br\\s*/?>|</(?:p|div)\\s*>")
private val richTag = Regex("(?i)<(?:img|p|div|a|h[1-6]|span|ul|table)\\b")
private val mediaPattern = Regex("(?i)https?://[^\\s/?#]+[^\\s]*")
private fun String.mediaUrl() = trim().takeIf(mediaPattern::matches).orEmpty()

/** 图片地址和说明是纯文本，只有 text 块的 content 按 HTML 解析。 */
private fun legacyArticleHtml(blocks: JsonArray): String {
    return buildString {
        for (block in blocks) {
            if (block !is JsonObject) continue
            fun value(key: String) = (block[key] as? JsonPrimitive)?.contentOrNull.orEmpty()
            when (value("type")) {
                "text" -> append(value("content"))
                "image" -> {
                    val url = value("url").mediaUrl()
                    if (url.isEmpty()) continue
                    append("<p><img src=\"").append(Entities.escape(url).replace("\"", "&quot;")).append("\"></p>")
                    val caption = value("caption")
                    if (caption.isNotBlank()) append("<p>").append(Entities.escape(caption)).append("</p>")
                }
            }
        }
    }
}

/** 仅保留排版、链接、图片及新闻模板识别卡片所需的属性，去掉脚本、内联事件和外部框架。 */
private fun cleanArticleHtml(html: String): String = Ksoup.clean(
    bodyHtml = html,
    baseUri = "https://mob.iyingdi.com/",
    safelist = Safelist.relaxed()
        .addTags("figure", "figcaption", "section", "article", "del", "s")
        .addAttributes(":all", "class", "data-id", "data-type", "data-typee", "data-game", "data-gametype", "data-cardid"),
)
