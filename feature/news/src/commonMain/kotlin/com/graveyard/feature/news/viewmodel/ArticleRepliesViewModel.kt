package com.graveyard.feature.news.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.graveyard.core.data.repository.CommentRepliesFeed
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.comment.CommentBlocklistController
import com.graveyard.core.data.comment.CommentVoteSource
import com.graveyard.core.data.repository.UserSettingRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentRepliesMetadata
import com.graveyard.core.model.comment.CommentReplyOrder
import com.graveyard.feature.news.navigation.ArticleAuthAction
import com.graveyard.core.designsystem.component.ReplyTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ArticleRepliesViewModel internal constructor(
    private val commentRepository: CommentRepository,
    private val authRepository: AuthRepository,
    userSettingRepository: UserSettingRepository,
    internal val readingSession: ArticleReadingSession,
    private val articleId: String,
    private val commentId: Long,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val commentMutations = readingSession.mutations
    internal val commentEditor = CommentEditorController(
        readingSession.postId, viewModelScope, commentRepository, authRepository, commentMutations,
    )
    val commentMutationState = commentMutations.state
    private val mutableCommentActionsState = MutableStateFlow<CommentActionsState?>(null)
    internal val commentActionsState = mutableCommentActionsState.asStateFlow()
    private val mutableCommentActionMessage = MutableStateFlow<String?>(null)
    internal val commentActionMessage = mutableCommentActionMessage.asStateFlow()

    internal fun openCommentActions(comment: Comment) {
        if (comment.author.id <= 0L || mutableCommentActionsState.value != null) return
        val ownComment = comment.author.id == currentUserId()
        if (ownComment && !commentEditor.showActions(comment)) return
        mutableCommentActionsState.value = CommentActionsState(
            comment.author.id, comment.author.username, comment.author.head,
            deleteCommentId = comment.id.takeIf { ownComment },
        )
    }

    internal fun dismissCommentActions() {
        mutableCommentActionsState.value = null
        commentEditor.dismissActions()
    }

    internal fun completeCommentActions(message: String) {
        mutableCommentActionMessage.value = message
        dismissCommentActions()
    }

    internal fun consumeCommentActionMessage() { mutableCommentActionMessage.value = null }

    private val commentBlocklist = CommentBlocklistController(viewModelScope, userSettingRepository)
    val localBlocklistState = commentBlocklist.state
    val localBlockedUserIds = commentBlocklist.blockedUserIds
    val localBlocklistActions = commentBlocklist.actions
    internal val commentVotes = CommentVoteSource(readingSession.votes, commentBlocklist)

    fun retryLocalBlocklist() = commentBlocklist.retry()
    fun unblockUser(userId: Long) = commentBlocklist.unblockUser(userId)
    fun consumeLocalBlocklistFeedback(id: Long) = commentBlocklist.consumeFeedback(id)

    private val mutableUiState = MutableStateFlow(
        ArticleRepliesUiState(
            order = CommentReplyOrder.entries.firstOrNull {
                it.name == savedStateHandle.get<String>(ORDER_KEY)
            } ?: CommentReplyOrder.Descending,
        ),
    )
    val uiState: StateFlow<ArticleRepliesUiState> = mutableUiState.asStateFlow()
    private val replySessions = MutableStateFlow<Flow<PagingData<Comment>>>(emptyFlow())
    @OptIn(ExperimentalCoroutinesApi::class)
    val replies = replySessions.flatMapLatest { it }
    private var sessionJob: Job? = null

    init {
        loadReplies()
        viewModelScope.launch {
            commentVotes.account.drop(1).collect {
                if (mutableUiState.value.feed != null) {
                    startRepliesSession(mutableUiState.value.order, resetForAccount = true)
                }
            }
        }
    }

    fun loadReplies() {
        if (mutableUiState.value.feed != null) return
        startRepliesSession(mutableUiState.value.order)
    }

    /**
     * 换排序保留原主评作为过渡；换账号时先清空主评并发射空分页，避免残留上一账号的赞踩高亮。
     */
    private fun startRepliesSession(order: CommentReplyOrder, resetForAccount: Boolean = false) {
        if (commentId <= 0L) {
            mutableUiState.update { it.copy(error = DataError.Parsing) }
            return
        }
        val feed = commentRepository.getReplies(
            commentId, order, pageSize = 10,
            onCommentsLoaded = commentVotes.account.value::onCommentsLoaded,
        )
        val job = SupervisorJob(viewModelScope.coroutineContext[Job])
        val scope = CoroutineScope(viewModelScope.coroutineContext + job)
        val sessionFeed = feed.copy(
            replies = feed.replies.map { data -> data.filter { it.isVisible } }.cachedIn(scope),
        )
        val previousSession = sessionJob
        sessionJob = job
        mutableUiState.update {
            it.copy(order = order, feed = sessionFeed, error = null, metadata = if (resetForAccount) null else it.metadata)
        }
        replySessions.value = if (resetForAccount) {
            sessionFeed.replies.onStart { emit(PagingData.empty()) }
        } else sessionFeed.replies
        previousSession?.cancel()
        scope.launch {
            feed.state.map { it.metadata }.filterNotNull().distinctUntilChanged().collect { metadata ->
                commentMutations.recordRoot(metadata.mainComment)
                mutableUiState.update { state ->
                    if (state.feed === sessionFeed) state.copy(metadata = metadata) else state
                }
            }
        }
    }

    fun selectOrder(order: CommentReplyOrder) {
        if (mutableUiState.value.order == order) return
        savedStateHandle[ORDER_KEY] = order.name
        startRepliesSession(order)
    }

    fun canAcceptInteraction(userId: Long): Boolean = currentUserId() == userId

    fun performInteraction(action: ArticleAuthAction, userId: Long) {
        if (action.postId != articleId.toLongOrNull() || currentUserId() != userId) return
        if (action is ArticleAuthAction.OpenCommentEditor) {
            commentEditor.open(ReplyTarget(articleId, action.parentId, action.authorName, action.excerpt, action.imageCount, action.rootCommentId))
            return
        }
    }

    private fun currentUserId() = (authRepository.state.value as? AuthState.Authenticated)?.userId

    private companion object {
        const val ORDER_KEY = "articleReplies.order"
    }
}

data class ArticleRepliesUiState(
    val order: CommentReplyOrder = CommentReplyOrder.Descending,
    val feed: CommentRepliesFeed? = null,
    /** Latest successful root comment; preserved when refreshing or changing order. */
    val metadata: CommentRepliesMetadata? = null,
    val error: DataError? = null,
)
