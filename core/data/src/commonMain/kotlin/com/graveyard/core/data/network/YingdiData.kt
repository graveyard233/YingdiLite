package com.graveyard.core.data.network

import com.graveyard.core.data.network.model.ArticleContentResponse
import com.graveyard.core.data.network.model.CommentGroup
import com.graveyard.core.data.network.model.CommentListResponse
import com.graveyard.core.data.network.model.CommentReply
import com.graveyard.core.data.network.model.CommunityPostListResponse
import com.graveyard.core.data.network.model.CommunityTopPostListResponse
import com.graveyard.core.data.network.model.HearthstoneCardResponse
import com.graveyard.core.data.network.model.HearthstoneDeckResponse
import com.graveyard.core.data.network.model.NewsListResponse
import com.graveyard.core.data.network.model.TagDetail
import com.graveyard.core.data.network.model.TopContentResponse
import com.graveyard.core.model.community.CommunityPostDetail

internal interface YingdiData {

    suspend fun getBannerList(tagId: Int): TopContentResponse

    /** Use version 0 for page 1, then reuse the version returned by that response. */
    suspend fun getNewsList(
        page: Int,
        size: Int,
        tagId: Int,
        version: Long = 0L,
    ): NewsListResponse

    suspend fun getTagList(): List<TagDetail>

    /** Returns the article's rich-content HTML, author, and interaction counts parsed from the same page. */
    suspend fun getArticleContentHtml(postId: Long): ArticleContentResponse

    /** Legacy unsigned GET; this response model applies only to Hearthstone. */
    suspend fun getHearthstoneCard(cardId: Long): HearthstoneCardResponse

    /**
     * 评论列表（游标分页）。首页 [lastCommentId] 传 `0`；后续游标必须取上次响应
     * `normal_comments` 列表末项的 `main_comment.comment.id`，不能从热评、回复或重排后的列表推导。
     * 切换 `order` 或 `voteFaction` 时重置为 `0`。首屏包含完整热评；后续响应的热评字段是占位数据，
     * 调用方应忽略。`hot_num` 和 `normal_num` 是各自列表的总量。
     *
     * @param order `hot` 为综合排序，`created` 为按创建时间排序。
     */
    suspend fun getArticleCommentList(
        postId: Long,
        lastCommentId: Long,
        order: String,
        size: Int,
        voteFaction: Int,
    ): CommentListResponse

    /**
     * First page uses cursor 0; subsequent cursors come from the last raw reply's comment ID.
     * An empty or short reply page ends pagination. Changing order resets the cursor to 0.
     * @param order `desc` 为时间倒序，`asc` 为时间正序。
     * */
    suspend fun getCommentMore(
        commentId: Long,
        lastReplyId: Long,
        order: String,
        size: Int = 10,
    ): CommentGroup

    /**
     * 发表与回复共用接口，直接返回单条评论。
     * [parentId] 为 `0` 时发表主评论，否则传被回复评论自身的 ID（包括子评论）。
     * [content] 是仓库层预处理后的非空正文，[imageUrls] 是已上传的图片或表情 URL。
     */
    suspend fun createComment(
        postId: Long,
        parentId: Long,
        content: String,
        imageUrls: List<String>,
        expectedUserId: Long? = null,
    ): CommentReply

    /** 删除主评论或回复，传评论自身的 ID；成功时无响应体。 */
    suspend fun deleteComment(commentId: Long, expectedUserId: Long? = null)

    /**
     * 收藏 / 取消收藏文章：`POST /web/post/collect`。
     *
     * 接口没有额外参数，服务端按当前收藏状态取反，所以同一个方法同时承担收藏和取消收藏；
     * 成功时无响应体，失败抛 [com.graveyard.core.data.result.DataException]。
     */
    suspend fun toggleArticleCollect(postId: Long, expectedUserId: Long? = null)

    /**
     * 点赞 / 点踩 / 取消：`POST /web/post/like`。
     *
     * 三种行为共用同一接口，由 [action] 决定；成功时无响应体。
     *
     * @param action `0` 无（取消）、`1` 赞、`2` 踩。
     */
    suspend fun setArticleVote(postId: Long, action: Int, expectedUserId: Long? = null)

    /**
     * 评论点赞 / 点踩及取消：`POST /web/post/like-comment`，成功时无响应体。
     *
     * @param action `1` 点赞、`-1` 取消点赞、`2` 点踩、`-2` 取消点踩，按原值传递。
     */
    suspend fun setCommentLike(
        postId: Long,
        commentId: Long,
        action: Int,
        expectedUserId: Long? = null,
    )

    /** Legacy Hearthstone deck detail GET with an optional session token. */
    suspend fun getHearthstoneDeck(deckId: Long): HearthstoneDeckResponse

    /** 板块置顶帖：`POST /web/bbs/top-post-list`。[tagId] 为板块标签 id，例如炉石传说是 `17`。 */
    suspend fun getCommunityTopPostList(tagId: Int): CommunityTopPostListResponse

    /**
     * 板块帖子列表（页码分页）：`POST /web/bbs/post-list`。
     *
     * [page] 从 `1` 开始。响应没有总数或 `has_more`，返回空列表或条数少于 [size] 时结束分页。
     * 切换 [order] 时回到第 1 页并清空已有数据。
     *
     * @param order `hot` 为按热度排序，`created` 为按发布时间排序。
     */
    suspend fun getCommunityPostList(
        page: Int,
        size: Int,
        tagId: Int,
        order: String,
    ): CommunityPostListResponse

    /** 仅读取移动端公开详情，返回已解析的正文及媒体信息。 */
    suspend fun getCommunityPostDetail(postId: Long): CommunityPostDetail

}
