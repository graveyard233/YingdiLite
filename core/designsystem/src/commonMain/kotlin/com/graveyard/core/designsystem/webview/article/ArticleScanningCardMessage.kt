package com.graveyard.core.designsystem.webview.article

import com.graveyard.core.designsystem.webview.RichContentEvent
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** A game card link clicked in the article body. IDs remain the source strings. */
data class ArticleScanningCardOpen(
    val game: String,
    val cardId: String,
    val cardName: String,
    val imageUrl: String?,
)

internal const val ARTICLE_SCANNING_CARD_MESSAGE = "articleScanningCard"

/** Returns null for unrelated, malformed, or incomplete card link messages. */
internal fun RichContentEvent.TemplateMessage.asArticleScanningCardOpen(): ArticleScanningCardOpen? {
    if (name != ARTICLE_SCANNING_CARD_MESSAGE) return null
    val payload = runCatching { Json.parseToJsonElement(payloadJson) as? JsonObject }.getOrNull() ?: return null
    fun text(key: String) = (payload[key] as? JsonPrimitive)?.takeIf { it.isString }
        ?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    if (text("action") != "open") return null
    val game = text("game") ?: return null
    val cardId = text("cardId") ?: return null
    val imageUrl = text("imageUrl")?.takeIf {
        it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
    }
    return ArticleScanningCardOpen(
        game = game,
        cardId = cardId,
        cardName = text("cardName")?.take(200).orEmpty(),
        imageUrl = imageUrl,
    )
}
