package com.graveyard.core.designsystem.component.comment

import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** 评论项展示所需的作者信息，由业务层从领域模型映射，避免 UI 层依赖 core:model。 */
data class CommentAuthorUi(
    val id: Long,
    val username: String,
    val avatarUrl: String,
    val level: Int,
    val badges: List<String>,
)

/** 单条评论的展示数据。时间与地点由业务层格式化后通过 [metadataText] 传入。 */
data class CommentUi(
    val id: Long,
    val author: CommentAuthorUi,
    val content: String,
    val receiverName: String,
    val metadataText: String,
    val imageUrls: List<String>,
    val replyNum: Int,
    val likeNum: Int,
    val hateNum: Int,
    val liked: Boolean = false,
    val disliked: Boolean = false,
    val isDeleted: Boolean = false,
)

/** 主评论及其回复预览。 */
data class CommentThreadUi(
    val mainComment: CommentUi,
    val replies: List<CommentUi>,
    val isManager: Boolean,
)

/** 评论投票的展示状态；业务层负责把投票、pending 与冷却时间换算到这里。 */
data class CommentVoteVisualState(
    val liked: Boolean,
    val disliked: Boolean,
    val likeNum: Int,
    val hateNum: Int,
    val isPending: Boolean = false,
    val cooldownUntilMillis: Long = 0L,
) {
    val isCoolingDown: Boolean get() = cooldownUntilMillis > nowMillis()
}

/** 评论项交互回调；使用 id 而非业务模型，保持 UI 组件与领域类型解耦。 */
data class CommentItemActions(
    val onLikeClicked: (commentId: Long, parentCommentId: Long) -> Unit = { _, _ -> },
    val onDislikeClicked: (commentId: Long, parentCommentId: Long) -> Unit = { _, _ -> },
    val onMoreClicked: ((commentId: Long, parentCommentId: Long) -> Unit)? = null,
    val onReplyClick: (commentId: Long, parentCommentId: Long) -> Unit = { _, _ -> },
    val onViewReplies: ((commentId: Long) -> Unit)? = null,
    /** 只读页面仍显示操作区，查看全部回复单独由 onViewReplies 控制。 */
    val interactionsEnabled: Boolean = true,
    val voteEnabled: Boolean = interactionsEnabled,
    val moreEnabled: Boolean = interactionsEnabled,
    val replyEnabled: Boolean = interactionsEnabled,
    val viewerId: Long? = null,
) {
    internal fun canOpenMenu(comment: CommentUi) =
        moreEnabled && comment.id > 0 && comment.author.id > 0 &&
            (!comment.isDeleted || viewerId != comment.author.id)
}

@OptIn(ExperimentalTime::class)
private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()
