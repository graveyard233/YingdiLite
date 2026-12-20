package com.graveyard.feature.community.viewmodel.postDetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.graveyard.core.data.comment.CommentBlocklistController
import com.graveyard.core.data.repository.CommentRepliesFeed
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.repository.UserSettingRepository
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentRepliesMetadata
import com.graveyard.core.model.comment.CommentReplyOrder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class CommunityPostRepliesUiState(
    val order: CommentReplyOrder,
    val feed: CommentRepliesFeed?,
)

/** 仅缓存当前楼层、当前排序的分页，返回帖子时不影响一级评论。 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class CommunityPostRepliesViewModel(
    private val comments: CommentRepository,
    settings: UserSettingRepository,
    private val commentId: Long,
    private val savedState: SavedStateHandle,
    private val content: StateFlow<PostContentState>,
) : ViewModel() {
    private val session = MutableStateFlow(
        createSession(
            CommentReplyOrder.entries.firstOrNull { it.name == savedState.get<String>("replies.order") }
                ?: CommentReplyOrder.Descending,
        ),
    )
    val uiState = session.asStateFlow()
    val blocklist = CommentBlocklistController(viewModelScope, settings)

    init {
        viewModelScope.launch {
            content.map { it.commentsAvailable }.distinctUntilChanged().collect { available ->
                if (!available) {
                    session.value = session.value.copy(feed = null)
                } else if (session.value.feed == null) {
                    session.value = createSession(session.value.order)
                }
            }
        }
    }

    // 切换排序只更换上游 Pager。仅在父帖明确不可用时清空缓存和主评论。
    val replies = session.flatMapLatest { it.feed?.replies ?: flowOf(PagingData.empty<Comment>()) }
        .map { page -> page.filter { it.isVisible } }
        .cachedIn(viewModelScope)

    // 同一楼层的主评论不随排序变化。忽略新会话初始的 null，只用当前会话的成功结果更新。
    val metadata: StateFlow<CommentRepliesMetadata?> = session.flatMapLatest { current ->
        current.feed?.state?.mapNotNull { it.metadata } ?: flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun toggleOrder() {
        val order = if (session.value.order == CommentReplyOrder.Descending) {
            CommentReplyOrder.Ascending
        } else CommentReplyOrder.Descending
        savedState["replies.order"] = order.name
        session.value = createSession(order)
    }

    private fun createSession(order: CommentReplyOrder) =
        CommunityPostRepliesUiState(
            order, if (content.value.commentsAvailable) comments.getReplies(commentId, order) else null,
        )
}
