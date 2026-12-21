package com.graveyard.core.model.community

import com.graveyard.core.model.author.Author
import com.graveyard.core.model.post.PostViewerState

/** 详情的正文来自完整帖子，不能用列表摘要代替。富文本中的插图随正文排版。 */
data class CommunityPostDetail(
    val id: Long,
    val rawType: Int,
    val title: String,
    val author: Author,
    val created: Long,
    val ipHome: String,
    val tags: List<String>,
    val replyNum: Int,
    val likeNum: Int,
    val text: String,
    val html: String?,
    val imageUrls: List<String>,
    val videoUrl: String,
    val cover: String,
    val voteOptions: List<CommunityVoteOption>,
    val deck: CommunityDeckSummary?,
    val viewer: CommunityPostViewer? = null,
) {
    val originalUrl: String get() = "https://mob.iyingdi.com/post/$id"
}

/** Interaction state verified against the authenticated viewer for this request. */
data class CommunityPostViewer(
    val userId: Long,
    val interaction: PostViewerState,
)
