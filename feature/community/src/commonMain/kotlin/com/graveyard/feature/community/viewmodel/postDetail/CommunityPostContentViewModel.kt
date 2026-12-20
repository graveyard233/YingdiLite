package com.graveyard.feature.community.viewmodel.postDetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.graveyard.core.data.repository.CommunityPostResult
import com.graveyard.core.data.repository.CommunityRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class PostContentState(
    // null 只表示请求中。首次加载允许独立评论先显示。
    val result: CommunityPostResult? = null,
    val commentsAvailable: Boolean = true,
) {
    val post get() = (result as? CommunityPostResult.Content)?.post
}

/**
 * 正文和楼中楼都从父帖条目获取同一份请求结果。单栏恢复时回复页可能先组合，
 * 这里不依赖 SavedStateHandle，阅读位置和排序仍由各自的页面保存。
 */
internal class CommunityPostContentViewModel(
    private val posts: CommunityRepository,
    private val postId: Long,
) : ViewModel() {
    private val content = MutableStateFlow(PostContentState())
    val state = content.asStateFlow()

    init {
        load()
    }

    fun retry() {
        if (content.value.result != null) load()
    }

    private fun load() {
        // 重试和网络错误都不能解除之前明确的不可用状态，只有重新取得正文才能恢复评论。
        val previous = content.value
        content.value = previous.copy(result = null)
        viewModelScope.launch {
            val result = posts.getPostDetail(postId)
            val commentsAvailable = when (result) {
                is CommunityPostResult.Content -> true
                is CommunityPostResult.Unavailable -> false
                is CommunityPostResult.Failure -> previous.commentsAvailable
            }
            content.value = PostContentState(result, commentsAvailable)
        }
    }
}
