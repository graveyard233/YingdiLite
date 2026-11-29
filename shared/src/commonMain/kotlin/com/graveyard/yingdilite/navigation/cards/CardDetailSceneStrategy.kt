package com.graveyard.yingdilite.navigation.cards

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.graveyard.feature.cards.navigation.CardDetailRoute
import com.graveyard.yingdilite.navigation.APP_PRESENTATION_KEY
import com.graveyard.yingdilite.navigation.APP_ROUTE_KEY
import com.graveyard.yingdilite.navigation.AdaptivePaneLayout
import com.graveyard.yingdilite.navigation.AppScenePresentation
import com.graveyard.yingdilite.navigation.PaneBounds
import com.graveyard.yingdilite.navigation.availablePaneIntervals

internal class CardDetailSceneStrategy(
    width: Float,
    height: Float,
    verticalHinges: List<PaneBounds>,
    horizontalHinges: List<PaneBounds>,
) : SceneStrategy<NavKey> {
    private val bounds = run {
        val column = availablePaneIntervals(width, verticalHinges.map { it.left to it.right })
            .maxByOrNull { it.second - it.first } ?: (0f to 0f)
        val band = availablePaneIntervals(height, horizontalHinges.map { it.top to it.bottom })
            .maxByOrNull { it.second - it.first } ?: (0f to 0f)
        PaneBounds(column.first, band.first, column.second - column.first, band.second - band.first)
    }

    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? =
        createScene(entries)

    fun createScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        val entry = entries.lastOrNull() ?: return null
        val route = entry.metadata[APP_ROUTE_KEY] as? CardDetailRoute ?: return null
        return CardDetailScene(entry, route, entries.dropLast(1), bounds)
    }
}

private data class CardDetailScene(
    val entry: NavEntry<NavKey>,
    val route: CardDetailRoute,
    override val previousEntries: List<NavEntry<NavKey>>,
    val bounds: PaneBounds,
) : Scene<NavKey> {
    override val key: Any = entry.contentKey
    override val entries = listOf(entry)
    override val metadata = mapOf(
        APP_PRESENTATION_KEY to AppScenePresentation(
            showsApplicationNavigation = false,
            visibleEntryKeys = setOf(route),
        ),
    )
    override val content: @Composable () -> Unit = {
        AdaptivePaneLayout(panes = listOf(entry to bounds))
    }
}
