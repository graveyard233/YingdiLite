package com.graveyard.feature.community.navigation

import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.model.comment.CommentVote
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("community.comment.setVote")
data class CommunityCommentVoteAuthAction(
    val postId: Long,
    val commentId: Long,
    val vote: CommentVote,
) : AuthContinuation
