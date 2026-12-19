package com.graveyard.feature.community.ui.postDetail.screen

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import com.graveyard.core.designsystem.webview.RichContentController

/**
 * 列表接管手势时，向文末滚动先把位移交给网页，反向则在列表到顶后把余量交给网页。
 * 只有网页自身到顶后继续下拉才能展开大标题。
 */
@OptIn(ExperimentalMaterial3Api::class)
internal class HtmlPostScroll(
    private val list: LazyListState,
    private val bar: TopAppBarState,
    private val controller: RichContentController,
) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (available.y >= 0f) return Offset.Zero
        val barConsumed = moveBar(available.y).y.coerceIn(available.y, 0f)
        // 惯性尚未结束就反向拖动时，即使按在网页上，列表也可能直接接管手势。
        // 先滚完网页，只有越过文档底部的那部分位移才能让评论进入视口。
        val webConsumed = if (canForwardToWeb()) controller.scrollFromParent(available.y - barConsumed) else 0f
        if (webConsumed != 0f) bar.contentOffset += webConsumed
        return Offset(0f, barConsumed + webConsumed)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        val result = if (available.y > 0f && canForwardToWeb()) {
            controller.scrollFromParentWithResult(available.y)
        } else null
        val webConsumed = result?.consumed ?: 0f
        val remaining = available.y - webConsumed
        // 只用同一帧到达文首后的余量。网页忙碌或未绑定时也可能零消费，不能据此展开顶栏。
        if (remaining > 0f && result?.atTop == true) {
            bar.contentOffset = 0f
            val barConsumed = moveBar(remaining).y.coerceIn(0f, remaining)
            return Offset(0f, (webConsumed + barConsumed).coerceAtMost(available.y))
        }
        bar.contentOffset = (bar.contentOffset + consumed.y + webConsumed).coerceAtMost(0f)
        return Offset(0f, webConsumed)
    }

    // 网页自行派发的嵌套滚动不再回送给网页。评论仍在屏幕上时由列表继续滚动。
    private fun canForwardToWeb() = list.isScrollInProgress && !list.canScrollBackward

    val web: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y <= 0f || !list.canScrollBackward || list.isScrollInProgress) return Offset.Zero
            // 手指落在露出的网页上时，先把评论移出视口，再把同一帧的余量交还网页。
            // dispatchRawDelta 不重复派发 nested scroll，方向与手指位移相反。
            val consumed = (-list.dispatchRawDelta(-available.y)).coerceIn(0f, available.y)
            bar.contentOffset = (bar.contentOffset + consumed).coerceAtMost(0f)
            return Offset(0f, consumed)
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (available.y <= 0f || list.canScrollBackward || list.isScrollInProgress) return Offset.Zero
            bar.contentOffset = 0f
            return moveBar(available.y)
        }
    }

    private fun moveBar(delta: Float): Offset {
        val before = bar.heightOffset
        bar.heightOffset += delta
        return Offset(0f, bar.heightOffset - before)
    }
}
