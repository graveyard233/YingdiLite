package com.graveyard.feature.news.viewmodel

import com.graveyard.core.data.post.PostInteractionFeedback

/** 文章互动的一次反馈，[userId] 用于丢弃切换账号前发出的提示。 */
internal data class ArticleInteractionFeedback(
    val userId: Long,
    val message: PostInteractionFeedback,
)
