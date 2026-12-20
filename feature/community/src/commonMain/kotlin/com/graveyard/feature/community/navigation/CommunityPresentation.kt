package com.graveyard.feature.community.navigation

import androidx.compose.runtime.staticCompositionLocalOf

enum class CommunityLayoutMode { Feed, ReadingSingle, ReadingDual, ReadingTriple }

/** Shared presentation contract. The app owns window and scene decisions. */
data class CommunityPresentation(
    val layoutMode: CommunityLayoutMode = CommunityLayoutMode.Feed,
    val selectedPostId: Long? = null,
    val listVisible: Boolean = true,
    val repliesVisible: Boolean = false,
    val interactive: Boolean = true,
    val detailWidth: Float = 0f,
    val commentsStart: Float = 0f,
) {
    val panesSideBySide: Boolean
        get() = layoutMode == CommunityLayoutMode.ReadingDual || layoutMode == CommunityLayoutMode.ReadingTriple
}
val LocalCommunityPresentation = staticCompositionLocalOf { CommunityPresentation() }
