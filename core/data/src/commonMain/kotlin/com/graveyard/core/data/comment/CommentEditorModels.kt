package com.graveyard.core.data.comment

/** 登录续接只需要目标快照。parentId 是被点行，rootCommentId 是所属主楼。 */
data class CommentEditorTarget(
    val postId: Long,
    val parentId: Long,
    val rootCommentId: Long?,
    val authorName: String,
    val excerpt: String,
    val imageCount: Int = 0,
    val authorId: Long? = null,
)

/** id 标识一次选择，同一张表情可重复添加。表情资源只在 UI 层解析。 */
sealed interface CommentAttachment {
    val id: String

    data class Local(
        override val id: String,
        val bytes: ByteArray,
        val mimeType: String,
        val sourceKey: String,
    ) : CommentAttachment

    data class Sticker(
        override val id: String,
        val packId: String,
        val stickerId: String,
        val remoteUrl: String,
    ) : CommentAttachment
}

sealed interface CommentEditorError {
    data object Empty : CommentEditorError
    data object UploadFailed : CommentEditorError
    data object SendFailed : CommentEditorError
    data object Unconfirmed : CommentEditorError
    data object Unavailable : CommentEditorError
    data class Server(val message: String) : CommentEditorError
}
