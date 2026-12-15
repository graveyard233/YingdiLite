package com.graveyard.core.designsystem.webview.article

/** Author data rendered by the shared article template's author bar. */
data class ArticleAuthor(
    val id: Long = 0L,
    val username: String = "",
    val head: String = "",
    val credits: Long = 0L,
    val level: Int = 0,
    val badgeJson: String = "",
)
