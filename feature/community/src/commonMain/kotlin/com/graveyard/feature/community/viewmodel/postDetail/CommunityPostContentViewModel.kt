package com.graveyard.feature.community.viewmodel.postDetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.graveyard.core.data.comment.CommentDraftStore
import com.graveyard.core.data.comment.PostCommentVotes
import com.graveyard.core.data.post.PostInteractionFeedback
import com.graveyard.core.data.post.PostInteractions
import com.graveyard.core.data.post.interactionSnapshot
import com.graveyard.core.data.repository.CommunityPostResult
import com.graveyard.core.data.repository.CommunityRepository
import com.graveyard.feature.community.navigation.CommunityPostAuthAction
import com.graveyard.feature.community.navigation.toIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

internal data class PostContentState(
    // null 只表示请求中。首次加载允许独立评论先显示。
    val result: CommunityPostResult? = null,
    val commentsAvailable: Boolean = true,
) {
    val post get() = (result as? CommunityPostResult.Content)?.post
}

internal data class CommunityPostFeedback(
    val userId: Long,
    val message: PostInteractionFeedback,
)

/**
 * 正文和楼中楼都从父帖条目获取同一份请求结果。单栏恢复时回复页可能先组合，
 * 这里不依赖 SavedStateHandle，阅读位置和排序仍由各自的页面保存。
 */
internal class CommunityPostContentViewModel(
    private val repository: CommunityRepository,
    private val interactions: PostInteractions,
    private val commentVotes: PostCommentVotes,
    private val postId: Long,
) : ViewModel() {
    private val content = MutableStateFlow(PostContentState())
    val state = content.asStateFlow()
    val interaction = interactions.observe(postId)
    val votes = commentVotes.acquire(postId)
    val drafts = CommentDraftStore()
    private val mutableFeedback = MutableStateFlow<CommunityPostFeedback?>(null)
    val feedback = mutableFeedback.asStateFlow()

    init {
        viewModelScope.launch {
            votes.account.drop(1).collect {
                drafts.clear()
                content.value.post?.let { votes.mutations.recordPostReplyCount(it.replyNum.toLong()) }
            }
        }
        load()
    }

    override fun onCleared() {
        drafts.clear()
        commentVotes.release(postId)
        super.onCleared()
    }

    fun retry() {
        if (content.value.result != null) load()
    }

    fun canSubmit(userId: Long, action: CommunityPostAuthAction? = null) =
        state.value.post != null && interactions.canSubmit(postId, userId, action?.toIntent())

    fun isGuest() = interactions.isGuest()

    fun syncInteraction(userId: Long) {
        if (!canSubmit(userId)) return
        viewModelScope.launch {
            interactions.interact(postId, userId)?.let { mutableFeedback.value = CommunityPostFeedback(userId, it) }
        }
    }

    fun performInteraction(
        action: CommunityPostAuthAction,
        userId: Long,
        resumedAfterLogin: Boolean = false,
        canWrite: () -> Boolean,
    ) {
        if (!canSubmit(userId, action)) return
        viewModelScope.launch {
            interactions.interact(postId, userId, action.toIntent()) {
                state.value.post != null && canWrite()
            }?.let { message ->
                if (!resumedAfterLogin || message !is PostInteractionFeedback.AlreadyVoted) {
                    mutableFeedback.value = CommunityPostFeedback(userId, message)
                }
            }
        }
    }

    fun takeFeedback(feedback: CommunityPostFeedback): PostInteractionFeedback? {
        if (!mutableFeedback.compareAndSet(feedback, null)) return null
        val message = feedback.message
        val eligible = if (message is PostInteractionFeedback.LoginRequired) {
            isGuest()
        } else {
            interactions.isCurrentUser(feedback.userId)
        }
        return message.takeIf { eligible }
    }

    private fun load() {
        // 重试和网络错误都不能解除之前明确的不可用状态，只有重新取得正文才能恢复评论。
        val previous = content.value
        content.value = previous.copy(result = null)
        viewModelScope.launch {
            val result = interactions.load(postId, { repository.getPostDetail(postId) }) {
                (it as? CommunityPostResult.Content)?.post?.interactionSnapshot()
            }
            val commentsAvailable = when (result) {
                is CommunityPostResult.Content -> {
                    votes.mutations.recordPostReplyCount(result.post.replyNum.toLong())
                    true
                }
                is CommunityPostResult.Unavailable -> false
                is CommunityPostResult.Failure -> previous.commentsAvailable
            }
            content.value = PostContentState(result, commentsAvailable)
        }
    }
}
