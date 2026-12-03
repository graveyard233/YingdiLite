package com.graveyard.feature.community.viewmodel

import androidx.annotation.MainThread
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.graveyard.core.data.repository.CommunityRepository
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.model.community.CommunityPost
import com.graveyard.core.model.community.CommunityPostOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class CommunityViewModel(
    private val repository: CommunityRepository,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(CommunityUiState())
    val uiState = mutableUiState.asStateFlow()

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

    /** The page obtains a paging flow for each tag registered by [updateCategories]. */
    @MainThread
    fun postsFor(tagId: Int): Flow<PagingData<CommunityPost>> {
        require(tagId in uiState.value.tags) { "Unknown community tag ID: $tagId" }
        return sessionFor(tagId).posts
    }

    @MainThread
    fun selectOrder(tagId: Int, order: CommunityPostOrder) {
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

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun sessionFor(tagId: Int): CommunityTagSession = sessions.getOrPut(tagId) {
        val parent = viewModelScope.coroutineContext
        val scope = CoroutineScope(parent + SupervisorJob(parent[Job]))
        val posts = uiState
            .mapNotNull { it.tags[tagId]?.order }
            .distinctUntilChanged()
            .flatMapLatest { order -> repository.getPosts(tagId = tagId, order = order) }
            .cachedIn(scope)
        CommunityTagSession(scope, posts)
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
    val posts: Flow<PagingData<CommunityPost>>,
)
