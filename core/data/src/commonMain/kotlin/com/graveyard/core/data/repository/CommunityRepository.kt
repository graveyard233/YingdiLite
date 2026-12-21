package com.graveyard.core.data.repository

import androidx.paging.PagingData
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.community.CommunityPost
import com.graveyard.core.model.community.CommunityPostDetail
import com.graveyard.core.model.community.CommunityPostOrder
import com.graveyard.core.model.post.PostVote
import com.graveyard.core.model.community.CommunityTopPost
import kotlinx.coroutines.flow.Flow

interface CommunityRepository {
    /** 板块置顶帖。[tagId] 为板块标签 id，例如炉石传说是 `17`。 */
    suspend fun getTopPosts(tagId: Int): DataResult<List<CommunityTopPost>>

    /**
     * 板块帖子列表。切换 [order] 时调用方应重新调用本方法获取新的 flow，
     * 并自行在生命周期范围内缓存。
     */
    fun getPosts(
        tagId: Int,
        order: CommunityPostOrder = CommunityPostOrder.Created,
        pageSize: Int = 30,
    ): Flow<PagingData<CommunityPost>>

    /** 仅凭帖子 ID 读取全文，允许从列表之外进入。 */
    suspend fun getPostDetail(postId: Long): CommunityPostResult

    suspend fun setPostVote(postId: Long, vote: PostVote, userId: Long): DataResult<Unit>

    suspend fun togglePostCollection(postId: Long, userId: Long): DataResult<Unit>
}

/** 不根据错误页文案推断帖子被删除、封禁或用户权限。 */
sealed interface CommunityPostResult {
    data class Content(val post: CommunityPostDetail) : CommunityPostResult
    data class Failure(val error: DataError) : CommunityPostResult
    enum class Unavailable : CommunityPostResult { Hidden, AccessDenied, NotFound }
}
