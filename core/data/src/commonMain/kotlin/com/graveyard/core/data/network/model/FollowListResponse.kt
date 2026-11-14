package com.graveyard.core.data.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `POST /web/user/follow-list` 的关注 / 粉丝列表响应。 */
@Serializable
internal data class FollowListResponse(
    /** 该关系下的总条数，不是当前页条数。 */
    val total: Int = 0,

    /** 当前页数据，无数据时接口可能返回 `null`。 */
    val list: List<FollowUserResponse>? = null,
)

/** 关注 / 粉丝列表中的用户，字段结构与评论作者不同。 */
@Serializable
internal data class FollowUserResponse(
    @SerialName("user_id")
    val userId: Long = 0L,

    val nickname: String = "",

    val avatar: String = "",

    /** 经验值，沿用用户资料的积分类型。 */
    @SerialName("credits_score")
    val creditsScore: Long = 0L,

    @SerialName("in_use_medals")
    val inUseMedals: UserMedals = UserMedals(),

    /** 原始互关标记，已知有 0 / 1 / 2；具体枚举语义尚未确认。 */
    @SerialName("mutual_follow")
    val mutualFollow: Int = 0,
)
