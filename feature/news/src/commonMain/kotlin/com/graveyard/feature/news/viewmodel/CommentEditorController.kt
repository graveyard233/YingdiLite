package com.graveyard.feature.news.viewmodel

import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.NewsRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.designsystem.component.ReplyAttachment
import com.graveyard.core.designsystem.component.ReplyTarget
import com.graveyard.core.model.news.ArticleComment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.uuid.Uuid

enum class CommentMessage { Published, Deleted, Failed }

data class CommentFeedback(
    val id: Long,
    val message: CommentMessage? = null,
    val error: DataError? = null,
    val loginTarget: ReplyTarget? = null,
)

data class CommentEditorState(
    val visible: Boolean = false,
    val target: ReplyTarget? = null,
    val text: String = "",
    val attachments: List<ReplyAttachment> = emptyList(),
    val isSending: Boolean = false,
    val error: DataError? = null,
    val actionComment: ArticleComment? = null,
    val deletingId: Long? = null,
    val actionError: DataError? = null,
    val feedback: CommentFeedback? = null,
)

/** Owned by each existing ViewModel; only confirmed mutations enter the shared store. */
internal class CommentEditorController(
    private val postId: Long,
    private val scope: CoroutineScope,
    private val repository: NewsRepository,
    private val authRepository: AuthRepository,
    private val mutations: CommentMutationStore,
) {
    private val mutableState = MutableStateFlow(CommentEditorState())
    val state = mutableState.asStateFlow()
    private data class Draft(
        val text: String,
        val attachments: List<ReplyAttachment>,
        val uploadedImages: Map<ReplyAttachment.Local, String>,
        val uploadUserId: Long?,
    )
    private val drafts = mutableMapOf<Long, Draft>()
    private val uploadedImages = mutableMapOf<ReplyAttachment.Local, String>()
    private var uploadUserId: Long? = null
    private var feedbackId = 0L

    fun open(target: ReplyTarget) {
        if (mutableState.value.isSending || target.postId.toLongOrNull() != postId) return
        val previous = mutableState.value
        val sameTarget = previous.target?.parentId == target.parentId
        val restored = if (sameTarget) null else drafts[target.parentId]
        if (!sameTarget) {
            previous.target?.let {
                drafts[it.parentId] = Draft(previous.text, previous.attachments, uploadedImages.toMap(), uploadUserId)
            }
            uploadedImages.clear()
            uploadedImages.putAll(restored?.uploadedImages.orEmpty())
            uploadUserId = restored?.uploadUserId
        }
        mutableState.value = previous.copy(
            visible = true, target = target, error = null,
            text = if (sameTarget) previous.text else restored?.text.orEmpty(),
            attachments = if (sameTarget) previous.attachments else restored?.attachments.orEmpty(),
        )
    }

    fun dismiss() { if (!mutableState.value.isSending) mutableState.update { it.copy(visible = false) } }
    fun edit(text: String) { if (!mutableState.value.isSending) mutableState.update { it.copy(text = text, error = null) } }
    fun add(attachments: List<ReplyAttachment>) {
        if (!mutableState.value.isSending) mutableState.update { it.copy(attachments = (it.attachments + attachments).take(3), error = null) }
    }
    fun remove(attachment: ReplyAttachment) {
        if (mutableState.value.isSending) return
        if (attachment is ReplyAttachment.Local) uploadedImages.remove(attachment)
        mutableState.update { it.copy(attachments = it.attachments - attachment, error = null) }
    }

    fun send() {
        val draft = mutableState.value
        val target = draft.target ?: return
        if (draft.isSending) return
        if (Regex("</?[^>]*>").replace(draft.text, "").isBlank()) {
            mutableState.update { it.copy(error = DataError.Business(null, "评论内容不能为空")) }
            return
        }
        val userId = currentUserId()
        if (userId == null) { requireLogin(target); return }
        if (uploadUserId != userId) {
            uploadedImages.clear()
            uploadUserId = userId
        }
        mutableState.update { it.copy(isSending = true, error = null) }
        scope.launch {
            try {
                val urls = mutableListOf<String>()
                for (attachment in draft.attachments) {
                    checkIdentity(userId)
                    when (attachment) {
                        is ReplyAttachment.Sticker -> urls += attachment.item.remoteUrl
                        is ReplyAttachment.Local -> {
                            val cached = uploadedImages[attachment]
                            if (cached != null) { urls += cached; continue }
                            val mimeType = attachment.image.mimeType
                            val extension = when (mimeType) {
                                "image/png" -> "png"
                                "image/gif" -> "gif"
                                "image/webp" -> "webp"
                                "image/heic", "image/heif" -> "heic"
                                else -> "jpg"
                            }
                            when (val result = repository.uploadCommentImage(
                                userId, "${Uuid.random()}.$extension", attachment.image.bytes, mimeType,
                            )) {
                                is DataResult.Success -> {
                                    checkIdentity(userId)
                                    uploadedImages[attachment] = result.data
                                    urls += result.data
                                }
                                is DataResult.Failure -> { fail(result.error, target); return@launch }
                            }
                        }
                    }
                }
                checkIdentity(userId)
                when (val result = repository.createComment(postId, target.parentId, draft.text, userId, urls)) {
                    is DataResult.Success -> {
                        checkIdentity(userId)
                        mutations.created(target.rootCommentId, result.data)
                        drafts.remove(target.parentId)
                        uploadedImages.clear()
                        mutableState.value = CommentEditorState(feedback = CommentFeedback(++feedbackId, CommentMessage.Published))
                    }
                    is DataResult.Failure -> fail(result.error, target)
                }
            } catch (exception: CancellationException) {
                throw exception
            } finally {
                mutableState.update { it.copy(isSending = false) }
            }
        }
    }

    fun showActions(comment: ArticleComment): Boolean {
        if (comment.author.id != currentUserId() || comment.authorDelete || !comment.isVisible ||
            mutableState.value.deletingId != null) return false
        mutableState.update { it.copy(actionComment = comment, actionError = null) }
        return true
    }

    fun dismissActions() {
        if (mutableState.value.deletingId == null) mutableState.update { it.copy(actionComment = null, actionError = null) }
    }

    fun delete() {
        val comment = mutableState.value.actionComment ?: return
        val userId = currentUserId() ?: return
        if (comment.author.id != userId || mutableState.value.deletingId != null) return
        mutableState.update { it.copy(deletingId = comment.id, actionError = null) }
        scope.launch {
            try {
                when (val result = repository.deleteComment(comment.id, userId)) {
                    is DataResult.Success -> {
                        checkIdentity(userId)
                        mutations.deleted(comment.id)
                        mutableState.update { it.copy(actionComment = null, feedback = CommentFeedback(++feedbackId, CommentMessage.Deleted)) }
                    }
                    is DataResult.Failure -> mutableState.update {
                        it.copy(actionError = result.error)
                    }
                }
            } finally {
                mutableState.update { it.copy(deletingId = null) }
            }
        }
    }

    fun consumeFeedback(id: Long): CommentFeedback? {
        val feedback = mutableState.value.feedback?.takeIf { it.id == id } ?: return null
        mutableState.update { it.copy(feedback = null) }
        return feedback
    }

    private suspend fun fail(error: DataError, target: ReplyTarget) {
        mutableState.update { it.copy(error = error) }
        if ((error as? DataError.Business)?.retCode in setOf("200002", "200022")) {
            withTimeoutOrNull(1_000L) { authRepository.state.first { it == AuthState.Guest } }
            if (authRepository.state.value == AuthState.Guest) requireLogin(target)
        }
    }

    private fun requireLogin(target: ReplyTarget) {
        mutableState.update { it.copy(visible = false, feedback = CommentFeedback(++feedbackId, loginTarget = target)) }
    }

    private fun currentUserId() = (authRepository.state.value as? AuthState.Authenticated)?.userId
    private suspend fun checkIdentity(userId: Long) {
        currentCoroutineContext().ensureActive()
        if (currentUserId() != userId) throw CancellationException("Comment account changed")
    }
}
