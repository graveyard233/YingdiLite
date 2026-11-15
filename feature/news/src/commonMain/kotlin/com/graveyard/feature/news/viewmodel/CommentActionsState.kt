package com.graveyard.feature.news.viewmodel

/** 页面内的临时菜单目标；不携带评论正文，也不进入导航返回栈。 */
internal data class CommentActionsState(
    val targetUserId: Long,
    val targetUsername: String,
    val targetAvatarUrl: String,
    val deleteCommentId: Long? = null,
)
