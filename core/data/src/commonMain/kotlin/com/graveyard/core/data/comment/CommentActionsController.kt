package com.graveyard.core.data.comment

import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.repository.UserSettingRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.model.comment.Comment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

data class CommentActionTarget(
    val id: Long,
    val parentId: Long,
    val authorId: Long,
    val username: String,
    val avatarUrl: String,
    val deleted: Boolean,
)

enum class CommentActionResult { Deleted, Followed, Unfollowed, Blocked, Unblocked, LocallyBlocked, LocallyUnblocked }

data class CommentActionFeedback(val id: Long, val result: CommentActionResult)

/** One per navigation entry. Only the post's deletion records are shared with other entries. */
class CommentActionsController(
    private val scope: CoroutineScope,
    private val post: PostVotes,
    private val settings: UserSettingRepository,
    private val available: () -> Boolean = { true },
) {
    val account = post.account
    val deletions = post.deletions.state
    private val mutableMenu = MutableStateFlow<CommentMenu?>(null)
    val menu = mutableMenu.asStateFlow()
    private val mutableFeedback = MutableStateFlow<CommentActionFeedback?>(null)
    val feedback = mutableFeedback.asStateFlow()
    private var sequence = 0L
    private var loginTarget: CommentActionTarget? = null

    init {
        scope.launch {
            post.account.drop(1).collect { account ->
                mutableFeedback.value = null
                if (account.userId == null) loginTarget = null
                val current = menu.value ?: return@collect
                if (current.viewer !== account) {
                    // Only a claimed login result may restore the target. Never leave a stale guest sheet.
                    mutableMenu.value = null
                    current.close()
                }
            }
        }
        scope.launch {
            post.deletions.state.collect { changes ->
                val current = menu.value ?: return@collect
                if (current.own && current.target.id in changes.deletedIds && !current.submitted) dismiss()
            }
        }
    }

    fun open(comment: Comment, parentId: Long) {
        if (menu.value != null || !comment.isVisible || comment.id <= 0 || comment.author.id <= 0) return
        loginTarget = null
        val author = comment.author
        show(CommentActionTarget(comment.id, parentId, author.id, author.username, author.head, comment.authorDelete))
    }

    private fun show(target: CommentActionTarget) {
        val viewer = post.account.value
        if (!canAct(viewer, target)) return
        val child = CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job]))
        mutableMenu.value = CommentMenu(child, viewer, target, post, settings, this)
    }

    internal fun canAct(viewer: CommentVoteAccount, target: CommentActionTarget, allowBlocked: Boolean = false): Boolean {
        val auth = post.auth.state.value
        if (auth == AuthState.Restoring || post.postId <= 0 || !available() || post.account.value !== viewer ||
            (auth as? AuthState.Authenticated)?.userId != viewer.userId) return false
        val blocked = settings.localBlocklistState.value.snapshot?.blockedUserIds ?: return false
        if (!allowBlocked && target.authorId in blocked) return false
        return target.authorId != viewer.userId ||
            (!target.deleted && target.id !in post.deletions.state.value.deletedIds)
    }

    internal fun prepareLogin(target: CommentActionTarget) {
        loginTarget = target
    }

    fun resumeLogin(userId: Long) {
        val target = loginTarget ?: return
        dismiss()
        if (post.account.value.userId == userId && target.authorId != userId) show(target)
    }

    fun dismiss() {
        loginTarget = null
        val previous = menu.value ?: return
        mutableMenu.value = null
        previous.close()
    }

    internal fun completed(source: CommentMenu, result: CommentActionResult) {
        if (!source.current || !available()) return
        dismiss()
        mutableFeedback.value = CommentActionFeedback(++sequence, result)
    }

    fun consume(event: CommentActionFeedback) = mutableFeedback.compareAndSet(event, null)
}

/** Each opening gets a separate scope. A result for an earlier target cannot close the next sheet. */
class CommentMenu internal constructor(
    private val scope: CoroutineScope,
    internal val viewer: CommentVoteAccount,
    val target: CommentActionTarget,
    private val post: PostVotes,
    settings: UserSettingRepository,
    private val owner: CommentActionsController,
) {
    val own = viewer.userId == target.authorId
    val guest = viewer.userId == null
    val current get() = owner.menu.value === this && post.account.value === viewer
    internal var submitted = false
        private set
    private val mutableError = MutableStateFlow<DataError?>(null)
    val deleteError = mutableError.asStateFlow()
    val deletions = post.deletions.state
    val relationship = if (own) null else UserRelationshipController(
        scope, post.auth, settings, target, viewer.userId, ::active,
    ) { owner.completed(this, it) }

    private fun active(allowBlocked: Boolean = false) =
        owner.menu.value === this && owner.canAct(viewer, target, allowBlocked)

    fun requestLogin(): Boolean {
        if (!guest || !active()) return false
        owner.prepareLogin(target)
        return true
    }

    fun delete() {
        val userId = viewer.userId ?: return
        if (!own || !active() || submitted || target.id in deletions.value.pendingIds) return
        submitted = true
        mutableError.value = null
        post.deletions.delete(target.id, userId) { error ->
            if (error == null) owner.completed(this, CommentActionResult.Deleted)
            else {
                submitted = false
                mutableError.value = error
            }
        }
    }

    internal fun close() = scope.cancel()
}
