package com.graveyard.feature.news.viewmodel

import com.graveyard.core.data.comment.PostCommentVotes

/** Shared by one article navigation entry and its reply destinations. */
class ArticleReadingSession internal constructor(
    val postId: Long,
    private val postCommentVotes: PostCommentVotes,
) {
    internal val mutations = CommentMutationStore()
    internal val votes = postCommentVotes.acquire(postId)

    internal fun close() {
        postCommentVotes.release(postId)
        mutations.clear()
    }
}
