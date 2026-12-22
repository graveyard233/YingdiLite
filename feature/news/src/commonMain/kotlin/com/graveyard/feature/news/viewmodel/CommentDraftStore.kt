package com.graveyard.feature.news.viewmodel

import com.graveyard.core.designsystem.component.ReplyAttachment

/** In-memory drafts shared by editor controllers attached to the same active parent post. */
class CommentDraftStore {
    internal data class Draft(
        val text: String,
        val attachments: List<ReplyAttachment>,
        val uploadedImages: Map<ReplyAttachment.Local, String>,
    )

    private data class Key(val scope: String, val postId: Long, val userId: Long, val parentId: Long)
    private val drafts = mutableMapOf<Key, Draft>()
    private val cleared = mutableSetOf<Key>()

    internal fun get(scope: String, postId: Long, userId: Long, parentId: Long): Draft? = drafts[Key(scope, postId, userId, parentId)]
    internal fun save(scope: String, postId: Long, userId: Long, parentId: Long, draft: Draft) {
        val key = Key(scope, postId, userId, parentId)
        cleared.remove(key)
        drafts[key] = draft
    }
    internal fun remove(scope: String, postId: Long, userId: Long, parentId: Long) {
        val key = Key(scope, postId, userId, parentId)
        drafts.remove(key)
        cleared += key
    }
    internal fun wasCleared(scope: String, postId: Long, userId: Long, parentId: Long) =
        Key(scope, postId, userId, parentId) in cleared
    internal fun clear(scope: String, postId: Long, userId: Long) {
        drafts.keys.removeAll { it.scope == scope && it.postId == postId && it.userId == userId }
        cleared.removeAll { it.scope == scope && it.postId == postId && it.userId == userId }
    }
    fun clearPost(scope: String, postId: Long) {
        drafts.keys.removeAll { it.scope == scope && it.postId == postId }
        cleared.removeAll { it.scope == scope && it.postId == postId }
    }
}
