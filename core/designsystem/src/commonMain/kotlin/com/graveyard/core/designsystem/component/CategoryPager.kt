package com.graveyard.core.designsystem.component

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

class CategoryPager internal constructor(
    val state: PagerState,
    val userScrollEnabled: Boolean,
    val selectTag: (Int) -> Unit,
    val isCurrentPage: (Int) -> Boolean,
)

@Composable
fun rememberCategoryPager(
    categoryIds: List<Int>,
    selectedTagId: Int,
    canSelectTag: Boolean,
    onSelectTag: (Int) -> Unit,
): CategoryPager {
    val pagerState = rememberPagerState(initialPage = categoryIds.indexOf(selectedTagId)) { categoryIds.size }
    val currentTagId by rememberUpdatedState(selectedTagId)
    val currentCategoryIds by rememberUpdatedState(categoryIds)
    val selectTag by rememberUpdatedState(onSelectTag)
    val canSelectTagNow by rememberUpdatedState(canSelectTag)
    var pagerCategoryIds by remember { mutableStateOf(emptyList<Int>()) }
    var pagerTagId by remember { mutableStateOf<Int?>(null) }
    var wasPagerInteractive by remember { mutableStateOf(false) }
    var isSynchronizingPager by remember { mutableStateOf(true) }
    var pagerNavigationRequest by remember { mutableStateOf(0) }

    val isCurrentPage: (Int) -> Boolean = { tagId ->
        canSelectTagNow && currentTagId == tagId && pagerTagId == tagId &&
            !isSynchronizingPager &&
            !pagerState.isScrollInProgress &&
            currentCategoryIds.getOrNull(pagerState.settledPage) == tagId
    }
    val onTabClick: (Int) -> Unit = { tagId ->
        if (canSelectTagNow) {
            isSynchronizingPager = true
            pagerNavigationRequest++
            selectTag(tagId)
        }
    }

    LaunchedEffect(categoryIds, selectedTagId, canSelectTag, pagerNavigationRequest) {
        val request = pagerNavigationRequest
        isSynchronizingPager = true
        try {
            val page = categoryIds.indexOf(selectedTagId)
            if (pagerCategoryIds != categoryIds || !canSelectTag || !wasPagerInteractive) {
                pagerState.requestScrollToPage(page)
                snapshotFlow { !pagerState.isScrollInProgress && pagerState.settledPage == page }
                    .first { it }
            } else if (pagerState.isScrollInProgress || pagerState.settledPage != page) {
                pagerState.animateScrollToPage(page)
            }
        } finally {
            if (pagerNavigationRequest == request && currentTagId == selectedTagId &&
                currentCategoryIds == categoryIds && canSelectTagNow == canSelectTag
            ) {
                // A gesture can interrupt a tab animation and report its own settled page.
                pagerCategoryIds = categoryIds
                pagerTagId = selectedTagId
                wasPagerInteractive = canSelectTag
                isSynchronizingPager = false
            }
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow {
            // A new shared selection must be applied before this pager can report another swipe.
            if (
                !canSelectTagNow || !wasPagerInteractive ||
                isSynchronizingPager || pagerTagId != currentTagId ||
                pagerState.isScrollInProgress || pagerCategoryIds != currentCategoryIds
            ) {
                null
            } else {
                currentCategoryIds.getOrNull(pagerState.settledPage)
            }
        }.filterNotNull().collect { tagId ->
            if (tagId != currentTagId) selectTag(tagId)
        }
    }

    return CategoryPager(
        state = pagerState,
        userScrollEnabled = canSelectTag && wasPagerInteractive && pagerCategoryIds == categoryIds,
        selectTag = onTabClick,
        isCurrentPage = isCurrentPage,
    )
}
