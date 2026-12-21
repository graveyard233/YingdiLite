package com.graveyard.core.model.post

/** 已确认身份的查看者对某篇文章或帖子的表态及收藏状态。 */
data class PostViewerState(
    val vote: PostVote = PostVote.None,
    val collected: Boolean = false,
)
