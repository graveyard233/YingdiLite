package com.graveyard.core.data.repository

import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.core.model.comment.CommentReplyOrder
import com.graveyard.core.model.comment.CommentVoteAction

/**
 * 帖子评论能力。新闻文章与社区帖子共用 `/web/post/comment-list` 等接口，
 * 因此评论不属于任一业务模块，由本仓库统一提供。
 */
interface CommentRepository {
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
    ): DataResult<Comment>

    /** 删除主评论或回复；展示层在成功后更新对应评论的删除占位。 */
    suspend fun deleteComment(commentId: Long, userId: Long): DataResult<Unit>

    /** 上传本地图片并返回可用于 [createComment] 的 URL；表情已有远程 URL，无需上传。 */
    suspend fun uploadCommentImage(
        userId: Long,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
    ): DataResult<String>

    /** 评论点赞 / 点踩及取消。 */
    suspend fun setCommentVote(
        postId: Long,
        commentId: Long,
        action: CommentVoteAction,
        userId: Long,
    ): DataResult<Unit>

    /** Returns one paging session for a post's comments and the selected ordering. */
    fun getComments(
        postId: Long,
        order: CommentOrder,
        pageSize: Int = 20,
        onCommentsLoaded: (List<Comment>) -> Unit = {},
    ): CommentsFeed

    /** Replies start at cursor zero; the caller owns caching the flow in its lifecycle scope. */
    fun getReplies(
        commentId: Long,
        order: CommentReplyOrder = CommentReplyOrder.Descending,
        pageSize: Int = 10,
        onCommentsLoaded: (List<Comment>) -> Unit = {},
    ): CommentRepliesFeed
}
