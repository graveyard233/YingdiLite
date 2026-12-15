package com.graveyard.core.designsystem.webview.article

import com.graveyard.core.designsystem.webview.RichContentEvent
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Actions emitted by article and post cards in `article_detail.html` through `templateMessage`. */
internal data class ArticleCardOpen(val id: String, val type: String, val title: String, val author: String)

internal const val ARTICLE_CARD_MESSAGE = "articleCard"

/** `data-typee` values distinguish news articles from community posts. */
internal const val ARTICLE_CARD_TYPE_ARTICLE = "13"
internal const val ARTICLE_CARD_TYPE_POST = "11"

private val POST_ID = Regex("[0-9]{1,20}")

/** Returns null for unrelated, malformed, or unsupported card messages. */
internal fun RichContentEvent.TemplateMessage.asArticleCardOpen(): ArticleCardOpen? {
    if (name != ARTICLE_CARD_MESSAGE) return null
    val payload = runCatching { Json.parseToJsonElement(payloadJson) as? JsonObject }.getOrNull() ?: return null
    fun text(key: String) = (payload[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    if (text("action") != "open") return null
    val id = text("id")?.takeIf { POST_ID.matches(it) } ?: return null
    val type = text("type") ?: return null
    if (type != ARTICLE_CARD_TYPE_ARTICLE && type != ARTICLE_CARD_TYPE_POST) return null
    // Card text is display-only; cap it so a hostile document cannot inflate the nav key.
    return ArticleCardOpen(
        id = id,
        type = type,
        title = text("title")?.take(200).orEmpty(),
        author = text("author")?.take(64).orEmpty(),
    )
}
