package com.graveyard.feature.news.navigation

import com.graveyard.core.data.post.PostInteractionIntent
import com.graveyard.core.model.post.PostVote
import com.graveyard.core.model.comment.CommentVote
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Desired state, rather than a click to replay against the newly signed-in user's state. */
@Serializable
sealed interface ArticleAuthAction : AuthContinuation {
    val postId: Long

    @Serializable
    @SerialName("article.setVote")
    data class SetVote(override val postId: Long, val vote: PostVote) : ArticleAuthAction

    @Serializable
    @SerialName("article.setCollected")
    data class SetCollected(override val postId: Long, val collected: Boolean) : ArticleAuthAction

    /** Login resumes the editor; sending still requires the user's send action. */
    @Serializable
    @SerialName("article.openCommentEditor")
    data class OpenCommentEditor(
        override val postId: Long,
        val parentId: Long = 0L,
        val rootCommentId: Long? = null,
        val authorName: String,
        val excerpt: String,
        val imageCount: Int = 0,
    ) : ArticleAuthAction

    @Serializable
    @SerialName("article.setCommentVote")
    data class SetCommentVote(
        override val postId: Long,
        val commentId: Long,
        val vote: CommentVote,
    ) : ArticleAuthAction
}

/** 只有文章本身的点火、点踩、收藏走公共互动流程；评论相关的续接返回 null。 */
internal fun ArticleAuthAction.toIntent(): PostInteractionIntent? = when (this) {
    is ArticleAuthAction.SetVote -> PostInteractionIntent.SetVote(postId, vote)
    is ArticleAuthAction.SetCollected -> PostInteractionIntent.SetCollected(postId, collected)
    is ArticleAuthAction.OpenCommentEditor, is ArticleAuthAction.SetCommentVote -> null
}

internal fun PostInteractionIntent.toAuthAction(): ArticleAuthAction = when (this) {
    is PostInteractionIntent.SetVote -> ArticleAuthAction.SetVote(postId, vote)
    is PostInteractionIntent.SetCollected -> ArticleAuthAction.SetCollected(postId, collected)
}
