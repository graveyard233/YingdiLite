package com.graveyard.core.designsystem.webview.article

import com.graveyard.core.designsystem.webview.template.RichContentTemplate
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.jetbrains.compose.resources.ExperimentalResourceApi
import yingdilite.core.designsystem.generated.resources.Res

internal object ArticleDetailTemplate : RichContentTemplate(
    // The id and revision key saved reading positions and WebView reuse.
    id = "article.detail", revision = 10, baseUrl = "https://mob.iyingdi.com/",
) {
    @OptIn(ExperimentalResourceApi::class)
    override suspend fun loadHtml(): String = Res.readBytes("files/article_detail.html").decodeToString()

    /**
     * Article body type sent as `templateData.typography`. The template accepts 12..32 px and a
     * 1.2..2.5 line height; anything else falls back to the stylesheet defaults (18px / 1.7).
     * Card and author-bar sizes in the template are fixed and do not follow these values.
     */
    const val ARTICLE_FONT_SIZE_PX: Int = 18
    const val ARTICLE_LINE_HEIGHT: Double = 1.7

    fun typography(fontSizePx: Int = ARTICLE_FONT_SIZE_PX, lineHeight: Double = ARTICLE_LINE_HEIGHT): JsonObject =
        buildJsonObject {
            put("fontSize", fontSizePx)
            put("lineHeight", lineHeight)
        }
}
