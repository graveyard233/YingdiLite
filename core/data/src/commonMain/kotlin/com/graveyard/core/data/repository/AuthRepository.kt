package com.graveyard.core.data.repository

import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.auth.AuthUser
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.user.DailyTask
import com.graveyard.core.model.user.FollowList
import com.graveyard.core.model.user.FollowRelationType
import com.graveyard.core.model.user.ReadRecord
import com.graveyard.core.model.user.RelationshipAction
import com.graveyard.core.model.user.UserInfo
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    /** 不暴露 token；首次读盘完成前为 Restoring。 */
    val state: StateFlow<AuthState>

    suspend fun loginWithPhone(countryCode: String, phone: String, password: String): DataResult<Unit>
    suspend fun loginWithAccount(account: String, password: String): DataResult<Unit>
    suspend fun logout(): DataResult<Unit>
    suspend fun refreshCurrentUser(): DataResult<AuthUser>

    /** 当前账号当天的每日任务；每次都请求网络，不缓存。 */
    suspend fun getDailyTasks(): DataResult<List<DailyTask>>

    /** 查询当前登录用户的一页阅读历史，包含新闻和社区帖子，page 从 1 开始。 */
    suspend fun getReadRecordPage(
        userId: Long,
        page: Int = 1,
        size: Int = 10,
    ): DataResult<List<ReadRecord>>

    /** 读取目标用户资料及当前账号与其的关系；每次请求网络，不缓存。 */
    suspend fun getUserInfo(targetUserId: Long, userId: Long): DataResult<UserInfo>

    /** 查询自己或他人的关注 / 粉丝列表；page 从 0 开始，不缓存。 */
    suspend fun getFollowList(
        userId: Long,
        relationType: FollowRelationType,
        page: Int = 0,
        size: Int = 10,
    ): DataResult<FollowList>

    /** 接口成功时无响应体，由调用方按明确的 action 更新界面状态。 */
    suspend fun operateRelationship(
        targetUserId: Long,
        action: RelationshipAction,
        userId: Long,
    ): DataResult<Unit>
}
