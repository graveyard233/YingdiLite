package com.graveyard.core.data.network.networkData

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Document
import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.Entities
import com.graveyard.core.data.mapper.parseCommunityDeckSummary
import com.graveyard.core.data.mapper.parseCommunityTagLabels
import com.graveyard.core.data.mapper.parseCommunityVoteOptions
import com.graveyard.core.data.mapper.splitCommunityImageUrls
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.model.author.Author
import com.graveyard.core.model.community.CommunityPostDetail
import com.graveyard.core.model.community.CommunityPostViewer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** 只有请求 ID 与页面一致时才报告不可见，不能继续从 DOM 读取正文。 */
internal class CommunityPostHiddenException : Exception()

internal data class CommunityNuxtPost(
    val author: Author,
    val fields: Map<String, String>,
    val viewer: CommunityPostViewer?,
)

/** DOM 提供展示内容，Nuxt 补齐精确时间、作者资料、未渲染的图片和结构化数据。 */
internal fun parseCommunityPostPage(
    document: Document,
    postId: Long,
    json: Json,
    expectedUserId: Long? = null,
): CommunityPostDetail {
    val dom = CommunityPostDom(document)
    if (postId <= 0 || (dom.id != null && dom.id != postId)) throw DataException(DataError.Parsing)
    val nuxt = readCommunityNuxt(document, postId, json, expectedUserId)
    if (nuxt == null && dom.id == null) throw DataException(DataError.Parsing)

    val fields = nuxt?.fields.orEmpty()
    fun field(name: String) = fields[name].orEmpty().trim()
    fun count(domValue: String, name: String) = domValue.toIntOrNull()?.takeIf { it >= 0 }
        ?: field(name).toIntOrNull()?.coerceAtLeast(0) ?: 0

    val type = field("type").toIntOrNull()?.takeIf { it > 0 } ?: dom.type
    val body = dom.body(type) ?: parseNuxtBody(field("content"), type, json)
    val images = splitCommunityImageUrls(field("imgs")).filter { it.mediaUrl().isNotEmpty() }
    // 服务器可能只渲染部分缩略图，或留下空的 .img-items。
    val imageUrls = dom.images.takeIf { it.size >= images.size } ?: images
    val videoUrl = dom.videoUrl.ifEmpty { field("video_url").mediaUrl() }
    // 只有 canonical 的页面可能是错误页或空壳。已校验的 Nuxt 帖仍保留原有空正文提示。
    if (nuxt == null && body.html == null && body.text.isBlank() && imageUrls.isEmpty() && videoUrl.isEmpty()) {
        throw DataException(DataError.Parsing)
    }

    val author = nuxt?.author ?: Author()
    return CommunityPostDetail(
        id = postId,
        rawType = type,
        title = dom.title.ifEmpty { Entities.unescape(field("title")) },
        author = author.copy(
            username = dom.author?.username.orEmpty().ifBlank { author.username },
            head = dom.author?.head.orEmpty().mediaUrl().ifEmpty { author.head.mediaUrl() },
            level = dom.author?.level?.takeIf { it > 0 } ?: author.level,
        ),
        created = field("created").toLongOrNull() ?: 0L,
        ipHome = dom.ipHome.ifEmpty { field("iphome") },
        tags = dom.tags.ifEmpty { parseCommunityTagLabels(field("tag_json")) },
        replyNum = count(dom.counters.replyNum, "reply_num"),
        likeNum = count(dom.counters.likeNum, "like_num"),
        text = body.text,
        html = body.html,
        imageUrls = imageUrls,
        videoUrl = videoUrl,
        cover = dom.cover.ifEmpty { field("cover").mediaUrl() },
        voteOptions = parseCommunityVoteOptions(field("vote_option_json")),
        deck = parseCommunityDeckSummary(field("deck_info_json")),
        viewer = nuxt?.viewer,
    )
}

private fun readCommunityNuxt(
    document: Document,
    postId: Long,
    json: Json,
    expectedUserId: Long?,
): CommunityNuxtPost? {
    for (script in document.select("script")) {
        val source = script.data()
        if ("__NUXT__" !in source) continue
        val page = try {
            NuxtPageReader(source, json).readCommunityPost(expectedUserId)
        } catch (_: IllegalArgumentException) {
            null
        }
        if (page == null) continue
        val id = page.fields["id"]?.toLongOrNull()
        if (page.fields["visible"] == "0") {
            if (id != postId) throw DataException(DataError.Parsing)
            throw CommunityPostHiddenException()
        }
        if (id == null) continue
        if (id != postId) throw DataException(DataError.Parsing)
        return page
    }
    return null
}

private val canonicalPost = Regex("""(?i)https?://(?:(?:www\.)?iyingdi\.com/tz|mob\.iyingdi\.com)/post/(\d+)/?(?:[?#].*)?""")
private val backgroundImage = Regex("""(?i)background-image:\s*url\(\s*['"]?([^'")\s]+)""")

/** 只在详情的直属节点找标题、作者和标签，避免读到正文内嵌的帖子卡片。 */
private class CommunityPostDom(document: Document) {
    private val root = document.selectFirst(".rich-detail, .common-detail")
    private val rich = root?.takeIf { it.hasClass("rich-detail") }
    private val area = rich ?: root?.childByClass("detail-area")
    private val titleNode = area?.childByClass(if (rich != null) "title" else "post-title")
    private val video = root?.childByClass("video-area")?.selectFirst("video")
    private val footer = area?.childByClass(if (rich != null) "rich-foot" else "detail-foot")

    val id = document.head().selectFirst("link[rel=canonical]")?.let { link ->
        if (link.attr("href").isBlank()) null
        else canonicalPost.matchEntire(link.absUrl("href"))?.groupValues?.get(1)?.toLongOrNull()
    }
    val type = when {
        rich?.selectFirst(".rich-old-content") != null -> 12
        rich != null -> 13
        video != null -> 14
        area?.childByClass("vote-result") != null -> 15
        titleNode?.selectFirst(".ask") != null -> 16
        area?.selectFirst(".deck-item") != null -> 17
        area != null -> 11
        else -> 0
    }
    val title = titleNode?.text()?.trim().orEmpty()
    val author = parseAuthorFromDom(area?.childByClass("user-title-area"))
    val counters = parseCountersFromDom(document)
    val tags = area?.childByClass("tag-items")?.select(".tag-item span").orEmpty()
        .map { it.text().trim() }.filter { it.isNotEmpty() }.distinct()
    val ipHome = footer?.children()?.firstOrNull { it.text().startsWith("发布于") }
        ?.text()?.removePrefix("发布于")?.trim().orEmpty()
    val videoUrl = video?.mediaAttribute("src").orEmpty()
    val cover = video?.mediaAttribute("poster").orEmpty().ifEmpty {
        val style = rich?.childByClass("cover")?.attr("style").orEmpty()
        backgroundImage.find(style)?.groupValues?.get(1).orEmpty().mediaUrl()
    }
    val images = area?.childByClass("img-items")?.select("img").orEmpty().mapNotNull { image ->
        listOf("data-original", "data-src", "src").firstNotNullOfOrNull { key ->
            image.mediaAttribute(key).takeIf { it.isNotEmpty() }
        }
    }

    fun body(postType: Int): PostBody? {
        if (postType == 12) return null
        if (rich != null) {
            val html = rich.childByClass("rich-content")?.html()?.let(YingdiRichHtmlSanitizer::sanitize)
                ?: return null
            return PostBody(html = html)
        }
        if (postType == 13) return null
        // wholeText 保留 <br>、空行和卡组导出文本的缩进。
        val text = area?.childByClass("post-content")?.wholeText()?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null
        return PostBody(text = text)
    }
}

private fun Element.childByClass(name: String) = children().firstOrNull { it.hasClass(name) }

private fun Element.mediaAttribute(key: String): String =
    if (attr(key).isBlank()) "" else absUrl(key).mediaUrl()

private data class PostBody(val text: String = "", val html: String? = null)

private fun parseNuxtBody(raw: String, type: Int, json: Json): PostBody {
    val content = raw.replace("\r\n", "\n").replace('\r', '\n').replace('\u0000', '\n')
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
    val html = markup?.let(YingdiRichHtmlSanitizer::sanitize)
    val text = if (structured != null || type == 12 || markup != null) "" else {
        // wholeText 保留空行和缩进，卡组导出文本不能像列表摘要一样压成一行。
        Ksoup.parseBodyFragment(content.replace(blockEnd, "\n")).body().wholeText().trim()
    }
    return PostBody(text, html)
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
