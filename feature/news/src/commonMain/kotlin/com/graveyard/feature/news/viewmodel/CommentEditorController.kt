package com.graveyard.feature.news.viewmodel

import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.comment.CommentMutationStore
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.requiresLogin
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.designsystem.component.ReplyAttachment
import com.graveyard.core.designsystem.component.ReplyTarget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.uuid.Uuid

enum class CommentMessage { Published, Submitted, Failed }

data class CommentFeedback(
    val id: Long,
    val message: CommentMessage? = null,
    val error: DataError? = null,
    val loginTarget: ReplyTarget? = null,
    val parentId: Long? = null,
)

data class CommentEditorState(
    val visible: Boolean = false,
    val target: ReplyTarget? = null,
    val text: String = "",
    val attachments: List<ReplyAttachment> = emptyList(),
    val isSending: Boolean = false,
    val error: DataError? = null,
    val feedback: CommentFeedback? = null,
)

/** Owned by each existing ViewModel; only confirmed mutations enter the shared store. */
class CommentEditorController(
    private val postId: Long,
    private val scope: CoroutineScope,
    private val repository: CommentRepository,
    private val authRepository: AuthRepository,
    private val mutations: CommentMutationStore,
    private val countPostReplies: Boolean = true,
    private val draftStore: CommentDraftStore = CommentDraftStore(),
    private val draftScope: String = "default",
) {
    private val mutableState = MutableStateFlow(CommentEditorState())
    val state = mutableState.asStateFlow()
    private val uploadedImages = mutableMapOf<ReplyAttachment.Local, String>()
    private var uploadUserId: Long? = null
    private var draftUserId: Long? = null
    private var feedbackId = 0L

    init {
        scope.launch {
            authRepository.state.map { (it as? AuthState.Authenticated)?.userId }
                .distinctUntilChanged().collect { userId ->
                    if (userId != draftUserId && !mutableState.value.isSending) {
                        draftUserId?.let { draftStore.clear(draftScope, postId, it) }
                        uploadedImages.clear()
                        uploadUserId = null
                        draftUserId = userId
                        mutableState.value = CommentEditorState()
                    }
                }
        }
    }

    fun open(target: ReplyTarget) {
        if (mutableState.value.isSending || target.postId.toLongOrNull() != postId) return
        val userId = currentUserId()
        if (userId != null && draftUserId != null && draftUserId != userId) {
            draftUserId?.let { draftStore.clear(draftScope, postId, it) }
            uploadedImages.clear()
            uploadUserId = null
            mutableState.value = CommentEditorState()
        }
        if (userId != null) draftUserId = userId
        val previous = mutableState.value
        val sameTarget = previous.target?.parentId == target.parentId
        val restored = userId?.let { draftStore.get(draftScope, postId, it, target.parentId) }
        val wasCleared = userId?.let { draftStore.wasCleared(draftScope, postId, it, target.parentId) } == true
        if (!sameTarget) {
            saveCurrentDraft(previous)
            uploadedImages.clear()
            uploadedImages.putAll(restored?.uploadedImages.orEmpty())
            uploadUserId = userId.takeIf { restored?.uploadedImages?.isNotEmpty() == true }
        } else if (restored != null || wasCleared) {
            uploadedImages.clear()
            uploadedImages.putAll(restored?.uploadedImages.orEmpty())
            uploadUserId = userId.takeIf { restored?.uploadedImages?.isNotEmpty() == true }
        }
        mutableState.value = previous.copy(
            visible = true, target = target, error = null,
            text = restored?.text ?: if (sameTarget && !wasCleared) previous.text else "",
            attachments = restored?.attachments ?: if (sameTarget && !wasCleared) previous.attachments else emptyList(),
        )
        saveCurrentDraft(mutableState.value)
    }

    fun resume() {
        mutableState.value.target?.let(::open)
    }

    fun dismiss() { if (!mutableState.value.isSending) mutableState.update { it.copy(visible = false) } }
    fun edit(text: String) {
        if (!mutableState.value.isSending) mutableState.update { it.copy(text = text, error = null) }
        saveCurrentDraft(mutableState.value)
    }
    fun add(attachments: List<ReplyAttachment>) {
        if (!mutableState.value.isSending) mutableState.update { it.copy(attachments = (it.attachments + attachments).take(3), error = null) }
        saveCurrentDraft(mutableState.value)
    }
    fun remove(attachment: ReplyAttachment) {
        if (mutableState.value.isSending) return
        if (attachment is ReplyAttachment.Local) uploadedImages.remove(attachment)
        mutableState.update { current -> current.copy(attachments = current.attachments.filterNot { it.id == attachment.id }, error = null) }
        saveCurrentDraft(mutableState.value)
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
        if (draftUserId == null) draftUserId = userId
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
                        if (result.data.isVisible) mutations.created(target.rootCommentId, result.data, countPostReplies)
                        draftUserId?.let { draftStore.remove(draftScope, postId, it, target.parentId) }
                        uploadedImages.clear()
                        mutableState.value = CommentEditorState(feedback = CommentFeedback(
                            ++feedbackId,
                            if (result.data.isVisible) CommentMessage.Published else CommentMessage.Submitted,
                            parentId = target.parentId.takeIf { it > 0L },
                        ))
                    }
                    is DataResult.Failure -> fail(result.error, target)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                fail(DataError.Unknown, target)
            } finally {
                mutableState.update { it.copy(isSending = false) }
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
        if (error.requiresLogin()) {
            withTimeoutOrNull(1_000L) { authRepository.state.first { it == AuthState.Guest } }
            if (authRepository.state.value == AuthState.Guest) requireLogin(target)
        }
    }

    private fun requireLogin(target: ReplyTarget) {
        mutableState.update { it.copy(visible = false, feedback = CommentFeedback(++feedbackId, loginTarget = target)) }
    }

    private fun currentUserId() = (authRepository.state.value as? AuthState.Authenticated)?.userId
    private fun saveCurrentDraft(state: CommentEditorState) {
        val target = state.target ?: return
        val userId = draftUserId ?: currentUserId() ?: return
        draftStore.save(draftScope, postId, userId, target.parentId,
            CommentDraftStore.Draft(state.text, state.attachments, uploadedImages.toMap()))
    }
    private suspend fun checkIdentity(userId: Long) {
        currentCoroutineContext().ensureActive()
        if (currentUserId() != userId) throw CancellationException("Comment account changed")
    }
}
