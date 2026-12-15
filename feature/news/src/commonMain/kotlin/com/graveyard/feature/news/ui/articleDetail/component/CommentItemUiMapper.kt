package com.graveyard.feature.news.ui.articleDetail.component

import androidx.compose.runtime.Composable
import com.graveyard.core.designsystem.component.comment.CommentAuthorUi
import com.graveyard.core.designsystem.component.comment.CommentThreadUi
import com.graveyard.core.designsystem.component.comment.CommentUi
import com.graveyard.core.designsystem.component.comment.CommentVoteVisualState
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentThread
import com.graveyard.core.model.comment.CommentVote
import com.graveyard.feature.news.ui.newsList.component.relativeNewsTime
import com.graveyard.feature.news.viewmodel.CommentVoteUiState
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
@Composable
internal fun Comment.toCommentUi(): CommentUi {
    val time = relativeNewsTime(created, Clock.System.now().epochSeconds)
    val location = ipHome.takeUnless {
        it.isBlank() || it.equals("未知地点", ignoreCase = true) || it.equals("unknown", ignoreCase = true)
    }
    return CommentUi(
        id = id,
        author = CommentAuthorUi(
            id = author.id,
            username = author.username,
            avatarUrl = author.head,
            level = author.level,
            badges = author.badges,
        ),
        content = content,
        receiverName = receiverName,
        metadataText = listOfNotNull(time, location).joinToString(" · "),
        imageUrls = imageUrls,
        replyNum = replyNum,
        likeNum = likeNum,
        hateNum = hateNum,
        liked = action == CommentVote.Like,
        disliked = action == CommentVote.Dislike,
        isDeleted = authorDelete || !isVisible,
    )
}

@Composable
internal fun CommentThread.toCommentThreadUi(): CommentThreadUi = CommentThreadUi(
    mainComment = mainComment.toCommentUi(),
    replies = replies.map { reply -> reply.toCommentUi() },
    isManager = isManager,
)

internal fun CommentVoteUiState.toVisualState(): CommentVoteVisualState = CommentVoteVisualState(
    liked = vote == CommentVote.Like,
    disliked = vote == CommentVote.Dislike,
    likeNum = likeNum,
    hateNum = hateNum,
    isPending = isPending,
    cooldownUntilMillis = cooldownUntilMillis,
)

internal fun Map<Long, CommentVoteUiState>.toVisualStates(): Map<Long, CommentVoteVisualState> =
    mapValues { it.value.toVisualState() }
