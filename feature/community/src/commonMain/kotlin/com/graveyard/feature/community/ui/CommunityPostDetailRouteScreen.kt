package com.graveyard.feature.community.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.layout.Layout
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Constraints
import com.graveyard.feature.community.navigation.CommunityPresentation
import com.graveyard.feature.community.navigation.LocalCommunityPresentation

@Composable
fun CommunityPostDetailRouteScreen(
    postId: Long,
    title: String,
    rawType: Int,
    interactive: Boolean,
    onBack: () -> Unit,
) {
    val presentation = LocalCommunityPresentation.current.copy(interactive = interactive)
    CommunityPostDetailPlaceholder(
        postId = postId,
        title = title,
        rawType = rawType,
        presentation = presentation,
        onBack = onBack,
    )
}

@Composable
@Suppress("UNUSED_PARAMETER")
private fun CommunityPostDetailPlaceholder(
    postId: Long,
    title: String,
    rawType: Int,
    presentation: CommunityPresentation,
    onBack: () -> Unit,
) {
    // TODO: Render the selected post in the left pane and its comments in the right pane.
    // TODO: Add the narrow-screen post/comments pager and its back behavior.
    // Navigation arguments and adaptive pane bounds are wired so rendering can be added here.
    if (!presentation.panesSideBySide) {
        Box(Modifier.fillMaxSize())
        return
    }

    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            Box(Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize())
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
