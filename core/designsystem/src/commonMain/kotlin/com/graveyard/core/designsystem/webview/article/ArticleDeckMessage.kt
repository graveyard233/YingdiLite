package com.graveyard.core.designsystem.webview.article

import com.graveyard.core.designsystem.webview.RichContentEvent
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Actions emitted by the deck card in `article_detail.html` through `templateMessage`. */
internal sealed interface ArticleDeckMessage {
    data class Copy(val code: String) : ArticleDeckMessage
    data class Link(val type: String?, val game: String?, val id: String?) : ArticleDeckMessage
}

internal const val ARTICLE_DECK_MESSAGE = "articleDeck"

/** Returns null for unrelated, malformed, or incomplete deck messages. */
internal fun RichContentEvent.TemplateMessage.asArticleDeckMessage(): ArticleDeckMessage? {
    if (name != ARTICLE_DECK_MESSAGE) return null
    val payload = runCatching { Json.parseToJsonElement(payloadJson) as? JsonObject }.getOrNull() ?: return null
    fun text(key: String) = (payload[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    return when (text("action")) {
        "copy" -> text("code")?.let(ArticleDeckMessage::Copy)
        "link" -> {
            val game = text("game")
            val id = text("id")
            if (game == null && id == null) null else ArticleDeckMessage.Link(text("type"), game, id)
        }
        else -> null
    }
}
