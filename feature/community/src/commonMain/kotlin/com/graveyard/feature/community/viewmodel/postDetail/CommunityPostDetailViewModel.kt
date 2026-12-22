package com.graveyard.feature.community.viewmodel.postDetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.map
import com.graveyard.core.data.comment.CommentActionsController
import com.graveyard.core.data.comment.CommentBlocklistController
import com.graveyard.core.data.comment.CommentVoteSource
import com.graveyard.core.data.comment.PostVotes
import com.graveyard.core.data.comment.CommentMutationState
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.repository.UserSettingRepository
import com.graveyard.core.designsystem.webview.RichContentReadingState
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.core.model.comment.withVisibleReplies
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** 每个导航条目独立持有阅读位置和评论分页。正文重试不会清空评论或重置排序。 */
internal class CommunityPostDetailViewModel(
    private val commentRepository: CommentRepository,
    settings: UserSettingRepository,
    private val postId: Long,
    private val savedState: SavedStateHandle,
    private val content: StateFlow<PostContentState>,
    private val postVotes: PostVotes,
) : ViewModel() {
    val readingState = RichContentReadingState(
        savedSnapshot = savedState["post.readingPosition"],
        onSnapshotChanged = { savedState["post.readingPosition"] = it },
    )
    private val session = MutableStateFlow(PostCommentsState(
        CommentOrder.entries.firstOrNull { it.name == savedState.get<String>("post.order") }
            ?: CommentOrder.Hot,
    ))
    val comments = session.asStateFlow()
    val actions = CommentActionsController(viewModelScope, postVotes, settings) { content.value.commentsAvailable }
    val blocklist = CommentBlocklistController(viewModelScope, settings)
    val votes = CommentVoteSource(postVotes, blocklist) { content.value.commentsAvailable }
    val commentMutations = combine(postVotes.mutations.state, postVotes.deletions.state) { mutations, deletions ->
        mutations.copy(deletions = deletions)
    }
    private var pagingJob: Job? = null

    init {
        viewModelScope.launch {
            content.collect { state ->
                if (!state.commentsAvailable) {
                    actions.dismiss()
                    pagingJob?.cancel()
                    pagingJob = null
                    session.value = PostCommentsState(session.value.order)
                }
            }
        }
        viewModelScope.launch {
            votes.account.drop(1).collect {
                content.value.post?.let { postVotes.mutations.recordPostReplyCount(it.replyNum.toLong()) }
                if (session.value.feed != null) loadComments(force = true)
            }
        }
        viewModelScope.launch {
            content.collect { state -> state.post?.let { postVotes.mutations.recordPostReplyCount(it.replyNum.toLong()) } }
        }
    }

    /** 正文与独立评论页复用同一排序的分页。切换排序先释放旧缓存，避免两个游标同时请求。 */
    fun loadComments(order: CommentOrder = session.value.order, force: Boolean = false) {
        if (!content.value.commentsAvailable) return
        if (!force && session.value.order == order && session.value.feed != null) return
        pagingJob?.cancel()
        val job = SupervisorJob(viewModelScope.coroutineContext[Job])
        pagingJob = job
        val scope = CoroutineScope(viewModelScope.coroutineContext + job)
        val feed = commentRepository.getComments(
            postId, order, onCommentsLoaded = votes.account.value::onCommentsLoaded,
        )
        savedState["post.order"] = order.name
        session.value = PostCommentsState(order, feed.copy(
            comments = feed.comments.map { page ->
                page.filter { it.mainComment.isVisible }.map { thread ->
                    thread.withVisibleReplies().also(postVotes.mutations::recordRemoteThread)
                }
            }.cachedIn(scope),
        ))
    }
}
