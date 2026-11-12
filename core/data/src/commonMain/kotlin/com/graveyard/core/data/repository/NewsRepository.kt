package com.graveyard.core.data.repository

import androidx.paging.PagingData
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.card.HearthstoneCard
import com.graveyard.core.model.news.ArticleComment
import com.graveyard.core.model.news.ArticleCommentOrder
import com.graveyard.core.model.news.ArticleCommentVote
import com.graveyard.core.model.news.ArticleCommentVoteAction
import com.graveyard.core.model.news.ArticleReplyOrder
import com.graveyard.core.model.news.NewsArticle
import com.graveyard.core.model.news.NewsBanner
import com.graveyard.core.model.news.TagInfo
import kotlinx.coroutines.flow.Flow

interface NewsRepository {
    suspend fun getBanners(tagId: Int): DataResult<List<NewsBanner>>

    /** The caller selects the tag and owns caching this flow in its lifecycle scope. */
    fun getNews(
        tagId: Int,
        pageSize: Int = 20,
    ): Flow<PagingData<NewsArticle>>

    /**
     * 获取并校验远程全量标签，不写入缓存。
     * 调用方等待编辑完成后，通过 UserSettings 原子提交目录和订阅元信息。
     */
    suspend fun refreshTagInfos(): DataResult<List<TagInfo>>

    suspend fun getArticleContent(postId: Long): DataResult<ArticleContent>

    suspend fun getHearthstoneCard(cardId: Long): DataResult<HearthstoneCard>

    /**
     * 发表或回复评论。正文去标签后必须非空，图片与表情共用最多三张额度。
     * [parentId] 为 `0` 时发表主评论，回复时传被回复评论自身的 ID。
     * [imageUrls] 只接受远程 URL，本地图片需先通过 [uploadCommentImage] 上传。
     */
    suspend fun createComment(
        postId: Long,
        parentId: Long,
        content: String,
        userId: Long,
        imageUrls: List<String> = emptyList(),
    ): DataResult<ArticleComment>

    /** 删除主评论或回复；展示层在成功后更新对应评论的删除占位。 */
    suspend fun deleteComment(commentId: Long, userId: Long): DataResult<Unit>

    /** 上传本地图片并返回可用于 [createComment] 的 URL；表情已有远程 URL，无需上传。 */
    suspend fun uploadCommentImage(
        userId: Long,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
    ): DataResult<String>

    suspend fun setArticleVote(postId: Long, vote: ArticleVote, userId: Long): DataResult<Unit>

    suspend fun setCommentVote(
        postId: Long,
        commentId: Long,
        action: ArticleCommentVoteAction,
        userId: Long,
    ): DataResult<Unit>

    /** Reverses server state; callers must synchronise unknown state and must not retry blindly. */
    suspend fun toggleArticleCollect(postId: Long, userId: Long): DataResult<Unit>

    /** Returns one paging session for an article's comments and the selected ordering. */
    fun getArticleComments(
        postId: Long,
        order: ArticleCommentOrder,
        pageSize: Int = 20,
        onCommentsLoaded: (List<ArticleComment>) -> Unit = {},
    ): ArticleCommentsFeed

    /** Replies start at cursor zero; the caller owns caching the flow in its lifecycle scope. */
    fun getArticleReplies(
        commentId: Long,
        order: ArticleReplyOrder = ArticleReplyOrder.Descending,
        pageSize: Int = 10,
        onCommentsLoaded: (List<ArticleComment>) -> Unit = {},
    ): ArticleRepliesFeed
}
