package com.graveyard.feature.news.ui.articleDetail

import com.graveyard.core.designsystem.webview.article.ArticleAuthor
import com.graveyard.core.model.news.NewsAuthor

internal fun NewsAuthor.toArticleAuthor(): ArticleAuthor = ArticleAuthor(
    id = id,
    username = username,
    head = head,
    credits = credits,
    level = level,
    badgeJson = badgeJson,
)
