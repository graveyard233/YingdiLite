package com.graveyard.core.data.network.networkData

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.safety.Cleaner
import com.fleeksoft.ksoup.safety.Safelist

/** 营地富文本片段的清洗规则。目前仅社区详情接入，DOM 与 Nuxt 正文共用。 */
internal object YingdiRichHtmlSanitizer {
    private const val BaseUri = "https://mob.iyingdi.com/"
    private const val BilibiliPlayer = "https://player.bilibili.com/player.html"

    fun sanitize(html: String): String? {
        val fragment = Ksoup.parseBodyFragment(html, BaseUri)
        prepareMedia(fragment.body())
        val body = Cleaner(buildSafelist()).clean(fragment).body()
        removeEmptyPlayers(body)
        normalizeImages(body)
        normalizeScanningCards(body)
        return if (hasRenderableContent(body)) body.html() else null
    }

    private fun buildSafelist(): Safelist = Safelist.relaxed()
        .addTags("figure", "figcaption", "section", "article", "del", "s", "aside", "button")
        .addAttributes(":all", "class", "data-id", "data-type", "data-typee", "data-game", "data-gametype", "data-cardid")
        .addAttributes("img", "data-original", "data-src")
        .addProtocols("img", "data-original", "http", "https")
        .addProtocols("img", "data-src", "http", "https")
        .addAttributes("a", "data-cardimg")
        .addProtocols("a", "data-cardimg", "http", "https")
        .addTags("iframe", "video", "source")
        .addAttributes("iframe", "src")
        .addProtocols("iframe", "src", "https")
        .addAttributes("video", "src", "poster", "controls", "playsinline")
        .addProtocols("video", "src", "http", "https")
        .addProtocols("video", "poster", "http", "https")
        .addAttributes("source", "src", "type")
        .addProtocols("source", "src", "http", "https")

    /** 空地址经 absUrl 解析后会变成页面本身，需在协议检查之前去掉。 */
    private fun prepareMedia(body: Element) {
        for (image in body.select("img")) {
            image.removeBlankAttributes("src", "data-original", "data-src")
        }
        for (frame in body.select("iframe")) {
            val src = frame.attr("src").trim()
            val url = if (src.startsWith("//")) "https:$src" else src
            // 精确匹配播放器地址，保留分 P、视频 ID 等查询参数。
            if (!frame.inVideoCard() || url.substringBefore('?') != BilibiliPlayer) {
                frame.remove()
                continue
            }
            // 不带入原页面的 srcdoc、权限、事件或备用 HTML。全屏和标题由模板设置。
            frame.empty().clearAttributes().attr("src", url)
        }
        for (video in body.select("video")) {
            if (!video.inVideoCard()) {
                video.remove()
                continue
            }
            video.removeBlankAttributes("src", "poster")
        }
        for (source in body.select("source")) {
            if (source.parent()?.normalName() != "video" || source.attr("src").isBlank()) source.remove()
        }
    }

    private fun Element.inVideoCard() = parent()?.closest("div.yingdi-video") != null

    /** 清洗后移除失去地址的媒体节点，保留外层和标题，便于模板展示失败提示。 */
    private fun removeEmptyPlayers(body: Element) {
        for (node in body.select("source, iframe")) {
            if (!node.hasAttr("src")) node.remove()
        }
        for (video in body.select("video")) {
            if (!video.hasAttr("src") && video.selectFirst("source[src]") == null) video.remove()
        }
    }

    private fun Element.removeBlankAttributes(vararg names: String) {
        for (name in names) if (hasAttr(name) && attr(name).isBlank()) removeAttr(name)
    }

    private fun normalizeImages(body: Element) {
        for (image in body.select("img")) {
            // 已有缩略图仍用于正文，模板打开图库时优先取 data-original。
            if (!image.hasAttr("src")) {
                val src = image.attr("data-original").ifEmpty { image.attr("data-src") }
                if (src.isNotEmpty()) image.attr("src", src)
            }
        }
    }

    private fun normalizeScanningCards(body: Element) {
        // 移动页部分卡牌只有数据属性，模板通过 scanningCard 识别点击目标。
        for (card in body.select("a[data-cardid][data-gametype][data-cardimg]")) {
            if (!card.hasAttr("href")) card.addClass("scanningCard")
        }
    }

    private fun hasRenderableContent(body: Element): Boolean {
        if (body.text().isNotBlank()) return true
        if (body.selectFirst("img[src], iframe[src], video[src], video source[src]") != null) return true
        return body.select(".yingdi-deck .deck-link, .yingdi-card.user, .yingdi-card.steam, .yingdi-card.bbspost")
            .any { (it.attr("data-id").toLongOrNull() ?: 0L) > 0L }
    }
}
