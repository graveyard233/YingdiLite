package com.graveyard.feature.news.viewmodel

import com.graveyard.core.data.comment.CommentVoteCoordinator
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.CommentRepository
import kotlinx.coroutines.CoroutineScope

/** Shared by one article navigation entry and its reply destinations. */
class ArticleReadingSession internal constructor(
    val postId: Long,
    scope: CoroutineScope,
    commentRepository: CommentRepository,
    authRepository: AuthRepository,
) {
    internal val mutations = CommentMutationStore()
    internal val votes = CommentVoteCoordinator(postId, scope, commentRepository, authRepository)

    internal fun close() {
        votes.close()
        mutations.clear()
    }
}
