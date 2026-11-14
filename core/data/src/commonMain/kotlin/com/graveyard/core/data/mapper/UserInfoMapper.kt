package com.graveyard.core.data.mapper

import com.graveyard.core.data.network.model.UserInfoResponse
import com.graveyard.core.model.user.SocialAccount
import com.graveyard.core.model.user.UserInfo
import com.graveyard.core.model.user.UserMedals

internal fun UserInfoResponse.toUserInfo(): UserInfo = UserInfo(
    userId = userId,
    nickname = nickname,
    avatar = avatar,
    backgroundImage = backgroundImage,
    personalRemark = personalRemark,
    creditsScore = creditsScore,
    postTotal = postTotal,
    follower = follower,
    following = following,
    isFollowed = isFollowed,
    isBlocked = isBlocked,
    likeTotal = likeTotal,
    ipHome = ipHome,
    status = status,
    bannedTime = bannedTime,
    inUseMedals = UserMedals(
        badges = inUseMedals.badges,
        border = inUseMedals.border,
        nameColor = inUseMedals.nameColor,
    ),
    socialAccounts = socialAccounts.orEmpty().map { account ->
        SocialAccount(
            account = account.account,
            img = account.img,
            socialName = account.socialName,
            type = account.type,
        )
    },
)
