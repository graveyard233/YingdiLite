package com.graveyard.core.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.graveyard.core.data.mapper.toCommunityTopPost
import com.graveyard.core.data.network.YingdiData
import com.graveyard.core.data.network.networkData.CommunityPostHiddenException
import com.graveyard.core.data.paging.CommunityPostPagingSource
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.data.result.toDataException
import com.graveyard.core.model.community.CommunityPost
import com.graveyard.core.model.community.CommunityPostOrder
import com.graveyard.core.model.post.PostVote
import com.graveyard.core.model.community.CommunityTopPost
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

internal class DefaultCommunityRepository(
    private val remoteDataSource: YingdiData,
    private val postInteractionWriter: PostInteractionWriter,
) : CommunityRepository {
    override suspend fun getTopPosts(tagId: Int): DataResult<List<CommunityTopPost>> {
        return try {
            if (tagId <= 0) throw DataException(DataError.Parsing)
            val response = remoteDataSource.getCommunityTopPostList(tagId)
            val posts = withContext(Dispatchers.Default) {
                response.posts.orEmpty()
                    .distinctBy { it.id }
                    .map { it.toCommunityTopPost() }
            }
            currentCoroutineContext().ensureActive()
            DataResult.Success(posts)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            DataResult.Failure(exception.toDataException().error)
        }
    }

    override fun getPosts(
        tagId: Int,
        order: CommunityPostOrder,
        pageSize: Int,
    ): Flow<PagingData<CommunityPost>> {
        require(tagId > 0) { "tagId must be positive" }
        require(pageSize > 0) { "pageSize must be greater than zero" }

        return Pager(
            config = PagingConfig(
                pageSize = pageSize,
                initialLoadSize = pageSize,
                enablePlaceholders = false,
                prefetchDistance = (pageSize / 2).coerceAtLeast(1),
            ),
            initialKey = 1,
            pagingSourceFactory = {
                CommunityPostPagingSource(
                    remoteDataSource = remoteDataSource,
                    tagId = tagId,
                    order = order,
                    pageSize = pageSize,
                )
            },
        ).flow
    }

    override suspend fun setPostVote(postId: Long, vote: PostVote, userId: Long): DataResult<Unit> =
        postInteractionWriter.setVote(postId, vote, userId)

    override suspend fun togglePostCollection(postId: Long, userId: Long): DataResult<Unit> =
        postInteractionWriter.toggleCollection(postId, userId)

    override suspend fun getPostDetail(postId: Long): CommunityPostResult = try {
        if (postId <= 0L) throw DataException(DataError.Parsing)
        CommunityPostResult.Content(remoteDataSource.getCommunityPostDetail(postId))
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: CommunityPostHiddenException) {
        currentCoroutineContext().ensureActive()
        CommunityPostResult.Unavailable.Hidden
    } catch (exception: Exception) {
        currentCoroutineContext().ensureActive()
        exception.toDataException().error.toCommunityPostResult()
    }
}

internal fun DataError.toCommunityPostResult(): CommunityPostResult = when ((this as? DataError.Http)?.statusCode) {
    403 -> CommunityPostResult.Unavailable.AccessDenied
    404, 410 -> CommunityPostResult.Unavailable.NotFound
    else -> CommunityPostResult.Failure(this)
}
