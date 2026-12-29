package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import com.graveyard.core.designsystem.component.contentsearch.ContentSearchEffect
import com.graveyard.core.designsystem.component.contentsearch.ContentSearchState
import com.graveyard.core.designsystem.component.contentsearch.RichContentSearchEffect
import com.graveyard.core.designsystem.webview.RichContentController
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/** 原生段落的测量和高亮只属于当前帖子。 */
internal class PostBodySearch {
    var nativeAnchor: Int? = null
    val state = ContentSearchState(onResetAnchor = { nativeAnchor = null })
    var layout by mutableStateOf<TextLayoutResult?>(null)
    private var matches by mutableStateOf<List<IntRange>>(emptyList())
    val ranges get() = if (state.count == 0) emptyList() else matches

    fun complete(ranges: List<IntRange>, selected: Int) {
        matches = ranges
        state.complete(ranges.size, selected)
    }
}

@Composable
internal fun PostBodySearchEffect(
    search: PostBodySearch,
    list: LazyListState,
    text: String,
    textIndex: Int,
    web: RichContentController?,
    renderGeneration: Int,
    interactive: Boolean,
) {
    var previousList by remember(search) { mutableStateOf(list) }
    val prepareLayout: suspend () -> Unit = {
        if (previousList !== list) {
            val previous = previousList
            previousList = list
            // 单双栏使用独立列表。搜索中换栏时延续正文位置，不把内联评论索引带到宽屏。
            if (search.state.active && (web != null || textIndex >= 0)) {
                if (web != null) list.scrollToItem(0)
                else list.scrollToItem(previous.firstVisibleItemIndex, previous.firstVisibleItemScrollOffset)
            }
        }
    }
    if (web != null) {
        RichContentSearchEffect(
            search = search.state,
            controller = web,
            renderGeneration = renderGeneration,
            interactive = interactive,
            layoutKey = list,
            prepareLayout = prepareLayout,
            beforeReveal = {
                // 内联评论可能已将整个 WebView 推出视口，只有命中后才移动外层列表。
                if (list.canScrollBackward) list.scrollToItem(0)
            },
        )
    } else {
        val bottom = with(LocalDensity.current) { CommunityPostBottomBarHeight.roundToPx() }
        ContentSearchEffect(
            search.state, list, text, textIndex,
            interactive = interactive,
            prepareLayout = prepareLayout,
        ) { request, target ->
            if (textIndex >= 0) search.findNative(request, target, list, text, textIndex, bottom)
            else search.complete(emptyList(), 0)
        }
    }
}

private suspend fun PostBodySearch.findNative(
    action: ContentSearchState.Request,
    target: Int?,
    list: LazyListState,
    text: String,
    textIndex: Int,
    bottom: Int,
) {
    val matches = buildList<IntRange> {
        var start = 0
        while (start < text.length) {
            val hit = text.indexOf(action.query, startIndex = start, ignoreCase = true)
            if (hit < 0) break
            start = hit + action.query.length
            add(hit until start)
        }
    }
    if (matches.isEmpty()) {
        complete(emptyList(), 0)
        return
    }
    if (state.readingManually) {
        complete(matches, state.index.coerceIn(matches.indices))
        return
    }
    fun item() = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == textIndex }
    val offset = item()?.offset
    // 离屏时先让正文参与测量，再用实际换行结果精确定位到段内。
    if (offset == null) list.scrollToItem(textIndex)
    val measured = snapshotFlow { layout?.takeIf { it.layoutInput.text.text == text } }.filterNotNull().first()
    if (action !== state.request) return
    val top = list.layoutInfo.viewportStartOffset
    val anchor = nativeAnchor ?: if (offset == null || offset >= top) 0 else {
        measured.getLineStart(measured.getLineForVerticalPosition((top - offset).toFloat()))
    }
    if (target == null) nativeAnchor = anchor
    val selected = target?.takeIf { it in matches.indices }
        ?: matches.indexOfFirst { it.last >= anchor }.coerceAtLeast(0)
    complete(matches, selected)
    if (state.readingManually) return
    val range = matches[selected]
    val first = measured.getLineTop(measured.getLineForOffset(range.first))
    val last = measured.getLineBottom(measured.getLineForOffset(range.last))
    val end = list.layoutInfo.viewportEndOffset - bottom
    val y = item()?.offset ?: return
    if (y + first < top || y + last > end) {
        val desired = top + (end - top) * .35f
        list.scrollToItem(textIndex, (first - desired).roundToInt())
    }
}
