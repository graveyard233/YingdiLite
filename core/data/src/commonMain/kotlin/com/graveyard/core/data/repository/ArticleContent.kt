package com.graveyard.core.data.repository

import com.graveyard.core.model.author.Author
import com.graveyard.core.model.post.PostViewer

data class ArticleContent(
    val articleId: Long,
    val html: String,
    val baseUrl: String,
    val newsAuthor: Author = Author(),
    val replyNum: String = "",
    val likeNum: String = "",
    val hateNum: String = "",
    /** 当前登录用户与文章的关系；游客或 SSR 未识别登录态时为 null。 */
    val viewer: ArticleViewerState? = null,
)

/** 当前登录用户与文章的关系，来自详情页 `__NUXT__` 的 `data[0].detail.user`。 */
data class ArticleViewerState(
    /** 与 SSR 登录用户核对过的表态和收藏；新闻、社区共用的互动流程只读这一部分。 */
    val viewer: PostViewer,
    /** `action` 原始值，保留服务端返回的未识别取值。 */
    val rawAction: Int = 0,
    val followAuthor: Boolean = false,
    val isManager: Boolean = false,
    val voteFaction: Int = 0,
)
