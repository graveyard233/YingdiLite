package com.graveyard.core.designsystem.component.comment

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.BottomAppBarScrollBehavior
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.core.designsystem.generated.resources.Res
import yingdilite.core.designsystem.generated.resources.comments_title

/** 统一评论页的滚动行为和安全区。底栏由各页面提供，回顶时同步展开底栏。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsScaffold(
    listState: LazyListState,
    navigationIcon: @Composable () -> Unit,
    bottomBar: (@Composable (scrollBehavior: BottomAppBarScrollBehavior, onToTopClick: () -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier,
    bottomBarModifier: Modifier = Modifier,
    snackbarHost: @Composable () -> Unit = {},
    topBarActions: @Composable () -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) {
    val bottomBarScrollBehavior = if (bottomBar != null) {
        val canScroll by remember(listState) {
            derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
        }
        val behavior = BottomAppBarDefaults.exitAlwaysScrollBehavior(
            canScroll = { canScroll },
            snapAnimationSpec = tween(150),
        )
        LaunchedEffect(canScroll) {
            if (!canScroll) {
                behavior.state.heightOffset = 0f
                behavior.state.contentOffset = 0f
            }
        }
        behavior
    } else {
        null
    }
    // 顶栏保持小标题高度，仅随内容滚动在 surface / surfaceContainer 之间切换底色。
    val topBarState = rememberSaveable(saver = TopAppBarState.Saver) {
        TopAppBarState(initialHeightOffsetLimit = -Float.MAX_VALUE, initialHeightOffset = 0f, initialContentOffset = 0f)
    }
    val topBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(
        scrollableState = listState,
        state = topBarState,
    )
    // 下拉刷新会在 onPostScroll 中把下拉位移作为 consumed 上报给外层，若直接使用 pinned 行为的
    // 连接，contentOffset 会被加成正数，导致列表仍在顶部时顶栏就切换到 scrolled 底色。
    val topBarConnection = rememberTopBarScrollConnection(topBarScrollBehavior, listState)
    val stableSafeDrawing = WindowInsets.safeDrawing.exclude(WindowInsets.ime)
    val atTop by remember(listState) { derivedStateOf { !listState.canScrollBackward } }
    LaunchedEffect(atTop) {
        // 排序切换和回到顶部也可能通过程序滚动完成，没有 fling 回调。
        if (atTop) topBarState.contentOffset = 0f
    }
    val bottomBarScrollModifier = bottomBarScrollBehavior?.let {
        Modifier.nestedScroll(it.nestedScrollConnection)
    } ?: Modifier
    Scaffold(
        modifier = modifier.fillMaxSize()
            .then(bottomBarScrollModifier)
            .nestedScroll(topBarConnection),
        contentWindowInsets = stableSafeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.comments_title)) },
                navigationIcon = navigationIcon,
                actions = { topBarActions() },
                scrollBehavior = topBarScrollBehavior,
            )
        },
        snackbarHost = snackbarHost,
        bottomBar = {
            if (bottomBar != null && bottomBarScrollBehavior != null) {
                val coroutineScope = rememberCoroutineScope()
                Box(
                    modifier = bottomBarModifier
                        .fillMaxWidth()
                        .background(BottomAppBarDefaults.containerColor)
                        .windowInsetsPadding(stableSafeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                        .clipToBounds(),
                ) {
                    bottomBar(bottomBarScrollBehavior) {
                        coroutineScope.launch {
                            listState.animateScrollToItem(0)
                            bottomBarScrollBehavior.state.heightOffset = 0f
                            bottomBarScrollBehavior.state.contentOffset = 0f
                        }
                    }
                }
            }
        },
    ) { scaffoldPadding ->
        val layoutDirection = LocalLayoutDirection.current
        // Overlay the collapsing bar so its height changes do not resize the scrolling list.
        val contentPadding = PaddingValues(
            start = scaffoldPadding.calculateStartPadding(layoutDirection),
            top = scaffoldPadding.calculateTopPadding(),
            end = scaffoldPadding.calculateEndPadding(layoutDirection),
        )
        content(
            Modifier.fillMaxSize()
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding)
                .windowInsetsPadding(stableSafeDrawing.only(WindowInsetsSides.Bottom))
                .clipToBounds(),
        )
    }
}

/**
 * 与 [TopAppBarDefaults.pinnedScrollBehavior] 的嵌套滚动逻辑一致，但只统计数据真正上滚的距离：
 * 下拉刷新会把下拉位移作为 consumed 上报，若直接累加会把 contentOffset 推成正数，使列表仍在顶部时
 * 顶栏就误切换到 scrolled 底色。这里正向位移最多只回退到 0，并在滚动结束后按列表实际位置复位。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberTopBarScrollConnection(
    scrollBehavior: TopAppBarScrollBehavior,
    listState: LazyListState,
): NestedScrollConnection = remember(scrollBehavior, listState) {
    object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            val state = scrollBehavior.state
            if (consumed.y < 0f) {
                state.contentOffset += consumed.y
            } else if (consumed.y > 0f) {
                state.contentOffset = (state.contentOffset + consumed.y).coerceAtMost(0f)
            }
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            if (!listState.canScrollBackward) scrollBehavior.state.contentOffset = 0f
            return Velocity.Zero
        }
    }
}
