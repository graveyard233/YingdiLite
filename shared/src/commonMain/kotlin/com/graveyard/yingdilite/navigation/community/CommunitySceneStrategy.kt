package com.graveyard.yingdilite.navigation.community

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.graveyard.feature.community.navigation.CommunityPostRoute
import com.graveyard.feature.community.navigation.CommunityPresentation
import com.graveyard.feature.community.navigation.CommunityRoute
import com.graveyard.feature.community.navigation.LocalCommunityPresentation
import com.graveyard.yingdilite.navigation.APP_PRESENTATION_KEY
import com.graveyard.yingdilite.navigation.APP_ROUTE_KEY
import com.graveyard.yingdilite.navigation.APP_TOP_LEVEL_KEY
import com.graveyard.yingdilite.navigation.AdaptivePaneLayout
import com.graveyard.yingdilite.navigation.AppScenePresentation
import com.graveyard.yingdilite.navigation.PaneBounds

internal fun createCommunitySceneStrategy(
    width: Float,
    height: Float,
    navigationWidth: Float,
    barHeight: Float,
    direction: LayoutDirection,
    verticalHinges: List<PaneBounds>,
    horizontalHinges: List<PaneBounds>,
): CommunitySceneStrategy {
    fun calculate(reading: Boolean, includeList: Boolean = true) = calculateCommunityLayout(
        width = width,
        height = height - barHeight,
        reading = reading,
        navigationWidth = navigationWidth,
        verticalHinges = if (direction == LayoutDirection.Rtl && navigationWidth > 0f) {
            verticalHinges.map { it.copy(left = it.left + navigationWidth) }
        } else verticalHinges,
        horizontalHinges = horizontalHinges,
        includeList = includeList,
    )

    val feed = calculate(reading = false)
    val candidate = calculate(reading = true)
    val reading = if (candidate.showsNavigation) candidate else {
        calculateCommunitySingleLayout(width, height, verticalHinges, horizontalHinges)
    }
    val hostedCandidate = calculate(reading = true, includeList = false)
    val hostedReading = if (hostedCandidate.showsNavigation) hostedCandidate else {
        calculateCommunitySingleLayout(width, height, verticalHinges, horizontalHinges)
    }
    return CommunitySceneStrategy(feed, reading, hostedReading)
}

private const val COMMUNITY_READING_WORKSPACE_KEY = "community-reading-workspace"

internal data class CommunitySceneStrategy(
    val feedLayout: CommunityLayout,
    val readingLayout: CommunityLayout,
    val hostedReadingLayout: CommunityLayout,
) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? =
        createScene(entries)

    fun createScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        val last = entries.lastOrNull() ?: return null
        val route = last.metadata[APP_ROUTE_KEY]
        return if (last.metadata[APP_TOP_LEVEL_KEY] == CommunityRoute) {
            createCommunityScene(entries, route)
        } else {
            createHostedPostScene(entries, route)
        }
    }

    private fun createCommunityScene(entries: List<NavEntry<NavKey>>, route: Any?): Scene<NavKey>? {
        val last = entries.lastOrNull() ?: return null
        if (route == CommunityRoute) return CommunityScene(feedLayout, last, null, emptyList())
        if (route !is CommunityPostRoute) return null
        val listIndex = entries.indexOfLast { it.metadata[APP_ROUTE_KEY] == CommunityRoute }
        if (listIndex < 0) return null
        val segment = entries.subList(listIndex, entries.size)
        if (segment.any { it.metadata[APP_TOP_LEVEL_KEY] != CommunityRoute } ||
            segment.drop(1).any { it.metadata[APP_ROUTE_KEY] !is CommunityPostRoute }
        ) return null
        return CommunityScene(readingLayout, entries[listIndex], last, entries.dropLast(1))
    }

    private fun createHostedPostScene(entries: List<NavEntry<NavKey>>, route: Any?): Scene<NavKey>? {
        val last = entries.lastOrNull() ?: return null
        if (route !is CommunityPostRoute) return null
        val ownerTopLevel = last.metadata[APP_TOP_LEVEL_KEY] as? NavKey ?: return null
        return CommunityPostReadingScene(hostedReadingLayout, last, entries.dropLast(1), ownerTopLevel)
    }
}

private data class CommunityScene(
    val layout: CommunityLayout,
    val listEntry: NavEntry<NavKey>,
    val postEntry: NavEntry<NavKey>?,
    override val previousEntries: List<NavEntry<NavKey>>,
) : Scene<NavKey> {
    private val selectedPost = postEntry?.metadata?.get(APP_ROUTE_KEY) as? CommunityPostRoute
    override val key: Any = if (selectedPost == null) "community-feed"
    else selectedPost.instanceId.ifBlank { COMMUNITY_READING_WORKSPACE_KEY }
    override val entries = buildList {
        if (layout.list != null) add(listEntry)
        if (postEntry != null && layout.post != null) add(postEntry)
    }
    private val presentation = AppScenePresentation(
        showsApplicationNavigation = layout.showsNavigation,
        visibleEntryKeys = entries.mapNotNull { it.metadata[APP_ROUTE_KEY] as? NavKey }.toSet(),
        interactiveEntryKeys = entries.mapNotNull { it.metadata[APP_ROUTE_KEY] as? NavKey }.toSet(),
    )
    override val metadata = mapOf(
        APP_PRESENTATION_KEY to presentation,
        "com.graveyard.yingdilite.community.layoutMode" to layout.mode,
    )
    override val content: @Composable () -> Unit = {
        val communityPresentation = CommunityPresentation(
            layoutMode = layout.mode,
            selectedPostId = selectedPost?.postId,
            listVisible = layout.list != null,
            detailWidth = layout.detail?.width ?: 0f,
            commentsStart = (layout.comments?.left ?: 0f) - (layout.detail?.left ?: 0f),
        )
        CompositionLocalProvider(LocalCommunityPresentation provides communityPresentation) {
            val panes = buildList {
                layout.list?.let { add(listEntry to it) }
                if (postEntry != null) layout.post?.let { add(postEntry to it) }
            }
            AdaptivePaneLayout(panes = panes)
        }
    }
}

private data class CommunityPostReadingScene(
    val layout: CommunityLayout,
    val postEntry: NavEntry<NavKey>,
    override val previousEntries: List<NavEntry<NavKey>>,
    val ownerTopLevel: NavKey,
) : Scene<NavKey> {
    private val route = postEntry.metadata[APP_ROUTE_KEY] as CommunityPostRoute
    override val key: Any = route.instanceId.ifBlank { route.postId.toString() }
        .let { "hosted-community-post" to it }
    override val entries = listOf(postEntry)
    private val presentation = AppScenePresentation(
        showsApplicationNavigation = layout.showsNavigation,
        visibleEntryKeys = setOf(route),
        interactiveEntryKeys = setOf(route),
    )
    override val metadata = mapOf(
        APP_PRESENTATION_KEY to presentation,
        "com.graveyard.yingdilite.community.layoutMode" to layout.mode,
        APP_TOP_LEVEL_KEY to ownerTopLevel,
    )
    override val content: @Composable () -> Unit = {
        val communityPresentation = CommunityPresentation(
            layoutMode = layout.mode,
            selectedPostId = route.postId,
            listVisible = false,
            detailWidth = layout.detail?.width ?: 0f,
            commentsStart = (layout.comments?.left ?: 0f) - (layout.detail?.left ?: 0f),
        )
        CompositionLocalProvider(LocalCommunityPresentation provides communityPresentation) {
            AdaptivePaneLayout(listOfNotNull(layout.post?.let { postEntry to it }))
        }
    }
}
