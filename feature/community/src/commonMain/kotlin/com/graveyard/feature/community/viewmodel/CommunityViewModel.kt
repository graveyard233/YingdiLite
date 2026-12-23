package com.graveyard.feature.community.viewmodel

import androidx.annotation.MainThread
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import com.graveyard.core.data.post.PostInteractions
import com.graveyard.core.data.comment.PostCommentVotes
import com.graveyard.core.data.repository.CommunityRepository
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.community.CommunityPost
import com.graveyard.core.model.community.CommunityPostOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class CommunityViewModel(
    private val repository: CommunityRepository,
    private val interactions: PostInteractions,
    private val commentVotes: PostCommentVotes,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(CommunityUiState())
    val uiState = mutableUiState.asStateFlow()
    val listLikeCounts = interactions.listLikeCounts
    val listReplyCounts = commentVotes.listReplyCounts

    private val sessions = mutableMapOf<Int, CommunityTagSession>()

    @MainThread
    fun updateCategories(tagIds: List<Int>, selectedTagId: Int) {
        val retainedIds = tagIds.toSet()
        require(
            tagIds.isNotEmpty() &&
                retainedIds.size == tagIds.size &&
                retainedIds.all { it > 0 },
        ) {
            "Community tag IDs must be positive and unique."
        }
        require(selectedTagId in retainedIds) { "Unknown community tag ID: $selectedTagId" }

        val removedSessions = (sessions.keys - retainedIds).mapNotNull(sessions::remove)
        mutableUiState.update { state ->
            state.copy(
                tagIds = tagIds.toList(),
                selectedTagId = selectedTagId,
                tags = tagIds.associateWith { state.tags[it] ?: CommunityTagUiState() },
            )
        }
        removedSessions.forEach { it.scope.cancel() }
    }

    /** The presenter obtains a fresh flow when the tag's order changes. */
    @MainThread
    fun postsFor(tagId: Int): Flow<PagingData<CommunityPost>> {
        val tag = requireNotNull(uiState.value.tags[tagId]) { "Unknown community tag ID: $tagId" }
        val session = sessionFor(tagId)
        session.paging?.let { return it.posts }
        val scope = session.scope.childScope()
        val posts = repository.getPosts(tagId, tag.order)
            // 放在 cachedIn 之前，只在分页真正从服务端加载时执行：新数据已包含本地写入，丢弃覆盖。
            .map { page ->
                page.map { post ->
                    interactions.discardListLikeCount(post.id)
                    commentVotes.discardListReplyCount(post.id)
                    post
                }
            }
            .onStart {
                if (uiState.value.tags[tagId]?.topPosts == null) refreshTopPosts(tagId)
            }
            .cachedIn(scope)
        session.paging = CommunityPostPaging(scope, posts)
        return posts
    }

    @MainThread
    fun selectOrder(tagId: Int, order: CommunityPostOrder) {
        val tag = uiState.value.tags[tagId] ?: return
        if (tag.order == order) return
        // Drop the previous PagingData replay before publishing the new sort order.
        sessions[tagId]?.let { session ->
            session.paging?.scope?.cancel()
            session.paging = null
        }
        updateTag(tagId) { it.copy(order = order) }
    }

    @MainThread
    fun refreshTopPosts(tagId: Int) {
        val tag = uiState.value.tags[tagId] ?: return
        val previous = tag.topPosts ?: CommunityTopPostsUiState()
        if (previous.isLoading) return

        val session = sessionFor(tagId)
        updateTag(tagId) { it.copy(topPosts = previous.copy(isLoading = true, error = null)) }

        session.scope.launch {
            try {
                val result = repository.getTopPosts(tagId)
                currentCoroutineContext().ensureActive()
                val topPosts = when (result) {
                    is DataResult.Success -> CommunityTopPostsUiState(items = result.data)
                    is DataResult.Failure -> previous.copy(error = result.error)
                }
                updateTag(tagId) { it.copy(topPosts = topPosts) }
            } finally {
                if (sessions[tagId] === session) {
                    updateTag(tagId) { state ->
                        val topPosts = state.topPosts
                        if (topPosts?.isLoading == true) {
                            state.copy(topPosts = topPosts.copy(isLoading = false))
                        } else {
                            state
                        }
                    }
                }
            }
        }
    }

    private fun sessionFor(tagId: Int): CommunityTagSession = sessions.getOrPut(tagId) {
        CommunityTagSession(viewModelScope.childScope())
    }

    private fun updateTag(tagId: Int, transform: (CommunityTagUiState) -> CommunityTagUiState) {
        mutableUiState.update { state ->
            val tag = state.tags[tagId] ?: return@update state
            state.copy(tags = state.tags + (tagId to transform(tag)))
        }
    }

    override fun onCleared() {
        sessions.values.forEach { it.scope.cancel() }
        sessions.clear()
        super.onCleared()
    }
}

private class CommunityTagSession(
    val scope: CoroutineScope,
    var paging: CommunityPostPaging? = null,
)

private class CommunityPostPaging(
    val scope: CoroutineScope,
    val posts: Flow<PagingData<CommunityPost>>,
)

private fun CoroutineScope.childScope() =
    CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
