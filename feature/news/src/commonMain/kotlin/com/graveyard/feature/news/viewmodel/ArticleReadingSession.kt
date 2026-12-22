package com.graveyard.feature.news.viewmodel

import com.graveyard.core.data.comment.PostCommentVotes
import kotlinx.coroutines.flow.combine

/** Shared by one article navigation entry and its reply destinations. */
class ArticleReadingSession internal constructor(
    val postId: Long,
    private val postCommentVotes: PostCommentVotes,
) {
    internal val mutations = CommentMutationStore()
    internal val votes = postCommentVotes.acquire(postId)
    internal val commentChanges = combine(mutations.state, votes.deletions.state) { local, deletions ->
        local.copy(deletions = deletions)
    }

    internal fun close() {
        postCommentVotes.release(postId)
        mutations.clear()
    }
}
