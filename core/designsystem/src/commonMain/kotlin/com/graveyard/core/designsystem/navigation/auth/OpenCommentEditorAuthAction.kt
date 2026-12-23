package com.graveyard.core.designsystem.navigation.auth

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Minimal, serializable editor destination carried through the authentication flow. */
@Serializable
@SerialName("comment.openEditor")
data class OpenCommentEditorAuthAction(
    val postId: Long,
    val parentId: Long,
    val rootCommentId: Long? = null,
    val authorName: String,
    val excerpt: String,
    val imageCount: Int = 0,
    val authorId: Long? = null,
) : AuthContinuation
