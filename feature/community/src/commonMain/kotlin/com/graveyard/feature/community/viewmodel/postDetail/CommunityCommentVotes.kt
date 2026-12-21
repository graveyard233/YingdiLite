package com.graveyard.feature.community.viewmodel.postDetail

import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.comment.CommentBlocklistController
import com.graveyard.core.data.comment.CommentVoteCoordinator
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentVote
import com.graveyard.feature.community.navigation.CommunityCommentVoteAuthAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Only open posts retain votes. Each parent entry owns one reference, including its replies. */
internal class CommunityCommentVotes(
    private val comments: CommentRepository,
    private val auth: AuthRepository,
) {
    private val posts = mutableMapOf<Long, PostVotes>()

    fun acquire(postId: Long): PostVotes =
        posts.getOrPut(postId) { PostVotes(postId, comments, auth) }.also { it.readers++ }

    fun release(postId: Long) {
        val post = posts[postId] ?: return
        if (--post.readers == 0) posts.remove(postId)?.close()
    }

    fun close() {
        posts.values.forEach { it.close() }
        posts.clear()
    }
}

internal class VoteAccount(val userId: Long?, val coordinator: CommentVoteCoordinator?) {
    fun onCommentsLoaded(comments: List<Comment>) {
        if (userId != null) coordinator?.acceptRemoteComments(userId, comments)
    }
}

internal class PostVotes(
    val postId: Long,
    comments: CommentRepository,
    auth: AuthRepository,
) {
    var readers = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val current = MutableStateFlow(VoteAccount(null, null))
    val account = current.asStateFlow()

    init {
        scope.launch {
            auth.state.map { (it as? AuthState.Authenticated)?.userId }.distinctUntilChanged().collect { id ->
                current.value.coordinator?.close()
                current.value = VoteAccount(id, id?.let { CommentVoteCoordinator(postId, scope, comments, auth) })
            }
        }
    }

    fun close() {
        current.value.coordinator?.close()
        scope.cancel()
    }
}

internal data class VoteFailure(val account: VoteAccount, val error: DataError?)

/** 登录续接和错误提示只属于发起操作的页面。 */
internal class CommunityVoteSource(
    private val post: PostVotes,
    private val content: StateFlow<PostContentState>,
    private val blocklist: CommentBlocklistController,
) {
    val account = post.account
    private var pendingComment: Comment? = null
    private val messages = Channel<VoteFailure>(Channel.BUFFERED)
    val failures = messages.receiveAsFlow()

    private fun canVote(comment: Comment): Boolean {
        val blocked = blocklist.state.value.snapshot?.blockedUserIds ?: return false
        return content.value.commentsAvailable && comment.id > 0 && comment.isVisible &&
            !comment.authorDelete && comment.author.id !in blocked
    }

    fun prepareLogin(comment: Comment, direction: CommentVote): CommunityCommentVoteAuthAction? {
        if (account.value.userId != null || !canVote(comment)) return null
        pendingComment = comment
        return CommunityCommentVoteAuthAction(post.postId, comment.id, direction)
    }

    fun resume(viewer: VoteAccount, action: CommunityCommentVoteAuthAction) {
        val comment = pendingComment
        pendingComment = null
        if (action.postId != post.postId || action.vote == CommentVote.None || viewer !== account.value) return
        if (comment == null || comment.id != action.commentId || !canVote(comment)) {
            messages.trySend(VoteFailure(viewer, null))
            return
        }
        // 登录后按原意提交，不把已赞或已踩的状态切换成取消。
        val userId = viewer.userId ?: return
        viewer.coordinator?.setVote(userId, comment, action.vote) { messages.trySend(VoteFailure(viewer, it)) }
    }

    fun vote(viewer: VoteAccount, comment: Comment, direction: CommentVote) {
        val userId = viewer.userId ?: return
        if (viewer !== account.value || !canVote(comment)) return
        viewer.coordinator?.vote(userId, comment, direction) { messages.trySend(VoteFailure(viewer, it)) }
    }
}
