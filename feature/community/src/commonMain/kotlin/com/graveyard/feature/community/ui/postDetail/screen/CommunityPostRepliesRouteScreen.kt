package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostRepliesViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun CommunityPostRepliesRouteScreen(
    commentId: Long,
    interactive: Boolean,
    onBack: () -> Unit,
    onImageClick: (List<String>, Int) -> Unit,
) {
    val viewModel = koinViewModel<CommunityPostRepliesViewModel> { parametersOf(commentId) }
    val session by viewModel.uiState.collectAsState()
    val blocklist by viewModel.blocklist.collectAsState()
    val metadata by viewModel.metadata.collectAsState()
    val replies = viewModel.replies.collectAsLazyPagingItems()
    val list = rememberLazyListState()
    var lastOrder by rememberSaveable { mutableStateOf(session.order.name) }
    LaunchedEffect(session.order) {
        // 只在用户切换排序后回顶，图库返回和窗口变化沿用原位置。
        if (lastOrder != session.order.name) {
            list.scrollToItem(0)
            lastOrder = session.order.name
        }
    }
    CommunityPostRepliesPage(
        metadata = metadata,
        replies = replies,
        order = session.order,
        list = list,
        blocklist = blocklist,
        interactive = interactive,
        onBack = onBack,
        onRetryBlocklist = { if (interactive) viewModel.retryBlocklist() },
        onToggleOrder = { if (interactive) viewModel.toggleOrder() },
        onImageClick = onImageClick,
    )
}
