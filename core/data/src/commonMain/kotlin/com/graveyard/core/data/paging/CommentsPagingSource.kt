package com.graveyard.core.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.graveyard.core.data.mapper.toCommentThread
import com.graveyard.core.data.network.YingdiData
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.data.result.toDataException
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.core.model.comment.CommentThread
import com.graveyard.core.model.comment.CommentsMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class CommentsPagingSource(
    private val remoteDataSource: YingdiData,
    private val postId: Long,
    private val order: CommentOrder,
    private val pageSize: Int,
    private val onCommentsLoaded: (List<Comment>) -> Unit,
    private val onFirstPageLoaded: (CommentsMetadata) -> Unit,
) : PagingSource<Long, CommentThread>() {
    private val loadedCommentIds = linkedSetOf<Long>()
    private val requestedCursors = linkedSetOf(0L)
    private val loadMutex = Mutex()

    override suspend fun load(params: LoadParams<Long>): LoadResult<Long, CommentThread> =
        loadMutex.withLock { loadPage(params) }

    private suspend fun loadPage(params: LoadParams<Long>): LoadResult<Long, CommentThread> {
        val cursor = params.key ?: 0L
        return try {
            if (postId <= 0L || pageSize <= 0) throw DataException(DataError.Parsing)
            if (cursor !in requestedCursors) throw DataException(DataError.Parsing)

            val response = remoteDataSource.getCommentList(
                postId = postId,
                lastCommentId = cursor,
                order = order.apiValue,
                size = pageSize,
                voteFaction = 0,
            )
            currentCoroutineContext().ensureActive()

            val rawNormalComments = response.normalComments.orEmpty()
            // Read the opaque cursor before mapping or removing duplicate ordinary comments.
            val nextCursor = rawNormalComments.lastOrNull()?.mainComment?.comment?.id
            val isFirstPage = cursor == 0L
            val pageIds = rawNormalComments.map { it.mainComment.comment.id }
            if (pageIds.any { it <= 0L } || response.normalNum < 0 || (isFirstPage && response.hotNum < 0)) {
                throw DataException(DataError.Parsing)
            }
            val newIds = pageIds.filterNot(loadedCommentIds::contains).toSet()
            val loadedCount = loadedCommentIds.size + newIds.size
            val normalTotal = response.normalNum
            // An empty page ends pagination even when the reported total exceeds loaded IDs.
            val hasMore = rawNormalComments.isNotEmpty() && loadedCount < normalTotal

            if (hasMore && (nextCursor == null || nextCursor <= 0L || nextCursor == cursor)) {
                throw DataException(DataError.Parsing)
            }
            if (hasMore && nextCursor != null && nextCursor in requestedCursors) {
                throw DataException(DataError.Parsing)
            }

            // Map the whole result before committing counters, so a failed page can be retried.
            val (pageData, metadata, remoteComments) = withContext(Dispatchers.Default) {
                val normal = rawNormalComments.distinctBy { it.mainComment.comment.id }
                    .map { it.toCommentThread() }
                // Later pages carry placeholders, never authoritative viewer actions.
                val hot = if (isFirstPage && order == CommentOrder.Hot) {
                    response.hotComments.orEmpty().distinctBy { it.mainComment.comment.id }
                        .map { it.toCommentThread() }
                } else emptyList()
                val data = normal.filter { it.mainComment.id !in loadedCommentIds }
                val firstPageMetadata = if (isFirstPage) {
                    CommentsMetadata(
                        hot,
                        response.hotNum,
                        normalTotal,
                    )
                } else null
                val comments = (hot + data).filter { it.mainComment.isVisible }
                    .distinctBy { it.mainComment.id }
                    .flatMap { listOf(it.mainComment) + it.replies.filter { reply -> reply.isVisible } }
                    .distinctBy { it.id }
                Triple(data, firstPageMetadata, comments)
            }

            currentCoroutineContext().ensureActive()
            if (invalid) return LoadResult.Invalid()
            val result = LoadResult.Page(
                data = pageData,
                prevKey = null,
                nextKey = nextCursor.takeIf { hasMore },
            )
            loadedCommentIds += newIds
            if (hasMore) requestedCursors += requireNotNull(nextCursor)
            onCommentsLoaded(remoteComments)
            if (metadata != null) onFirstPageLoaded(metadata)
            result
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            LoadResult.Error(exception.toDataException())
        }
    }

    override fun getRefreshKey(state: PagingState<Long, CommentThread>): Long? = null
}
