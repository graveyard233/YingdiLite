package com.graveyard.core.model.post

/** 已确认身份的查看者对某篇文章或帖子的表态及收藏状态。 */
data class PostViewerState(
    val vote: PostVote = PostVote.None,
    val collected: Boolean = false,
)

/** 已与本次请求的登录账号核对过的本人状态；[userId] 说明这份状态属于谁。 */
data class PostViewer(
    val userId: Long,
    val interaction: PostViewerState,
)
