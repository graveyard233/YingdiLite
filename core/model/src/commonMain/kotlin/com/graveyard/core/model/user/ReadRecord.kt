package com.graveyard.core.model.user

data class ReadRecord(
    val author: ReadRecordAuthor,
    val post: ReadRecordPost,
    /** 阅读时间，Unix 秒级时间戳。 */
    val readAt: Long,
)

data class ReadRecordAuthor(
    val userId: Long,
    val nickname: String,
    val avatar: String,
    val creditsScore: Long,
    val badges: List<String>,
    val avatarBorder: String,
    val nameColor: String,
)

/** 阅读历史中的新闻或社区帖子摘要。 */
data class ReadRecordPost(
    val id: Long,
    /** 服务端返回的原始帖子类型。 */
    val type: Int,
    val title: String,
    val summary: String,
    val cover: String,
    val images: String,
    val videoUrl: String,
    val url: String,
    val replyCount: Int,
    val likeCount: Int,
    /** 内容发布时间，Unix 秒级时间戳。 */
    val publishedAt: Long,
)
