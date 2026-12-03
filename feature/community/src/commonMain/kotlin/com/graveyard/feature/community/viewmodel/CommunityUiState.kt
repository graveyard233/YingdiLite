package com.graveyard.feature.community.viewmodel

import androidx.paging.LoadState
import com.graveyard.core.data.result.DataError
import com.graveyard.core.model.community.CommunityPostOrder
import com.graveyard.core.model.community.CommunityTopPost

internal data class CommunityUiState(
    val tagIds: List<Int> = emptyList(),
    val selectedTagId: Int? = null,
    val tags: Map<Int, CommunityTagUiState> = emptyMap(),
)

internal data class CommunityTagUiState(
    val order: CommunityPostOrder = CommunityPostOrder.Created,
    val topPosts: CommunityTopPostsUiState? = null,
) {
    /** Set [hasPresentedContent] once this paging presenter first renders [CommunityContentState.Content]. */
    fun contentState(refresh: LoadState?, hasPresentedContent: Boolean): CommunityContentState = when {
        hasPresentedContent -> CommunityContentState.Content
        refresh is LoadState.Error -> CommunityContentState.ListError
        refresh is LoadState.NotLoading && topPosts?.isLoading == false -> CommunityContentState.Content
        else -> CommunityContentState.Loading
    }
}

internal enum class CommunityContentState { Loading, ListError, Content }

internal data class CommunityTopPostsUiState(
    val items: List<CommunityTopPost> = emptyList(),
    val isLoading: Boolean = false,
    val error: DataError? = null,
)
