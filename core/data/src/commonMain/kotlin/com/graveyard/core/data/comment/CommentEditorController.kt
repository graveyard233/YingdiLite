package com.graveyard.core.data.comment

import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.repository.plainCommentText
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.data.result.requiresLogin
import com.graveyard.core.model.comment.Comment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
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

enum class CommentMessage { Published, Submitted }

data class CommentFeedback(
    val id: Long,
    val message: CommentMessage? = null,
    val loginTarget: CommentEditorTarget? = null,
)

data class CommentEditorState(
    val visible: Boolean = false,
    val target: CommentEditorTarget? = null,
    val text: String = "",
    val attachments: List<CommentAttachment> = emptyList(),
    val isSending: Boolean = false,
    val error: CommentEditorError? = null,
    val feedback: CommentFeedback? = null,
)

/** 每个来源单独控制面板。同一次阅读共享草稿，同帖只共享已确认的变更。 */
class CommentEditorController(
    private val scope: CoroutineScope,
    private val repository: CommentRepository,
    private val post: PostVotes,
    private val blocklist: CommentBlocklistController,
    private val draftStore: CommentDraftStore,
    private val repliesRootId: Long? = null,
    private val awaitContent: suspend () -> Unit = {},
    private val commentsAvailable: (CommentEditorTarget) -> Boolean = { true },
) {
    val authState = post.auth.state
    private val mutableState = MutableStateFlow(CommentEditorState())
    val state = mutableState.asStateFlow()
    private var draftUserId: Long? = currentUserId()
    private var sendJob: Job? = null
    private var resumeJob: Job? = null
    private var feedbackId = 0L

    init {
        scope.launch {
            authState.map { (it as? AuthState.Authenticated)?.userId }
                .distinctUntilChanged().collect(::syncAccount)
        }
    }

    // 父阅读实例清理草稿。登录失效时游客态可能先于接口错误到达，仍允许该请求提示登录。
    private fun syncAccount(userId: Long?) {
        if (draftUserId == userId) return
        resumeJob?.cancel()
        if (userId != null) {
            sendJob?.cancel()
            sendJob = null
        }
        draftUserId = userId
        mutableState.value = CommentEditorState()
    }

    fun write(authorName: String, excerpt: String) =
        open(CommentEditorTarget(post.postId, 0L, null, authorName, excerpt))

    fun reply(comment: Comment, rootId: Long) {
        if (!comment.isVisible || comment.authorDelete) return
        open(CommentEditorTarget(
            post.postId, comment.id, rootId, comment.author.username,
            plainCommentText(comment.content).trim().take(120), comment.imageUrls.size, comment.author.id,
        ))
    }

    // 登录返回时分页可能尚未加载目标行，只核对本地已知状态。
    private fun available(target: CommentEditorTarget): Boolean {
        if (target.postId <= 0L || target.postId != post.postId || !commentsAvailable(target)) return false
        val root = target.rootCommentId
        if (repliesRootId != null && root != repliesRootId) return false
        if (target.parentId == 0L) return root == null
        if (target.parentId < 0L || root == null || root <= 0L) return false
        val deletions = post.deletions.state.value
        if (target.parentId in deletions.deletedIds || target.parentId in deletions.pendingIds ||
            root in deletions.deletedIds || root in deletions.pendingIds
        ) return false
        val blocked = blocklist.state.value.snapshot?.blockedUserIds ?: return false
        return target.authorId == null || target.authorId !in blocked
    }

    /** 认领登录结果后只等已有加载任务。新点击、换号或条目销毁都会取消等待。 */
    fun resumeLogin(target: CommentEditorTarget, userId: Long) {
        if (userId != currentUserId() || target.postId != post.postId) return
        syncAccount(userId)
        resumeJob?.cancel()
        resumeJob = scope.launch {
            awaitContent()
            if (target.parentId != 0L) {
                blocklist.state.first { it.isLoaded || it.error != null }
            }
            if (currentUserId() == userId) showEditor(target)
        }
    }

    private fun open(target: CommentEditorTarget) {
        resumeJob?.cancel()
        showEditor(target)
    }

    private fun showEditor(target: CommentEditorTarget) {
        if (!available(target) || authState.value == AuthState.Restoring) return
        val userId = currentUserId()
        syncAccount(userId)
        if (mutableState.value.isSending) return
        if (userId == null) {
            requireLogin(target)
            return
        }
        val draft = draftStore.get(userId, target.parentId)
        mutableState.value = CommentEditorState(
            visible = true, target = target, text = draft.text, attachments = draft.attachments,
        )
    }

    fun dismiss() {
        resumeJob?.cancel()
        if (!mutableState.value.isSending) mutableState.value = CommentEditorState()
    }

    fun edit(text: String) = editDraft { it.copy(text = text) }

    fun add(target: CommentEditorTarget, attachments: List<CommentAttachment>) {
        if (mutableState.value.target !== target) return
        editDraft { it.copy(attachments = (it.attachments + attachments).take(3)) }
    }

    fun remove(id: String) = editDraft { draft ->
        draft.copy(
            attachments = draft.attachments.filterNot { it.id == id },
            uploadedImages = draft.uploadedImages - id,
        )
    }

    private fun editDraft(
        change: (CommentDraftStore.Draft) -> CommentDraftStore.Draft,
    ) {
        val state = mutableState.value
        val target = state.target ?: return
        val userId = draftUserId ?: return
        if (!state.visible || state.isSending || userId != currentUserId()) return
        val draft = change(draftStore.get(userId, target.parentId))
        draftStore.save(userId, target.parentId, draft)
        mutableState.value = state.copy(text = draft.text, attachments = draft.attachments, error = null)
    }

    fun send() {
        val draft = mutableState.value
        val target = draft.target ?: return
        if (draft.isSending || !checkAvailable(target)) return
        if (plainCommentText(draft.text).isBlank()) {
            mutableState.update { it.copy(error = CommentEditorError.Empty) }
            return
        }
        val userId = currentUserId()
        if (userId == null) {
            requireLogin(target)
            return
        }
        if (draftUserId != userId) {
            syncAccount(userId)
            return
        }
        mutableState.update { it.copy(isSending = true, error = null) }
        sendJob = scope.launch {
            var creatingComment = false
            try {
                val urls = mutableListOf<String>()
                for (attachment in draft.attachments) {
                    checkIdentity(userId, target)
                    when (attachment) {
                        is CommentAttachment.Sticker -> urls += attachment.remoteUrl
                        is CommentAttachment.Local -> {
                            val saved = draftStore.get(userId, target.parentId)
                            val cached = saved.uploadedImages[attachment.id]
                            if (cached != null) { urls += cached; continue }
                            val mimeType = attachment.mimeType
                            val extension = when (mimeType) {
                                "image/png" -> "png"
                                "image/gif" -> "gif"
                                "image/webp" -> "webp"
                                "image/heic", "image/heif" -> "heic"
                                else -> "jpg"
                            }
                            when (val result = repository.uploadCommentImage(
                                userId, "${Uuid.random()}.$extension", attachment.bytes, mimeType,
                            )) {
                                is DataResult.Success -> {
                                    checkIdentity(userId, target)
                                    // 每张成功后立即保存，换入口重试也能跳过已上传的附件。
                                    draftStore.save(userId, target.parentId, saved.copy(
                                        uploadedImages = saved.uploadedImages + (attachment.id to result.data),
                                    ))
                                    urls += result.data
                                }
                                is DataResult.Failure -> {
                                    fail(result.error, target, creatingComment)
                                    return@launch
                                }
                            }
                        }
                    }
                }
                checkIdentity(userId, target)
                if (!checkAvailable(target)) return@launch
                creatingComment = true
                when (val result = repository.createComment(post.postId, target.parentId, draft.text, userId, urls)) {
                    is DataResult.Success -> {
                        checkIdentity(userId, target)
                        post.mutations.created(target.rootCommentId, result.data)
                        draftStore.remove(userId, target.parentId)
                        mutableState.value = CommentEditorState(feedback = CommentFeedback(
                            ++feedbackId,
                            if (result.data.isVisible) CommentMessage.Published else CommentMessage.Submitted,
                        ))
                    }
                    is DataResult.Failure -> fail(result.error, target, creatingComment)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                fail(DataError.Unknown, target, creatingComment)
            } finally {
                mutableState.update { if (it.target === target) it.copy(isSending = false) else it }
            }
        }
    }

    fun consumeFeedback(id: Long): CommentFeedback? {
        val feedback = mutableState.value.feedback?.takeIf { it.id == id } ?: return null
        mutableState.update { it.copy(feedback = null) }
        return feedback
    }

    private suspend fun fail(error: DataError, target: CommentEditorTarget, creatingComment: Boolean) {
        currentCoroutineContext().ensureActive()
        if (error.requiresLogin()) {
            withTimeoutOrNull(1_000L) { authState.first { it == AuthState.Guest } }
            if (authState.value == AuthState.Guest) {
                requireLogin(target)
                return
            }
        }
        if (mutableState.value.target !== target || currentUserId() != draftUserId) return
        val reason = (error as? DataError.Business)?.retMsg?.takeIf { it.isNotBlank() }
        val editorError = when {
            reason != null -> CommentEditorError.Server(reason)
            !creatingComment -> CommentEditorError.UploadFailed
            error is DataError.Business -> CommentEditorError.SendFailed
            error is DataError.Http && error.statusCode in 400..499 && error.statusCode != 408 ->
                CommentEditorError.SendFailed
            // 创建请求可能已落库。保留输入，让用户先核对列表，不能直接提示重发。
            else -> CommentEditorError.Unconfirmed
        }
        mutableState.update { it.copy(error = editorError) }
    }

    private fun checkAvailable(target: CommentEditorTarget): Boolean {
        if (available(target)) return true
        mutableState.update { it.copy(error = CommentEditorError.Unavailable) }
        return false
    }

    private fun requireLogin(target: CommentEditorTarget) {
        syncAccount(null)
        mutableState.value = CommentEditorState(feedback = CommentFeedback(++feedbackId, loginTarget = target))
    }

    private fun currentUserId() = (authState.value as? AuthState.Authenticated)?.userId

    private suspend fun checkIdentity(userId: Long, target: CommentEditorTarget) {
        currentCoroutineContext().ensureActive()
        if (currentUserId() != userId || mutableState.value.target !== target) {
            throw CancellationException("Comment account or target changed")
        }
    }
}
