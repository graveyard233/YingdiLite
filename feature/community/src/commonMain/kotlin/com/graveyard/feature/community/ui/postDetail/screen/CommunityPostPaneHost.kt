package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.graveyard.feature.community.navigation.CommunityPresentation
import kotlinx.coroutines.launch

private const val BODY = 0
private const val COMMENTS = 1
private object PostBackInfo : NavigationEventInfo()

/** 单栏的正文和评论共用同一个返回栈条目。三栏时左侧列表由外层场景负责。 */
@Composable
internal fun CommunityPostPaneHost(
    presentation: CommunityPresentation,
    onLoadComments: () -> Unit,
    body: @Composable (Boolean, () -> Unit) -> Unit,
    comments: @Composable (() -> Unit) -> Unit,
) {
    val wide = presentation.panesSideBySide
    val scope = rememberCoroutineScope()
    val state = rememberSaveableStateHolder()
    var focus by rememberSaveable { mutableStateOf(BODY) }
    val pager = rememberPagerState(initialPage = focus) { 2 }
    var predicting by remember { mutableStateOf(false) }
    val back = rememberNavigationEventState(
        currentInfo = PostBackInfo, backInfo = listOf(PostBackInfo), forwardInfo = emptyList(),
    )
    // 预组合相邻页是为了保留长文，只有真正进入评论才启动分页。
    LaunchedEffect(wide, focus, presentation.interactive) {
        if (presentation.interactive && (wide || focus == COMMENTS)) onLoadComments()
    }
    LaunchedEffect(wide) {
        predicting = false
        pager.requestScrollToPage(focus)
        if (wide) return@LaunchedEffect
        launch {
            snapshotFlow { pager.settledPage }.collect { if (!predicting) focus = it }
        }
        snapshotFlow {
            (back.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent
        }.collect { event ->
            if (event == null) return@collect
            predicting = true
            // 分页偏移范围为正负半页，越过中点后改用正文作为锚点。
            val progress = event.progress.coerceIn(0f, 1f)
            if (progress <= 0.5f) pager.requestScrollToPage(COMMENTS, -progress)
            else pager.requestScrollToPage(BODY, 1f - progress)
        }
    }
    val returnToBody = !wide && (predicting || focus == COMMENTS || pager.targetPage == COMMENTS)
    fun settle(page: Int) {
        if (!presentation.interactive || wide) return
        scope.launch {
            try {
                pager.animateScrollToPage(page)
                focus = page
            } finally {
                predicting = false
            }
        }
    }
    NavigationBackHandler(
        state = back,
        isBackEnabled = presentation.interactive && returnToBody,
        onBackCancelled = { settle(COMMENTS) },
        onBackCompleted = { settle(BODY) },
    )
    val detailPage: @Composable () -> Unit = {
        state.SaveableStateProvider(BODY) { body(wide || pager.currentPage == BODY) { settle(COMMENTS) } }
    }
    val commentsPage: @Composable () -> Unit = {
        state.SaveableStateProvider(COMMENTS) { comments { settle(BODY) } }
    }
    if (!wide) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
            userScrollEnabled = presentation.interactive && !predicting,
        ) { page -> if (page == BODY) detailPage() else commentsPage() }
        return
    }

    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            Box(Modifier.fillMaxSize()) { detailPage() }
            Box(Modifier.fillMaxSize()) { commentsPage() }
        },
    ) { measurables, constraints ->
        val detailWidth = (presentation.detailWidth * density).toInt().coerceIn(0, constraints.maxWidth)
        val commentsX = (presentation.commentsStart * density).toInt().coerceIn(detailWidth, constraints.maxWidth)
        val detail = measurables[0].measure(Constraints.fixed(detailWidth, constraints.maxHeight))
        val comments = measurables[1].measure(
            Constraints.fixed(constraints.maxWidth - commentsX, constraints.maxHeight),
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            detail.place(0, 0)
            comments.place(commentsX, 0)
        }
    }
}
