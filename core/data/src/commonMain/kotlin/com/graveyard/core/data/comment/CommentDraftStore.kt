package com.graveyard.core.data.comment

/** 单次阅读的内存草稿。主评论用 0，回复用被回复行的 ID，同楼不同目标互不覆盖。 */
class CommentDraftStore {
    data class Draft(
        val text: String = "",
        val attachments: List<CommentAttachment> = emptyList(),
        /** 附件 ID 到上传地址，保留图片与表情在 attachments 中的原始顺序。 */
        val uploadedImages: Map<String, String> = emptyMap(),
    )

    private data class Key(val userId: Long, val parentId: Long)
    private val drafts = mutableMapOf<Key, Draft>()

    fun get(userId: Long, parentId: Long): Draft = drafts[Key(userId, parentId)] ?: Draft()

    fun save(userId: Long, parentId: Long, draft: Draft) {
        if (draft.text.isEmpty() && draft.attachments.isEmpty()) {
            remove(userId, parentId)
        } else {
            drafts[Key(userId, parentId)] = draft
        }
    }

    fun remove(userId: Long, parentId: Long) {
        drafts.remove(Key(userId, parentId))
    }

    fun clear() = drafts.clear()
}
