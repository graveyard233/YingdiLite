package com.graveyard.core.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.graveyard.core.data.mapper.toCommunityPost
import com.graveyard.core.data.network.YingdiData
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.data.result.toDataException
import com.graveyard.core.model.community.CommunityPost
import com.graveyard.core.model.community.CommunityPostOrder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * 板块帖子列表的页码分页。
 *
 * 接口没有总数和 `has_more`：返回空列表或条数少于 [pageSize] 时结束分页。
 * `order=created` 的结果并不严格按时间排序，而且置顶类帖子会跨页重复出现，
 * 所以这里按帖子 id 去重；去重只影响展示数据，翻页判断使用原始条数。
 */
internal class CommunityPostPagingSource(
    private val remoteDataSource: YingdiData,
    private val tagId: Int,
    private val order: CommunityPostOrder,
    private val pageSize: Int,
) : PagingSource<Int, CommunityPost>() {
    private val loadedPostIds = linkedSetOf<Long>()

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, CommunityPost> {
        val page = params.key ?: 1
        return try {
            if (tagId <= 0 || pageSize <= 0 || page <= 0) throw DataException(DataError.Parsing)
            // The API uses page numbers, so changing size would shift page boundaries.
            val response = remoteDataSource.getCommunityPostList(
                page = page,
                size = pageSize,
                tagId = tagId,
                order = order.apiValue,
            )
            currentCoroutineContext().ensureActive()

            val rawPosts = response.posts.orEmpty()
            val hasMore = rawPosts.size >= pageSize

            // Map before committing IDs so a failed page can be retried without losing items.
            val pageData = withContext(Dispatchers.Default) {
                rawPosts.distinctBy { it.post.id }
                    .map { it.toCommunityPost() }
                    .filter { it.id !in loadedPostIds }
            }
            currentCoroutineContext().ensureActive()
            if (invalid) return LoadResult.Invalid()

            loadedPostIds += pageData.map { it.id }
            LoadResult.Page(
                data = pageData,
                prevKey = if (page == 1) null else page - 1,
                nextKey = if (hasMore) page + 1 else null,
            )
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            currentCoroutineContext().ensureActive()
            LoadResult.Error(exception.toDataException())
        }
    }

    /** Refresh always restarts from page 1 so the dedupe set and page boundaries stay consistent. */
    override fun getRefreshKey(state: PagingState<Int, CommunityPost>): Int? = null
}
