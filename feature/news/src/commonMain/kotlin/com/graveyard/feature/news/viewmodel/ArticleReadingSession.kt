package com.graveyard.feature.news.viewmodel

import com.graveyard.core.data.comment.CommentDraftStore
import com.graveyard.core.data.comment.PostCommentVotes
import com.graveyard.core.data.comment.CommentMutationStore
import com.graveyard.core.data.post.PostKind
import kotlinx.coroutines.flow.combine

/** Shared by one article navigation entry and its reply destinations. */
class ArticleReadingSession internal constructor(
    val postId: Long,
    private val postCommentVotes: PostCommentVotes,
) {
    internal val votes = postCommentVotes.acquire(postId, PostKind.News)
    internal val drafts = CommentDraftStore()
    internal val mutations: CommentMutationStore get() = votes.mutations
    internal val commentChanges = combine(mutations.state, votes.deletions.state) { local, deletions ->
        local.copy(deletions = deletions)
    }

    internal fun close() {
        drafts.clear()
        postCommentVotes.release(postId, PostKind.News)
    }
}
