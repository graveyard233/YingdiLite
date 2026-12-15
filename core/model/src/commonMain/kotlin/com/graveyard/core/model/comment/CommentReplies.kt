package com.graveyard.core.model.comment

enum class CommentReplyOrder(val apiValue: String) {
    Ascending("asc"),
    Descending("desc"),
}

/** The main comment returned alongside a page of replies. */
data class CommentRepliesMetadata(
    val mainComment: Comment,
    val isManager: Boolean,
)
