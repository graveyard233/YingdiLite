package com.graveyard.core.data.comment

import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.post.PostKind
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentVote
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Only open posts retain votes. Each parent entry owns one reference, including its replies. */
class PostCommentVotes(
    private val comments: CommentRepository,
    private val auth: AuthRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val posts = mutableMapOf<Pair<PostKind, Long>, PostVotes>()
    private val mutableListReplyCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val listReplyCounts: StateFlow<Map<Long, Int>> = mutableListReplyCounts.asStateFlow()

    init {
        // 退出详情后列表仍要显示本地计数，换号清理不能依赖已释放的 PostVotes。
        scope.launch {
            auth.state.map { (it as? AuthState.Authenticated)?.userId }.distinctUntilChanged().collect {
                mutableListReplyCounts.value = emptyMap()
            }
        }
    }

    fun discardListReplyCount(postId: Long) {
        mutableListReplyCounts.update { if (postId in it) it - postId else it }
    }

    fun acquire(postId: Long, kind: PostKind = PostKind.Community): PostVotes =
        posts.getOrPut(kind to postId) {
            PostVotes(postId, comments, auth) { count ->
                if (kind == PostKind.Community) mutableListReplyCounts.update { current ->
                    current + (postId to count.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt())
                }
            }
        }.also { it.readers++ }

    fun release(postId: Long, kind: PostKind = PostKind.Community) {
        val key = kind to postId
        val post = posts[key] ?: return
        if (--post.readers == 0) posts.remove(key)?.close()
    }

    fun close() {
        scope.cancel()
        posts.values.forEach { it.close() }
        posts.clear()
        mutableListReplyCounts.value = emptyMap()
    }
}

/** The signed-in viewer of one post. A guest has neither a user ID nor a coordinator. */
class CommentVoteAccount internal constructor(
    val userId: Long?,
    val coordinator: CommentVoteCoordinator?,
) {
    /** Bind to the paging session created for this account. */
    fun onCommentsLoaded(comments: List<Comment>) {
        coordinator?.acceptRemoteComments(comments)
    }
}

/** Switching accounts closes the previous coordinator, cancelling its requests and cooldowns. */
class PostVotes internal constructor(
    val postId: Long,
    comments: CommentRepository,
    internal val auth: AuthRepository,
    onPostReplyCountChanged: (Long) -> Unit,
) {
    internal var readers = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val deletions = CommentDeletionStore(scope, comments, auth)
    val mutations = CommentMutationStore(onPostReplyCountChanged)
    private val current = MutableStateFlow(CommentVoteAccount(null, null))
    val account: StateFlow<CommentVoteAccount> = current.asStateFlow()

    init {
        scope.launch {
            auth.state.map { (it as? AuthState.Authenticated)?.userId }.distinctUntilChanged().collect { id ->
                deletions.cancelPending()
                mutations.clear()
                current.value.coordinator?.close()
                current.value = CommentVoteAccount(
                    id, id?.let { CommentVoteCoordinator(postId, it, scope, comments, auth) },
                )
            }
        }
    }

    internal fun close() {
        current.value.coordinator?.close()
        scope.cancel()
    }
}

/** A guest's vote saved across login. It records the desired state, not a click to replay. */
data class CommentVoteIntent(val postId: Long, val commentId: Long, val vote: CommentVote)

/** A null error means the comment awaiting login was missing or could no longer be voted on. */
data class CommentVoteFailure(val account: CommentVoteAccount, val error: DataError?)

/** Login continuations and errors belong only to the page that started the vote. */
class CommentVoteSource(
    private val post: PostVotes,
    private val blocklist: CommentBlocklistController,
    private val canVotePost: () -> Boolean = { true },
) {
    val account: StateFlow<CommentVoteAccount> = post.account
    private var pendingComment: Comment? = null
    private val messages = Channel<CommentVoteFailure>(Channel.BUFFERED)
    val failures: Flow<CommentVoteFailure> = messages.receiveAsFlow()

    private fun canVote(comment: Comment): Boolean {
        val blocked = blocklist.state.value.snapshot?.blockedUserIds ?: return false
        return canVotePost() && comment.id > 0 && comment.isVisible &&
            !comment.authorDelete && comment.id !in post.deletions.state.value.deletedIds &&
            comment.author.id !in blocked
    }

    fun prepareLogin(comment: Comment, direction: CommentVote): CommentVoteIntent? {
        if (account.value.userId != null || direction == CommentVote.None || !canVote(comment)) return null
        pendingComment = comment
        return CommentVoteIntent(post.postId, comment.id, direction)
    }

    fun resume(viewer: CommentVoteAccount, intent: CommentVoteIntent) {
        val comment = pendingComment
        pendingComment = null
        if (intent.postId != post.postId || intent.vote == CommentVote.None || viewer !== account.value) return
        if (comment == null || comment.id != intent.commentId || !canVote(comment)) {
            messages.trySend(CommentVoteFailure(viewer, null))
            return
        }
        // 登录后按原意提交，不把已赞或已踩的状态切换成取消。
        viewer.coordinator?.setVote(comment, intent.vote) { messages.trySend(CommentVoteFailure(viewer, it)) }
    }

    fun vote(viewer: CommentVoteAccount, comment: Comment, direction: CommentVote) {
        if (viewer !== account.value || !canVote(comment)) return
        viewer.coordinator?.vote(comment, direction) { messages.trySend(CommentVoteFailure(viewer, it)) }
    }
}
