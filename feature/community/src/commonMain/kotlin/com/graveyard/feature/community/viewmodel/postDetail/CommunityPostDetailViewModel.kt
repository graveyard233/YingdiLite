package com.graveyard.feature.community.viewmodel.postDetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import androidx.paging.filter
import com.graveyard.core.data.repository.CommunityRepository
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.repository.UserSettingRepository
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.designsystem.webview.RichContentReadingState
import com.graveyard.core.model.community.CommunityPostDetail
import com.graveyard.core.model.comment.CommentOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** 每个导航条目独立持有全文和分页。正文重试不会清空评论或重置排序。 */
internal class CommunityPostDetailViewModel(
    private val posts: CommunityRepository,
    private val commentRepository: CommentRepository,
    private val settings: UserSettingRepository,
    private val postId: Long,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    val readingState = RichContentReadingState(
        savedSnapshot = savedState["post.readingPosition"],
        onSnapshotChanged = { savedState["post.readingPosition"] = it },
    )
    // null 只表示请求进行中，空正文和请求失败分别处理。
    private val detail = MutableStateFlow<DataResult<CommunityPostDetail>?>(null)
    val result = detail.asStateFlow()
    private val session = MutableStateFlow(PostCommentsState(
        CommentOrder.entries.firstOrNull { it.name == savedState.get<String>("post.order") }
            ?: CommentOrder.Hot,
    ))
    val comments = session.asStateFlow()
    val blocklist = settings.localBlocklistState
    private var pagingJob: Job? = null

    init {
        loadDetail()
    }

    fun loadDetail() {
        detail.value = null
        viewModelScope.launch { detail.value = posts.getPostDetail(postId) }
    }

    fun retryBlocklist() = settings.retryLocalBlocklist()

    /** 正文与独立评论页复用同一排序的分页。切换排序先释放旧缓存，避免两个游标同时请求。 */
    fun loadComments(order: CommentOrder = session.value.order) {
        if (session.value.order == order && session.value.feed != null) return
        pagingJob?.cancel()
        val job = SupervisorJob(viewModelScope.coroutineContext[Job])
        pagingJob = job
        val scope = CoroutineScope(viewModelScope.coroutineContext + job)
        val feed = commentRepository.getComments(postId, order)
        savedState["post.order"] = order.name
        session.value = PostCommentsState(order, feed.copy(
            comments = feed.comments.map { page -> page.filter { it.mainComment.isVisible } }.cachedIn(scope),
        ))
    }
}
