package com.graveyard.feature.community.navigation

import com.graveyard.core.data.post.PostInteractionIntent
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

internal fun CommunityPostAuthAction.toIntent(): PostInteractionIntent = when (this) {
    is CommunityPostAuthAction.SetVote -> PostInteractionIntent.SetVote(postId, vote)
    is CommunityPostAuthAction.SetCollected -> PostInteractionIntent.SetCollected(postId, collected)
}

internal fun PostInteractionIntent.toAuthAction(): CommunityPostAuthAction = when (this) {
    is PostInteractionIntent.SetVote -> CommunityPostAuthAction.SetVote(postId, vote)
    is PostInteractionIntent.SetCollected -> CommunityPostAuthAction.SetCollected(postId, collected)
}
