package com.graveyard.core.data.network.networkData

import com.fleeksoft.ksoup.nodes.Document
import com.fleeksoft.ksoup.nodes.Element
import com.graveyard.core.model.author.Author

internal fun parseAuthorFromDom(area: Element?): Author? {
    area ?: return null
    val username = area.selectFirst(".user-info .name")?.text()?.trim().orEmpty()
    val head = area.selectFirst(".user-head img.avatar")?.absUrl("src")?.trim().orEmpty()
    if (username.isBlank() && head.isBlank()) return null
    val level = area.selectFirst(".user-info .level")?.text()?.trim()
        ?.let { Regex("""(?i)Lv\.\s*(\d{1,3})""").matchEntire(it) }
        ?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..100 } ?: 0
    return Author(username = username, head = head, level = level)
}

internal data class PageCounters(
    val replyNum: String = "",
    val likeNum: String = "",
)

internal fun parseCountersFromDom(document: Document): PageCounters {
    val area = document.selectFirst("#comments-area-id")
        ?: document.selectFirst(".write-area")
        ?: return PageCounters()
    var replyNum = ""
    var likeNum = ""
    for (icon in area.select(".icon")) {
        val iconName = icon.selectFirst("use")
            ?.let { it.attr("xlink:href").ifEmpty { it.attr("href") } }
            .orEmpty()
        val value = icon.selectFirst("em")?.text()?.trim()
            ?.toLongOrNull()?.takeIf { it >= 0 }?.toString()
            ?: continue
        when {
            likeNum.isEmpty() && iconName.contains("icon-fire") -> likeNum = value
            replyNum.isEmpty() && iconName.contains("icon-comment") -> replyNum = value
        }
    }
    if (likeNum.isEmpty() && replyNum.isEmpty()) {
        // `use` 的命名空间属性在 Ksoup 上取不到时的结构兜底。
        replyNum = area.selectFirst("""a[href="#viewComments"] em""")?.text()?.trim()
            ?.toLongOrNull()?.toString().orEmpty()
        likeNum = area.select("span.icon em").firstOrNull()?.text()?.trim()
            ?.toLongOrNull()?.toString().orEmpty()
    }
    return PageCounters(replyNum = replyNum, likeNum = likeNum)
}
