package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.runtime.Composable
import com.graveyard.core.designsystem.component.comment.CommentAuthorUi
import com.graveyard.core.designsystem.component.comment.CommentThreadUi
import com.graveyard.core.designsystem.component.comment.CommentUi
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentThread
import com.graveyard.core.model.comment.CommentVote
import com.graveyard.feature.community.ui.component.relativeCommunityTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
@Composable
internal fun Comment.toCommentUi(): CommentUi {
    val time = relativeCommunityTime(created, Clock.System.now().epochSeconds)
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
