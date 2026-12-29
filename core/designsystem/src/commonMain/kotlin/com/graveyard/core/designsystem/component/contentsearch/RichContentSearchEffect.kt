package com.graveyard.core.designsystem.component.contentsearch

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import com.graveyard.core.designsystem.webview.RichContentController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** 与正文一起挂载。渲染代次变化时恢复当前命中，外层滚动容器只在命中后参与定位。 */
@Composable
fun RichContentSearchEffect(
    search: ContentSearchState,
    controller: RichContentController,
    renderGeneration: Int,
    interactive: Boolean = true,
    layoutKey: Any? = null,
    prepareLayout: suspend () -> Unit = {},
    beforeReveal: suspend () -> Unit = {},
) {
    val reveal by rememberUpdatedState(beforeReveal)
    ContentSearchEffect(
        search, controller, renderGeneration, layoutKey,
        interactive = interactive,
        prepareLayout = prepareLayout,
        clear = controller::clearFindInPage,
    ) { request, target ->
        val anchor = search.webAnchor ?: search.webOffset
        if (target == null) search.webAnchor = anchor
        val result = controller.findInPage(request.query, anchor, target)
        if (request !== search.request) return@ContentSearchEffect
        if (result == null || result.count == 0) {
            search.complete(0, 0)
            return@ContentSearchEffect
        }
        search.complete(result.count, result.index)
        if (search.readingManually) return@ContentSearchEffect
        controller.stopScroll()
        reveal()
        if (request === search.request) controller.revealFindMatch()
    }
}

/** 原生正文和 HTML 共用请求时序。布局切换时先恢复阅读位置，再决定是否执行搜索。 */
@Composable
fun ContentSearchEffect(
    search: ContentSearchState,
    vararg contentKeys: Any?,
    interactive: Boolean = true,
    prepareLayout: suspend () -> Unit = {},
    clear: () -> Unit = {},
    find: suspend (ContentSearchState.Request, Int?) -> Unit,
) {
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val request = search.request
    LaunchedEffect(search, request, interactive, *contentKeys) {
        prepareLayout()
        if (!interactive) return@LaunchedEffect
        if (request == null) {
            clear()
            return@LaunchedEffect
        }
        if (!request.immediate && search.pending) {
            clear()
            delay(180)
        } else if (request.immediate && ime.getBottom(density) > 0) {
            // 键盘搜索键和前后项都会收起键盘，等正文视口恢复后再定位。
            withTimeoutOrNull(400) { snapshotFlow { ime.getBottom(density) }.first { it == 0 } }
            withFrameNanos { }
        }
        if (request !== search.request) return@LaunchedEffect
        // 重新挂载正文时按原序号恢复，连续补字则按输入起点选取首项。
        val target = request.index ?: search.index.takeIf { !search.pending && search.count > 0 }
        find(request, target)
    }
}
