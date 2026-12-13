package com.graveyard.yingdilite.navigation.community

import com.graveyard.feature.community.navigation.CommunityLayoutMode
import com.graveyard.yingdilite.navigation.PaneBounds
import com.graveyard.yingdilite.navigation.availablePaneIntervals

internal data class CommunityLayout(
    val mode: CommunityLayoutMode,
    val list: PaneBounds? = null,
    val detail: PaneBounds? = null,
    val comments: PaneBounds? = null,
) {
    val showsNavigation get() = mode != CommunityLayoutMode.ReadingSingle
    val post: PaneBounds?
        get() = detail?.let { it.copy(width = (comments?.right ?: it.right) - it.left) }
}

private object PaneMinimums {
    const val List = 320f
    const val Detail = 480f
    const val TripleDetail = 600f
    const val Comments = 320f
    const val Margin = 12f
    const val DualGap = 16f
    const val TripleGap = 8f
}

internal fun calculateCommunityLayout(
    width: Float,
    height: Float,
    reading: Boolean,
    navigationWidth: Float = 0f,
    verticalHinges: List<PaneBounds> = emptyList(),
    horizontalHinges: List<PaneBounds> = emptyList(),
    forceSingle: Boolean = false,
    includeList: Boolean = true,
): CommunityLayout {
    val usableWidth = (width - navigationWidth).coerceAtLeast(0f)
    val usableHeight = height.coerceAtLeast(0f)
    val columns = availablePaneIntervals(
        usableWidth,
        verticalHinges.map { (it.left - navigationWidth) to (it.right - navigationWidth) },
    )
    val band = availablePaneIntervals(usableHeight, horizontalHinges.map { it.top to it.bottom })
        .maxByOrNull { it.second - it.first } ?: (0f to 0f)
    val widest = columns.maxByOrNull { it.second - it.first } ?: (0f to 0f)

    fun single(mode: CommunityLayoutMode): CommunityLayout {
        val available = (widest.second - widest.first).coerceAtLeast(0f)
        val contentWidth = if (reading) available else minOf(available, 760f)
        val bounds = PaneBounds(
            widest.first + (available - contentWidth) / 2,
            band.first,
            contentWidth,
            band.second - band.first,
        )
        return if (reading) CommunityLayout(mode, detail = bounds) else CommunityLayout(mode, list = bounds)
    }

    if (!reading) return single(CommunityLayoutMode.Feed)
    if (forceSingle) return single(CommunityLayoutMode.ReadingSingle)

    val partitions = columns.map { (start, end) ->
        (start + PaneMinimums.Margin) to (end - PaneMinimums.Margin)
    }.filter { it.second > it.first }

    fun place(widths: List<Float>, gap: Float): List<PaneBounds>? {
        val panes = mutableListOf<PaneBounds>()
        var partition = 0
        var x = partitions.firstOrNull()?.first ?: return null
        for (paneWidth in widths) {
            while (partition < partitions.size && x + paneWidth > partitions[partition].second + 0.01f) {
                partition++
                x = partitions.getOrNull(partition)?.first ?: return null
            }
            panes += PaneBounds(x, band.first, paneWidth, band.second - band.first)
            x += paneWidth + gap
        }
        return panes
    }

    fun readingPanes(triple: Boolean): List<PaneBounds>? {
        val minDetail = if (triple) PaneMinimums.TripleDetail else PaneMinimums.Detail
        val gap = if (triple) PaneMinimums.TripleGap else PaneMinimums.DualGap
        fun widths(detail: Float) = if (triple) {
            listOf(PaneMinimums.List, detail, PaneMinimums.Comments)
        } else {
            listOf(detail, PaneMinimums.Comments)
        }
        if (place(widths(minDetail), gap) == null) return null
        var low = minDetail
        var high = 760f
        repeat(16) {
            val middle = (low + high) / 2
            if (place(widths(middle), gap) != null) low = middle else high = middle
        }
        return place(widths(low), gap)
    }

    if (includeList) {
        readingPanes(triple = true)?.let {
            return CommunityLayout(CommunityLayoutMode.ReadingTriple, it[0], it[1], it[2])
        }
    }
    readingPanes(triple = false)?.let {
        return CommunityLayout(CommunityLayoutMode.ReadingDual, detail = it[0], comments = it[1])
    }
    return single(CommunityLayoutMode.ReadingSingle)
}

internal fun calculateCommunitySingleLayout(
    width: Float,
    height: Float,
    vertical: List<PaneBounds>,
    horizontal: List<PaneBounds>,
) = calculateCommunityLayout(
    width = width,
    height = height,
    reading = true,
    verticalHinges = vertical,
    horizontalHinges = horizontal,
    forceSingle = true,
)
