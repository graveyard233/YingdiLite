package com.graveyard.feature.news.navigation

import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 登录后恢复关系菜单，仍由用户点击具体操作。 */
@Serializable
@SerialName("user.openRelationship")
data object UserRelationshipAuthAction : AuthContinuation
