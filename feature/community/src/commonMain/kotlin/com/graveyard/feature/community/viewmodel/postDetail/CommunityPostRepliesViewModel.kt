package com.graveyard.feature.community.viewmodel.postDetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import androidx.paging.filter
import com.graveyard.core.data.repository.CommentRepliesFeed
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.repository.UserSettingRepository
import com.graveyard.core.model.comment.CommentRepliesMetadata
import com.graveyard.core.model.comment.CommentReplyOrder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn

internal data class CommunityPostRepliesUiState(
    val order: CommentReplyOrder,
    val feed: CommentRepliesFeed,
)

/** 仅缓存当前楼层、当前排序的分页，返回帖子时不影响一级评论。 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class CommunityPostRepliesViewModel(
    private val comments: CommentRepository,
    private val settings: UserSettingRepository,
    private val commentId: Long,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val session = MutableStateFlow(
        createSession(
            CommentReplyOrder.entries.firstOrNull { it.name == savedState.get<String>("replies.order") }
                ?: CommentReplyOrder.Descending,
        ),
    )
    val uiState = session.asStateFlow()
    val blocklist = settings.localBlocklistState

    // 切换排序只更换上游 Pager。页面始终收集同一条流，首批新回复到达前保留已有列表。
    val replies = session.flatMapLatest { it.feed.replies }
        .map { page -> page.filter { it.isVisible } }
        .cachedIn(viewModelScope)

    // 同一楼层的主评论不随排序变化。忽略新会话初始的 null，只用当前会话的成功结果更新。
    val metadata: StateFlow<CommentRepliesMetadata?> = session.flatMapLatest { it.feed.state }
        .mapNotNull { it.metadata }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun retryBlocklist() = settings.retryLocalBlocklist()

    fun toggleOrder() {
        val order = if (session.value.order == CommentReplyOrder.Descending) {
            CommentReplyOrder.Ascending
        } else CommentReplyOrder.Descending
        savedState["replies.order"] = order.name
        session.value = createSession(order)
    }

    private fun createSession(order: CommentReplyOrder) =
        CommunityPostRepliesUiState(order, comments.getReplies(commentId, order))
}
