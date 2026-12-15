package com.graveyard.feature.community.ui.postDetail

import com.graveyard.core.designsystem.webview.article.ArticleAuthor
import com.graveyard.core.model.author.Author

internal fun Author.toArticleAuthor(): ArticleAuthor = ArticleAuthor(
    id = id,
    username = username,
    head = head,
    credits = credits,
    level = level,
    badgeJson = badgeJson,
)
