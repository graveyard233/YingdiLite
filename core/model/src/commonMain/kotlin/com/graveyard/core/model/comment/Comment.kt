package com.graveyard.core.model.comment

import com.graveyard.core.model.author.Author
import kotlinx.serialization.Serializable

/** A comment on a post (news article or community post), mapped from the network response. */
data class Comment(
    val id: Long,
    val content: String,
    val imageUrls: List<String>,
    val replyNum: Int,
    val likeNum: Int,
    val hateNum: Int,
    /** Unix timestamp in seconds. */
    val created: Long,
    val receiverId: Long,
    val receiverName: String,
    val authorDelete: Boolean,
    val isVisible: Boolean,
    val ipHome: String,
    val action: CommentVote,
    val author: Author,
)

/** A main comment and the reply preview returned with it. */
data class CommentThread(
    val mainComment: Comment,
    val replies: List<Comment>,
    val isManager: Boolean,
)

/** Only known hidden previews reduce the server count. Deleted but visible replies keep their slot. */
fun CommentThread.withVisibleReplies(): CommentThread {
    val visibleReplies = replies.filter { it.isVisible }
    val hiddenReplyCount = replies.size - visibleReplies.size
    if (hiddenReplyCount == 0) return this
    return copy(
        mainComment = mainComment.copy(
            replyNum = (mainComment.replyNum - hiddenReplyCount).coerceAtLeast(0),
        ),
        replies = visibleReplies,
    )
}

enum class CommentOrder(val apiValue: String) {
    Hot("hot"),
    Created("created"),
}

/** The authenticated viewer's state for a comment. */
@Serializable
enum class CommentVote { None, Like, Dislike }

enum class CommentVoteAction { Like, CancelLike, Dislike, CancelDislike }

/** Metadata returned alongside each comment-list response. */
data class CommentsMetadata(
    val hotComments: List<CommentThread> = emptyList(),
    val hotNum: Int = 0,
    val normalNum: Int = 0,
)
