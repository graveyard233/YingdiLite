package com.graveyard.yingdilite.navigation.community

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.graveyard.feature.community.navigation.CommunityLayoutMode
import com.graveyard.feature.community.navigation.CommunityPostRepliesRoute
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

private const val COMMUNITY_LAYOUT_MODE_KEY = "com.graveyard.yingdilite.community.layoutMode"

internal fun isCommunityRepliesPaneChange(initial: Scene<NavKey>, target: Scene<NavKey>): Boolean {
    fun Scene<NavKey>.isWide() = when (metadata[COMMUNITY_LAYOUT_MODE_KEY]) {
        CommunityLayoutMode.ReadingDual, CommunityLayoutMode.ReadingTriple -> true
        else -> false
    }
    val from = initial.entries.lastOrNull()?.metadata?.get(APP_ROUTE_KEY)
    val to = target.entries.lastOrNull()?.metadata?.get(APP_ROUTE_KEY)
    // 同一回复页在单栏与并排之间切换时，场景标识会改变，但无需整页滑动。
    if (from is CommunityPostRepliesRoute && from == to) return true
    if (!initial.isWide() || !target.isWide()) return false
    return (from is CommunityPostRepliesRoute && from.post == to) ||
        (to is CommunityPostRepliesRoute && to.post == from)
}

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
        val owner = last.metadata[APP_TOP_LEVEL_KEY] as? NavKey ?: return null
        if (route == CommunityRoute && owner == CommunityRoute) {
            return CommunityScene(feedLayout, owner, last, null, null, emptyList())
        }
        val post = when (route) {
            is CommunityPostRoute -> last
            is CommunityPostRepliesRoute -> entries.getOrNull(entries.lastIndex - 1)?.takeIf {
                it.metadata[APP_TOP_LEVEL_KEY] == owner && it.metadata[APP_ROUTE_KEY] == route.post
            } ?: return null
            else -> return null
        }
        // 只有连续的社区阅读栈可以带上列表。从新闻、历史或其他流程进入时沿用来源 Tab。
        val list = entries.firstOrNull()?.takeIf {
            owner == CommunityRoute && it.metadata[APP_ROUTE_KEY] == CommunityRoute &&
                entries.drop(1).all { entry ->
                    val key = entry.metadata[APP_ROUTE_KEY]
                    entry.metadata[APP_TOP_LEVEL_KEY] == owner &&
                        (key is CommunityPostRoute || key is CommunityPostRepliesRoute)
                }
        }
        return CommunityScene(
            layout = if (list != null) readingLayout else hostedReadingLayout,
            owner = owner,
            listEntry = list,
            postEntry = post,
            repliesEntry = last.takeIf { route is CommunityPostRepliesRoute },
            previousEntries = entries.dropLast(1),
        )
    }
}

private data class CommunityScene(
    val layout: CommunityLayout,
    val owner: NavKey,
    val listEntry: NavEntry<NavKey>?,
    val postEntry: NavEntry<NavKey>?,
    val repliesEntry: NavEntry<NavKey>?,
    override val previousEntries: List<NavEntry<NavKey>>,
) : Scene<NavKey> {
    private val selectedPost = postEntry?.metadata?.get(APP_ROUTE_KEY) as? CommunityPostRoute

    // 并排时让正文留在原来的 Scene，避免切换右栏时重新挂载 WebView。
    override val key: Any = when {
        repliesEntry != null && layout.comments == null -> repliesEntry.contentKey
        selectedPost == null -> "community-feed"
        listEntry == null -> "hosted-community-post" to selectedPost.instanceId.ifBlank { selectedPost.postId.toString() }
        else -> selectedPost.instanceId.ifBlank { COMMUNITY_READING_WORKSPACE_KEY }
    }

    // 普通阅读由帖子内部拆分正文与评论。打开回复后仅给父帖分配正文宽度，单栏只绘制回复。
    private val panes = buildList<Pair<NavEntry<NavKey>, PaneBounds>> {
        if (listEntry != null) layout.list?.let { add(listEntry to it) }
        if (postEntry != null) {
            if (repliesEntry == null) {
                layout.post?.let { add(postEntry to it) }
            } else {
                if (layout.comments != null) layout.detail?.let { add(postEntry to it) }
                (layout.comments ?: layout.detail)?.let { add(repliesEntry to it) }
            }
        }
    }
    override val entries = panes.map { it.first }
    private val presentation = AppScenePresentation(
        showsApplicationNavigation = layout.showsNavigation,
        visibleEntryKeys = entries.mapNotNull { it.metadata[APP_ROUTE_KEY] as? NavKey }.toSet(),
    )
    override val metadata = mapOf(
        APP_PRESENTATION_KEY to presentation,
        COMMUNITY_LAYOUT_MODE_KEY to layout.mode,
        APP_TOP_LEVEL_KEY to owner,
    )
    override val content: @Composable () -> Unit = {
        val communityPresentation = CommunityPresentation(
            layoutMode = layout.mode,
            selectedPostId = selectedPost?.postId,
            listVisible = layout.list != null,
            repliesVisible = repliesEntry != null,
            detailWidth = layout.detail?.width ?: 0f,
            commentsStart = (layout.comments?.left ?: 0f) - (layout.detail?.left ?: 0f),
        )
        CompositionLocalProvider(LocalCommunityPresentation provides communityPresentation) {
            AdaptivePaneLayout(panes = panes)
        }
    }
}
