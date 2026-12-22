package com.graveyard.feature.news.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.map
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.comment.CommentBlocklistController
import com.graveyard.core.data.comment.CommentVoteSource
import com.graveyard.core.data.comment.PostCommentVotes
import com.graveyard.core.data.post.PostInteractionFeedback
import com.graveyard.core.data.post.PostInteractions
import com.graveyard.core.data.post.interactionSnapshot
import com.graveyard.core.data.repository.UserSettingRepository
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.CommentsFeed
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.repository.CardRepository
import com.graveyard.core.data.repository.NewsRepository
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.designsystem.webview.RichContentReadingState
import com.graveyard.core.designsystem.component.ReplyTarget
import com.graveyard.core.model.comment.Comment
import com.graveyard.core.model.comment.CommentOrder
import com.graveyard.core.model.comment.withVisibleReplies
import com.graveyard.core.model.comment.CommentsMetadata
import com.graveyard.core.model.author.Author
import com.graveyard.core.model.user.ReadHistoryEntry
import com.graveyard.core.model.user.ReadHistoryKind
import com.graveyard.feature.news.navigation.ArticleAuthAction
import com.graveyard.feature.news.navigation.toIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class ArticleViewModel internal constructor(
    private val repository: NewsRepository,
    private val commentRepository: CommentRepository,
    private val cardRepository: CardRepository,
    private val authRepository: AuthRepository,
    private val userSettingRepository: UserSettingRepository,
    postCommentVotes: PostCommentVotes,
    private val interactions: PostInteractions,
    private val articleId: String,
    articleTitle: String,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val readingSession = ArticleReadingSession(articleId.toLongOrNull() ?: 0L, postCommentVotes)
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

    val readingState = RichContentReadingState(
        savedSnapshot = savedStateHandle[READING_POSITION_KEY],
        onSnapshotChanged = { savedStateHandle[READING_POSITION_KEY] = it },
    )
    private val mutableUiState = MutableStateFlow(
        ArticleUiState(
            articleId = articleId,
            articleTitle = articleTitle,
        ),
    )
    val uiState: StateFlow<ArticleUiState> = mutableUiState.asStateFlow()
    private val mutableCommentsState = MutableStateFlow(ArticleCommentsUiState())
    val commentsState: StateFlow<ArticleCommentsUiState> = mutableCommentsState.asStateFlow()
    private val mutableHearthstoneCardState = MutableStateFlow<HearthstoneCardDialogState?>(null)
    internal val hearthstoneCardState = mutableHearthstoneCardState.asStateFlow()
    private var hearthstoneCardRequest: Job? = null
    private var hearthstoneCardGeneration = 0L
    private var request: Job? = null
    private var commentsSessionJob: Job? = null
    private var readRecordSaved = false
    private val postId = articleId.toLongOrNull()?.takeIf { it > 0 } ?: 0L

    /** 点火、点踩、收藏按账号和文章 ID 共享，同一篇文章从不同入口打开时状态一致。 */
    val interaction = interactions.observe(postId)
    private val mutableInteractionFeedback = MutableStateFlow<ArticleInteractionFeedback?>(null)
    internal val interactionFeedback = mutableInteractionFeedback.asStateFlow()

    init {
        viewModelScope.launch {
            // 切号后清掉上一账号的本地评论变更，并按新账号重建分页，避免沿用旧账号的赞踩状态。
            commentVotes.account.drop(1).collect {
                commentMutations.clear()
                if (mutableCommentsState.value.feed != null) startCommentsSession()
            }
        }
        loadArticle()
    }

    fun loadArticle() {
        request?.cancel()
        mutableUiState.update { it.copy(isLoading = true, error = null) }
        request = viewModelScope.launch {
            val id = articleId.toLongOrNull()?.takeIf { it > 0 }
            val result = if (id == null) {
                DataResult.Failure(DataError.Parsing)
            } else {
                interactions.load(id, { repository.getArticleContent(id) }) {
                    when (it) {
                        is DataResult.Success -> it.data.interactionSnapshot()
                        is DataResult.Failure -> null
                    }
                }
            }
            currentCoroutineContext().ensureActive()
            mutableUiState.update {
                when (result) {
                    is DataResult.Success -> it.copy(
                        content = result.data,
                        newsAuthor = result.data.newsAuthor,
                        isLoading = false,
                        error = null,
                    )
                    is DataResult.Failure -> it.copy(
                        content = null,
                        newsAuthor = Author(),
                        isLoading = false,
                        error = result.error,
                    )
                }
            }
            if (result is DataResult.Success) {
                result.data.replyNum.toLongOrNull()?.let { commentMutations.recordArticleCount(it) }
            }
        }
    }

    internal fun markArticleRead() {
        val postId = articleId.toLongOrNull()?.takeIf { it > 0L } ?: return
        val state = uiState.value
        val content = state.content ?: return
        if (readRecordSaved || content.articleId != postId) return
        readRecordSaved = true
        val entry = ReadHistoryEntry(
            postId = postId.toString(),
            readAt = Clock.System.now().epochSeconds,
            title = state.articleTitle,
            kind = ReadHistoryKind.News,
            author = content.newsAuthor.username,
        )
        viewModelScope.launch {
            userSettingRepository.mergeReadHistory(listOf(entry))
        }
    }

    internal fun openHearthstoneCard(cardId: Long, cardName: String, imageUrl: String?) {
        if (cardId <= 0L) return
        val current = mutableHearthstoneCardState.value
        if (current?.cardId == cardId && current.isLoading) return
        loadHearthstoneCard(HearthstoneCardDialogState(cardId, cardName, imageUrl))
    }

    internal fun retryHearthstoneCard() {
        val current = mutableHearthstoneCardState.value ?: return
        if (current.error == null || current.isLoading) return
        loadHearthstoneCard(current.copy(isLoading = true, card = null, error = null))
    }

    internal fun dismissHearthstoneCard() {
        hearthstoneCardGeneration++
        hearthstoneCardRequest?.cancel()
        hearthstoneCardRequest = null
        mutableHearthstoneCardState.value = null
    }

    private fun loadHearthstoneCard(selected: HearthstoneCardDialogState) {
        hearthstoneCardRequest?.cancel()
        val generation = ++hearthstoneCardGeneration
        mutableHearthstoneCardState.value = selected
        hearthstoneCardRequest = viewModelScope.launch {
            val result = cardRepository.getHearthstoneCard(selected.cardId)
            currentCoroutineContext().ensureActive()
            if (generation != hearthstoneCardGeneration) return@launch
            mutableHearthstoneCardState.value = when (result) {
                is DataResult.Success -> selected.copy(isLoading = false, card = result.data)
                is DataResult.Failure -> selected.copy(isLoading = false, error = result.error)
            }
        }
    }

    private fun currentUserId(): Long? = (authRepository.state.value as? AuthState.Authenticated)?.userId

    fun syncInteraction(userId: Long) {
        if (!canAcceptInteraction(userId)) return
        viewModelScope.launch {
            interactions.interact(postId, userId)?.let { mutableInteractionFeedback.value = ArticleInteractionFeedback(userId, it) }
        }
    }

    /** The route claims a saved result only after this VM can accept it. */
    fun canAcceptInteraction(userId: Long): Boolean = !uiState.value.isLoading && uiState.value.content != null &&
        interactions.canSubmit(postId, userId)

    fun isGuest() = interactions.isGuest()

    fun performInteraction(
        action: ArticleAuthAction,
        userId: Long,
        resumedAfterLogin: Boolean = false,
        canWrite: () -> Boolean = { true },
    ) {
        if (action.postId != postId) return
        if (action is ArticleAuthAction.OpenCommentEditor) {
            if (currentUserId() == userId) commentEditor.open(
                ReplyTarget(articleId, action.parentId, action.authorName, action.excerpt, action.imageCount, action.rootCommentId),
            )
            return
        }
        // 评论赞踩的登录续接由评论区自行认领，不经过文章互动。
        val intent = action.toIntent() ?: return
        if (!canAcceptInteraction(userId)) return
        viewModelScope.launch {
            interactions.interact(postId, userId, intent) {
                uiState.value.content != null && canWrite()
            }?.let { message ->
                // 登录后目标已达成时不提示。
                if (!resumedAfterLogin || message !is PostInteractionFeedback.AlreadyVoted) {
                    mutableInteractionFeedback.value = ArticleInteractionFeedback(userId, message)
                }
            }
        }
    }

    internal fun takeInteractionFeedback(feedback: ArticleInteractionFeedback): PostInteractionFeedback? {
        if (!mutableInteractionFeedback.compareAndSet(feedback, null)) return null
        val message = feedback.message
        val eligible = if (message is PostInteractionFeedback.LoginRequired) {
            isGuest()
        } else {
            interactions.isCurrentUser(feedback.userId)
        }
        return message.takeIf { eligible }
    }

    override fun onCleared() {
        readingSession.close()
        super.onCleared()
    }

    fun loadComments() {
        if (mutableCommentsState.value.feed != null) return
        startCommentsSession()
    }

    /** Creates a paging session for the current order and account, replacing any previous one. */
    private fun startCommentsSession() {
        val postId = articleId.toLongOrNull()?.takeIf { it > 0L }
        if (postId == null) {
            mutableCommentsState.update { it.copy(error = DataError.Parsing) }
            return
        }
        val feed = commentRepository.getComments(
            postId = postId,
            order = mutableCommentsState.value.order,
            onCommentsLoaded = commentVotes.account.value::onCommentsLoaded,
        )
        commentsSessionJob?.cancel()
        val sessionJob = SupervisorJob(viewModelScope.coroutineContext[Job])
        commentsSessionJob = sessionJob
        val sessionScope = CoroutineScope(viewModelScope.coroutineContext + sessionJob)
        val sessionFeed = feed.copy(
            comments = feed.comments
                .map { pagingData ->
                    pagingData
                        .filter { it.mainComment.isVisible }
                        .map { thread ->
                            thread.withVisibleReplies().also {
                                commentMutations.recordRoot(it.mainComment)
                            }
                        }
                }
                .cachedIn(sessionScope),
        )
        mutableCommentsState.update { it.copy(feed = sessionFeed, metadata = null, error = null) }
        // The first-page metadata travels next to the paging data, so the UI never has to look
        // inside the list for it. A failed refresh keeps the last successful metadata.
        sessionScope.launch {
            feed.state.map { it.metadata }.distinctUntilChanged().collect { rawMetadata ->
                val metadata = rawMetadata?.let {
                    it.copy(
                        hotComments = it.hotComments
                            .filter { thread -> thread.mainComment.isVisible }
                            .map { thread ->
                                thread.withVisibleReplies().also { commentMutations.recordRoot(it.mainComment) }
                            },
                    )
                }
                mutableCommentsState.update { current ->
                    if (current.feed === sessionFeed) current.copy(metadata = metadata) else current
                }
            }
        }
    }

    fun selectCommentOrder(order: CommentOrder) {
        if (mutableCommentsState.value.order == order) return
        commentsSessionJob?.cancel()
        commentsSessionJob = null
        mutableCommentsState.update { it.copy(order = order, feed = null, metadata = null, error = null) }
        loadComments()
    }

    fun onMoreClicked() {
        // Reserved for the article actions menu.
    }

    private companion object {
        const val READING_POSITION_KEY = "article.readingPosition"
    }
}

data class ArticleCommentsUiState(
    val order: CommentOrder = CommentOrder.Hot,
    val feed: CommentsFeed? = null,
    /** Latest first page of [feed]; kept while a refresh is loading or after it failed. */
    val metadata: CommentsMetadata? = null,
    /** Failure to create a session; request failures are reported by Paging. */
    val error: DataError? = null,
)
