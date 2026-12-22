package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.comment.CommentActionsController
import com.graveyard.core.data.comment.CommentDeletions
import com.graveyard.core.data.comment.CommentVoteIntent
import com.graveyard.core.data.comment.CommentVoteSource
import com.graveyard.core.data.result.DataError
import com.graveyard.core.designsystem.component.comment.CommentItemActions
import com.graveyard.core.designsystem.component.comment.CommentVoteVisualState
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthResult
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentVote
import com.graveyard.feature.community.navigation.CommunityCommentVoteAuthAction
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_comment_auth_dislike
import yingdilite.feature.community.generated.resources.community_comment_auth_like
import yingdilite.feature.community.generated.resources.community_comment_vote_failed
import yingdilite.feature.community.generated.resources.community_comment_vote_missing

internal class CommunityCommentActionsBinding(
    val states: Map<Long, CommentVoteVisualState> = emptyMap(),
    val deletions: CommentDeletions = CommentDeletions(),
    private val viewerId: Long? = null,
    private val blockedUserIds: Set<Long> = emptySet(),
    private val onMore: ((Comment, Long) -> Unit)? = null,
    private val onClick: ((Comment, CommentVote) -> Unit)? = null,
    private val onReply: ((Comment, Long) -> Unit)? = null,
) {
    fun forPane(visible: Boolean) = if (visible) this else CommunityCommentActionsBinding(states, deletions)

    fun actions(onViewReplies: ((Long) -> Unit)? = null, find: (Long) -> Comment?): CommentItemActions =
        CommentItemActions(
            interactionsEnabled = false,
            moreEnabled = onMore != null,
            viewerId = viewerId,
            onMoreClicked = { id, parentId -> find(id)?.let { onMore?.invoke(it, parentId) } },
            onViewReplies = onViewReplies,
            voteEnabled = onClick != null,
            replyEnabled = onReply != null,
            onReplyClick = { id, rootId -> find(id)?.let { comment ->
                if (comment.id > 0L && comment.isVisible && !comment.authorDelete &&
                    comment.id !in deletions.deletedIds && comment.id !in deletions.pendingIds &&
                    comment.author.id !in blockedUserIds
                ) onReply?.invoke(comment, rootId)
            } },
            onLikeClicked = { id, _ -> find(id)?.let { onClick?.invoke(it, CommentVote.Like) } },
            onDislikeClicked = { id, _ -> find(id)?.let { onClick?.invoke(it, CommentVote.Dislike) } },
        )
}

/** Each route consumes its own auth result and feedback. Both Pager pages use the same callbacks. */
@Composable
internal fun rememberCommunityCommentActionsBinding(
    source: CommentVoteSource,
    actions: CommentActionsController,
    postId: Long,
    interactive: Boolean,
    available: Boolean,
    authState: AuthState,
    authResult: AuthResult?,
    onTakeAuthResult: (AuthResult) -> AuthResult?,
    onRequireLogin: (AuthContinuation, String) -> Unit,
    canInteractNow: () -> Boolean,
    snackbar: SnackbarHostState,
    onReply: ((Comment, Long) -> Unit)? = null,
    blockedUserIds: Set<Long> = emptySet(),
): CommunityCommentActionsBinding {
    val viewer by source.account.collectAsState()
    val deletions by actions.deletions.collectAsState()
    val userId = (authState as? AuthState.Authenticated)?.userId
    val guest = authState == AuthState.Guest
    val active by rememberUpdatedState<() -> Boolean>({ interactive && available && canInteractNow() })
    val loginLike = stringResource(Res.string.community_comment_auth_like)
    val loginDislike = stringResource(Res.string.community_comment_auth_dislike)
    val failed = stringResource(Res.string.community_comment_vote_failed)
    val missing = stringResource(Res.string.community_comment_vote_missing)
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
        val action = result.request.continuation as? CommunityCommentVoteAuthAction ?: return@LaunchedEffect
        if (!interactive || userId != result.userId || !canInteractNow()) return@LaunchedEffect
        if (!available || action.postId != postId) {
            onTakeAuthResult(result)
            return@LaunchedEffect
        }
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
    ) return CommunityCommentActionsBinding(states, deletions)
    return CommunityCommentActionsBinding(
        states = states,
        deletions = deletions,
        viewerId = userId,
        blockedUserIds = blockedUserIds,
        onMore = { comment, parentId -> if (active()) actions.open(comment, parentId) },
        onClick = { comment, direction ->
            if (active()) {
                if (guest) source.prepareLogin(comment, direction)?.let { intent ->
                    onRequireLogin(
                        CommunityCommentVoteAuthAction(intent.postId, intent.commentId, intent.vote),
                        if (direction == CommentVote.Like) loginLike else loginDislike,
                    )
                } else {
                    source.vote(viewer, comment, direction)
                }
            }
        },
        onReply = onReply?.let { callback -> { comment, rootId -> if (active()) callback(comment, rootId) } },
    )
}
