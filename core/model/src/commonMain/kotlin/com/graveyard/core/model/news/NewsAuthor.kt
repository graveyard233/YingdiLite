package com.graveyard.core.model.news

import com.graveyard.core.model.user.calculateUserLevel
import com.graveyard.core.model.user.parseAuthorBadgeUrls
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class NewsAuthor(
    val id: Long = 0L,
    val username: String = "",
    val head: String = "",
    val credits: Long = 0L,
    // Raw `badge_json` string; kept as-is because the article WebView template consumes it.
    val badgeJson: String = "",
    // HTML can supply a level without credits; 0 means the level is unavailable.
    @Transient
    val level: Int = calculateUserLevel(credits),
    // Badge image URLs parsed once from badgeJson so Compose rows never parse JSON while recomposing.
    @Transient
    val badges: List<String> = parseAuthorBadgeUrls(badgeJson),
)
