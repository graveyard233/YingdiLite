package com.graveyard.core.model.user

/** 用户主页资料，包含当前登录用户与该用户的关系。 */
data class UserInfo(
    val userId: Long,
    val nickname: String,
    val avatar: String,
    val backgroundImage: String,
    val personalRemark: String,
    val creditsScore: Long,
    val postTotal: Long,
    val follower: Long,
    val following: Long,
    val isFollowed: Boolean,
    val isBlocked: Boolean,
    val likeTotal: Long,
    val ipHome: String,
    val status: Int,
    /** 封禁结束时间，Unix 秒级时间戳；0 表示未被封禁。 */
    val bannedTime: Long,
    val inUseMedals: UserMedals,
    val socialAccounts: List<SocialAccount>,
)

data class UserMedals(
    val badges: List<String>,
    val border: String,
    val nameColor: String,
)

/** 一条游戏账号绑定；同一游戏可以绑定多个账号。 */
data class SocialAccount(
    val account: String,
    val img: String,
    val socialName: String,
    val type: Int,
)
