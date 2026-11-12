package com.graveyard.feature.news.ui.articleDetail

import com.graveyard.core.designsystem.webview.RichContentEvent
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** A game card link clicked in the article body. IDs remain the source strings. */
internal data class NewsScanningCardOpen(
    val game: String,
    val cardId: String,
    val cardName: String,
    val imageUrl: String?,
)

internal const val NEWS_SCANNING_CARD_MESSAGE = "newsScanningCard"

/** Returns null for unrelated, malformed, or incomplete card link messages. */
internal fun RichContentEvent.TemplateMessage.asNewsScanningCardOpen(): NewsScanningCardOpen? {
    if (name != NEWS_SCANNING_CARD_MESSAGE) return null
    val payload = runCatching { Json.parseToJsonElement(payloadJson) as? JsonObject }.getOrNull() ?: return null
    fun text(key: String) = (payload[key] as? JsonPrimitive)?.takeIf { it.isString }
        ?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    if (text("action") != "open") return null
    val game = text("game") ?: return null
    val cardId = text("cardId") ?: return null
    val imageUrl = text("imageUrl")?.takeIf {
        it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
    }
    return NewsScanningCardOpen(
        game = game,
        cardId = cardId,
        cardName = text("cardName")?.take(200).orEmpty(),
        imageUrl = imageUrl,
    )
}
