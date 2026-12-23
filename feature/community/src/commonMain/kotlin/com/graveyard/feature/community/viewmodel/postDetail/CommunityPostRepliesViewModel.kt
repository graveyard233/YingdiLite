package com.graveyard.feature.community.viewmodel.postDetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.graveyard.core.data.comment.CommentActionsController
import com.graveyard.core.data.comment.CommentBlocklistController
import com.graveyard.core.data.comment.CommentDraftStore
import com.graveyard.core.data.comment.CommentEditorController
import com.graveyard.core.data.comment.CommentVoteSource
import com.graveyard.core.data.comment.PostVotes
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class CommunityPostRepliesUiState(
    val order: CommentReplyOrder,
    val feed: CommentRepliesFeed?,
    val resetForAccount: Boolean = false,
)

/** 仅缓存当前楼层、当前排序的分页，返回帖子时不影响一级评论。 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class CommunityPostRepliesViewModel(
    private val comments: CommentRepository,
    settings: UserSettingRepository,
    private val commentId: Long,
    private val savedState: SavedStateHandle,
    private val content: StateFlow<PostContentState>,
    private val postVotes: PostVotes,
    drafts: CommentDraftStore,
) : ViewModel() {
    val actions = CommentActionsController(viewModelScope, postVotes, settings) { content.value.commentsAvailable }
    val blocklist = CommentBlocklistController(viewModelScope, settings)
    val commentEditor = CommentEditorController(
        viewModelScope, comments, postVotes, blocklist, drafts, repliesRootId = commentId,
        awaitContent = { content.first { it.result != null } },
        commentsAvailable = { content.value.commentsAvailable },
    )
    val votes = CommentVoteSource(postVotes, blocklist) { content.value.commentsAvailable }
    val commentMutations = combine(postVotes.mutations.state, postVotes.deletions.state) { mutations, deletions ->
        mutations.copy(deletions = deletions)
    }
    private val session = MutableStateFlow(
        createSession(
            CommentReplyOrder.entries.firstOrNull { it.name == savedState.get<String>("replies.order") }
                ?: CommentReplyOrder.Descending,
        ),
    )
    val uiState = session.asStateFlow()

    init {
        viewModelScope.launch {
            content.map { it.commentsAvailable }.distinctUntilChanged().collect { available ->
                if (!available) {
                    actions.dismiss()
                    session.value = session.value.copy(feed = null)
                } else if (session.value.feed == null) {
                    session.value = createSession(session.value.order)
                }
            }
        }
        viewModelScope.launch {
            votes.account.drop(1).collect {
                if (content.value.commentsAvailable) {
                    session.value = createSession(session.value.order, resetForAccount = true)
                }
            }
        }
    }

    // 换排序保留原内容，换账号时清空旧回复和主评论，避免沿用上个账号的 action。
    val replies = session.flatMapLatest { current: CommunityPostRepliesUiState ->
        val replies = current.feed?.replies ?: return@flatMapLatest flowOf(PagingData.empty<Comment>())
        if (current.resetForAccount) replies.onStart { emit(PagingData.empty<Comment>()) } else replies
    }.map { page ->
        page.filter { it.isVisible }
    }.cachedIn(viewModelScope)

    val metadata: StateFlow<CommentRepliesMetadata?> = session.flatMapLatest { current: CommunityPostRepliesUiState ->
        val state = current.feed?.state ?: return@flatMapLatest flowOf(null)
        val metadataFlow = if (current.resetForAccount) state.map { it.metadata } else state.mapNotNull { it.metadata }
        metadataFlow.map { metadata ->
            metadata?.also { postVotes.mutations.recordRoot(it.mainComment) }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun toggleOrder() {
        val order = if (session.value.order == CommentReplyOrder.Descending) {
            CommentReplyOrder.Ascending
        } else CommentReplyOrder.Descending
        savedState["replies.order"] = order.name
        session.value = createSession(order)
    }

    private fun createSession(
        order: CommentReplyOrder,
        resetForAccount: Boolean = false,
    ): CommunityPostRepliesUiState {
        if (!content.value.commentsAvailable) return CommunityPostRepliesUiState(order, null)
        val feed = comments.getReplies(
            commentId, order, onCommentsLoaded = votes.account.value::onCommentsLoaded,
        )
        return CommunityPostRepliesUiState(order, feed, resetForAccount)
    }
}
