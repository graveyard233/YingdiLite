package com.graveyard.core.model.user

/** 关注 / 粉丝列表的一页数据，total 为总人数。 */
data class FollowList(
    val total: Int,
    val users: List<FollowUser>,
)

data class FollowUser(
    val userId: Long,
    val nickname: String,
    val avatar: String,
    val creditsScore: Long,
    val badges: List<String>,
    val avatarBorder: String,
    val nameColor: String,
    /** 保留接口原始值，不推断尚未确认的 0 / 1 / 2 语义。 */
    val mutualFollow: Int,
)

/** 接口只支持关注与粉丝，不支持屏蔽列表。 */
enum class FollowRelationType {
    Following,
    Follower,
}
