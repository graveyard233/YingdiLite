package com.graveyard.core.model.user

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * 从作者的 `badge_json` 中取出徽章图片链接。
 *
 * 结构示例：
 * `{"badges":["https://wspic.iyingdi.cn/achievement/badge/icon2/hs_wild,w_136,h_35.png", ...],
 *   "border":"https://...","color":""}`
 *
 * 只读取 `badges`（`border` / `color` 暂不使用）。解析宽松：空串、非法 JSON、
 * 字段缺失或类型不符都返回空列表；非 http(s) 链接会被丢弃，`http://` 统一升级为 `https://`，
 * 结果保持原顺序并去重。
 */
fun parseAuthorBadgeUrls(badgeJson: String): List<String> {
    if (badgeJson.isBlank()) return emptyList()
    val root = runCatching { Json.parseToJsonElement(badgeJson) }.getOrNull() as? JsonObject
        ?: return emptyList()
    val badges = root["badges"] as? JsonArray ?: return emptyList()
    return badges.asSequence()
        .mapNotNull { (it as? JsonPrimitive)?.takeIf { primitive -> primitive.isString }?.content?.trim() }
        .mapNotNull { url ->
            when {
                url.startsWith("https://", ignoreCase = true) -> url
                url.startsWith("http://", ignoreCase = true) -> "https://" + url.substring("http://".length)
                else -> null
            }
        }
        .distinct()
        .toList()
}
