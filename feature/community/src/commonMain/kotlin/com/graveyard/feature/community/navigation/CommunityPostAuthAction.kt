package com.graveyard.feature.community.navigation

import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.model.post.PostVote
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface CommunityPostAuthAction : AuthContinuation {
    val postId: Long

    @Serializable
    @SerialName("community.post.setVote")
    data class SetVote(override val postId: Long, val vote: PostVote) : CommunityPostAuthAction

    @Serializable
    @SerialName("community.post.setCollected")
    data class SetCollected(override val postId: Long, val collected: Boolean) : CommunityPostAuthAction
}
