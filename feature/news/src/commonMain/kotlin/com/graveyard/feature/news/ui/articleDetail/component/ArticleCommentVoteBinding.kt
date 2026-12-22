package com.graveyard.feature.news.ui.articleDetail.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.comment.CommentVoteIntent
import com.graveyard.core.data.comment.CommentVoteSource
import com.graveyard.core.data.result.DataError
import com.graveyard.core.designsystem.component.comment.CommentItemActions
import com.graveyard.core.designsystem.component.comment.CommentVoteVisualState
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthResult
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentVote
import com.graveyard.feature.news.navigation.ArticleAuthAction
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_comment_auth_dislike
import yingdilite.feature.news.generated.resources.article_comment_auth_like
import yingdilite.feature.news.generated.resources.article_comment_vote_failed
import yingdilite.feature.news.generated.resources.article_comment_vote_missing

internal class ArticleCommentVoteBinding(
    val states: Map<Long, CommentVoteVisualState> = emptyMap(),
    private val viewerId: Long? = null,
    private val onClick: ((Comment, CommentVote) -> Unit)? = null,
) {
    /** A hidden pager page or a page under a sheet keeps its vote states but ignores clicks. */
    fun forPane(visible: Boolean) = if (visible) this else ArticleCommentVoteBinding(states)

    fun actions(
        onMoreClicked: (Comment, Long) -> Unit,
        onReplyClick: (Comment, Long) -> Unit,
        onViewReplies: ((Long) -> Unit)? = null,
        find: (Long) -> Comment?,
    ): CommentItemActions = CommentItemActions(
        onLikeClicked = { id, _ -> find(id)?.let { onClick?.invoke(it, CommentVote.Like) } },
        onDislikeClicked = { id, _ -> find(id)?.let { onClick?.invoke(it, CommentVote.Dislike) } },
        onMoreClicked = { id, parentId -> find(id)?.let { onMoreClicked(it, parentId) } },
        onReplyClick = { id, parentId -> find(id)?.let { onReplyClick(it, parentId) } },
        onViewReplies = onViewReplies,
        voteEnabled = onClick != null,
        moreEnabled = onClick != null,
        viewerId = viewerId,
    )
}

/** Each route consumes its own comment-vote auth result and feedback, apart from article interactions. */
@Composable
internal fun rememberArticleCommentVoteBinding(
    source: CommentVoteSource,
    postId: Long,
    interactive: Boolean,
    authState: AuthState,
    authResult: AuthResult?,
    onTakeAuthResult: (AuthResult) -> AuthResult?,
    onRequireLogin: (AuthContinuation, String) -> Unit,
    canInteractNow: () -> Boolean,
    snackbar: SnackbarHostState,
): ArticleCommentVoteBinding {
    val viewer by source.account.collectAsState()
    val userId = (authState as? AuthState.Authenticated)?.userId
    val guest = authState == AuthState.Guest
    val available = postId > 0L
    val active by rememberUpdatedState<() -> Boolean>({ interactive && available && canInteractNow() })
    val loginLike = stringResource(Res.string.article_comment_auth_like)
    val loginDislike = stringResource(Res.string.article_comment_auth_dislike)
    val failed = stringResource(Res.string.article_comment_vote_failed)
    val missing = stringResource(Res.string.article_comment_vote_missing)
    val coordinator = viewer.coordinator
    val states: Map<Long, CommentVoteVisualState> = if (userId != null && viewer.userId == userId && coordinator != null) {
        key(viewer) {
            val votes by coordinator.states.collectAsState()
            remember(votes) {
                votes.mapValues { (_, vote) ->
                    CommentVoteVisualState(
                        liked = vote.vote == CommentVote.Like,
                        disliked = vote.vote == CommentVote.Dislike,
                        likeNum = vote.likeNum,
                        hateNum = vote.hateNum,
                        isPending = vote.isPending,
                        cooldownUntilMillis = vote.cooldownUntilMillis,
                    )
                }
            }
        }
    } else emptyMap()

    LaunchedEffect(authResult, interactive, available, userId, viewer) {
        val result = authResult ?: return@LaunchedEffect
        val action = result.request.continuation as? ArticleAuthAction.SetCommentVote ?: return@LaunchedEffect
        if (!interactive || userId != result.userId || !canInteractNow()) return@LaunchedEffect
        if (!available || action.postId != postId) {
            onTakeAuthResult(result)
            return@LaunchedEffect
        }
        // 等待会话池切换到新账号，再按原意提交。
        if (viewer.userId != userId) return@LaunchedEffect
        onTakeAuthResult(result) ?: return@LaunchedEffect
        source.resume(viewer, CommentVoteIntent(action.postId, action.commentId, action.vote))
    }
    LaunchedEffect(source, viewer, snackbar) {
        source.failures.collect { failure ->
            if (failure.account !== viewer || !active()) return@collect
            val message = when (val error = failure.error) {
                null -> missing
                is DataError.Business -> error.retMsg?.takeIf { it.isNotBlank() } ?: failed
                else -> failed
            }
            snackbar.showSnackbar(message)
        }
    }

    if (!interactive || !available || authState == AuthState.Restoring || authResult != null ||
        viewer.userId != userId
    ) return ArticleCommentVoteBinding(states)
    return ArticleCommentVoteBinding(states, userId) { comment, direction ->
        if (active()) {
            if (guest) {
                source.prepareLogin(comment, direction)?.let { intent ->
                    onRequireLogin(
                        ArticleAuthAction.SetCommentVote(intent.postId, intent.commentId, intent.vote),
                        if (direction == CommentVote.Like) loginLike else loginDislike,
                    )
                }
            } else {
                source.vote(viewer, comment, direction)
            }
        }
    }
}
