package com.graveyard.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import com.graveyard.core.data.mapper.toComment
import com.graveyard.core.data.network.YingdiData
import com.graveyard.core.data.network.networkData.YingdiCommentImageRemoteData
import com.graveyard.core.data.paging.CommentRepliesPagingSource
import com.graveyard.core.data.paging.CommentsPagingSource
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.data.result.toDataException
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.core.model.comment.CommentReplyOrder
import com.graveyard.core.model.comment.CommentVoteAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet

private val commentHtmlTag = Regex("</?[^>]*>")

/** 编辑器在上传前判空，仓库提交时再将换行编码为 <br>。 */
fun plainCommentText(content: String): String = commentHtmlTag.replace(content, "")
    .replace("\r\n", "\n")
    .replace("\r", "\n")

internal class DefaultCommentRepository(
    private val remoteDataSource: YingdiData,
    private val commentImageRemoteData: YingdiCommentImageRemoteData,
) : CommentRepository {
    override suspend fun createComment(
        postId: Long,
        parentId: Long,
        content: String,
        userId: Long,
        imageUrls: List<String>,
    ): DataResult<Comment> = interaction {
        require(postId > 0) { "postId must be positive" }
        require(parentId >= 0) { "parentId must not be negative" }
        require(userId > 0) { "userId must be positive" }
        require(imageUrls.size <= 3) { "A comment can contain at most three images" }
        val plainContent = plainCommentText(content)
        if (plainContent.isBlank()) {
            throw DataException(DataError.Business(retCode = null, retMsg = null))
        }
        val response = remoteDataSource.createComment(
            postId = postId,
            parentId = parentId,
            content = plainContent.replace("\n", "<br>"),
            imageUrls = imageUrls,
            expectedUserId = userId,
        )
        if (response.comment.id <= 0L) throw DataException(DataError.Parsing)
        response.toComment()
    }

    override suspend fun deleteComment(commentId: Long, userId: Long): DataResult<Unit> = interaction {
        require(commentId > 0) { "commentId must be positive" }
        require(userId > 0) { "userId must be positive" }
        remoteDataSource.deleteComment(commentId, expectedUserId = userId)
    }

    override suspend fun uploadCommentImage(
        userId: Long,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
    ): DataResult<String> = interaction {
        require(userId > 0) { "userId must be positive" }
        require(fileName.isNotBlank()) { "fileName must not be blank" }
        require(bytes.isNotEmpty()) { "Image bytes must not be empty" }
        require(mimeType.isNotBlank()) { "mimeType must not be blank" }
        commentImageRemoteData.uploadImage(userId, fileName, bytes, mimeType)
    }

    override suspend fun setCommentVote(
        postId: Long,
        commentId: Long,
        action: CommentVoteAction,
        userId: Long,
    ): DataResult<Unit> = interaction {
        require(postId > 0) { "postId must be positive" }
        require(commentId > 0) { "commentId must be positive" }
        val currentUserId = userId.takeIf { it > 0 } ?: throw IllegalArgumentException("userId must be positive")
        val requestAction = when (action) {
            CommentVoteAction.Like -> 1
            CommentVoteAction.CancelLike -> -1
            CommentVoteAction.Dislike -> 2
            CommentVoteAction.CancelDislike -> -2
        }
        remoteDataSource.setCommentLike(postId, commentId, requestAction, expectedUserId = currentUserId)
    }

    override fun getComments(
        postId: Long,
        order: CommentOrder,
        pageSize: Int,
        onCommentsLoaded: (List<Comment>) -> Unit,
    ): CommentsFeed {
        require(pageSize > 0) { "pageSize must be greater than zero" }

        val state = MutableStateFlow(CommentsFeedState())
        val comments = Pager(
            config = PagingConfig(
                pageSize = pageSize,
                initialLoadSize = pageSize,
                enablePlaceholders = false,
                prefetchDistance = 10,
            ),
            initialKey = 0L,
            pagingSourceFactory = {
                val generation = state.updateAndGet { current ->
                    current.copy(
                        generation = current.generation + 1,
                    )
                }.generation
                CommentsPagingSource(
                    remoteDataSource = remoteDataSource,
                    postId = postId,
                    order = order,
                    pageSize = pageSize,
                    onCommentsLoaded = { comments ->
                        if (state.value.generation == generation) onCommentsLoaded(comments)
                    },
                    onFirstPageLoaded = { metadata ->
                        // A refresh must keep the previous first page until its replacement succeeds.
                        state.update { current ->
                            if (current.generation == generation) current.copy(metadata = metadata) else current
                        }
                    },
                )
            },
        ).flow

        return CommentsFeed(
            comments = comments,
            state = state.asStateFlow(),
        )
    }

    override fun getReplies(
        commentId: Long,
        order: CommentReplyOrder,
        pageSize: Int,
        onCommentsLoaded: (List<Comment>) -> Unit,
    ): CommentRepliesFeed {
        require(pageSize > 0) { "pageSize must be greater than zero" }

        val state = MutableStateFlow(CommentRepliesFeedState())
        val replies = Pager(
            config = PagingConfig(
                pageSize = pageSize,
                initialLoadSize = pageSize,
                enablePlaceholders = false,
                prefetchDistance = (pageSize / 2).coerceAtLeast(1),
            ),
            initialKey = 0L,
            pagingSourceFactory = {
                val generation = state.updateAndGet { current ->
                    current.copy(generation = current.generation + 1)
                }.generation
                CommentRepliesPagingSource(
                    remoteDataSource = remoteDataSource,
                    commentId = commentId,
                    order = order,
                    pageSize = pageSize,
                    onCommentsLoaded = { comments ->
                        if (state.value.generation == generation) onCommentsLoaded(comments)
                    },
                    onPageLoaded = { metadata ->
                        state.update { current ->
                            if (current.generation == generation) current.copy(metadata = metadata) else current
                        }
                    },
                )
            },
        ).flow

        return CommentRepliesFeed(
            replies = replies,
            state = state.asStateFlow(),
        )
    }

    private suspend fun <T> interaction(block: suspend () -> T): DataResult<T> = try {
        val result = block()
        currentCoroutineContext().ensureActive()
        DataResult.Success(result)
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: Exception) {
        currentCoroutineContext().ensureActive()
        DataResult.Failure(exception.toDataException().error)
    }
}
