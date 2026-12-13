package com.graveyard.yingdilite.navigation.community

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation3.runtime.NavKey
import com.graveyard.core.designsystem.navigation.Navigator
import com.graveyard.core.model.news.TagInfo
import com.graveyard.feature.community.navigation.CommunityPostRoute
import com.graveyard.feature.community.navigation.CommunityRoute
import com.graveyard.feature.community.navigation.LocalCommunityPresentation
import com.graveyard.feature.community.ui.CommunityPostDetailRouteScreen
import com.graveyard.feature.community.ui.CommunityRouteScreen
import com.graveyard.yingdilite.navigation.cards.openDeck
import com.graveyard.yingdilite.navigation.openImages

@Composable
internal fun CommunityAppNavEntry(
    key: NavKey,
    categories: List<TagInfo>,
    selectedTagId: Int,
    onSelectTag: (Int) -> Unit,
    interactive: Boolean,
    canInteractNow: () -> Boolean,
    navigator: Navigator,
) {
    when (key) {
        CommunityRoute -> CommunityRouteScreen(
            categories = categories,
            selectedTagId = selectedTagId,
            onSelectTag = onSelectTag,
            interactive = interactive,
            onImageClick = { urls, index ->
                if (interactive && canInteractNow()) navigator.openImages(urls, index, source = key)
            },
            onDeckClick = { game, deckId ->
                if (interactive && canInteractNow()) navigator.openDeck(game, deckId, source = key)
            },
            onPostClick = { post ->
                if (interactive && canInteractNow()) {
                    navigator.selectCommunityPost(post.id, post.title, post.rawType)
                }
            },
            onTopPostClick = { post ->
                if (interactive && canInteractNow()) {
                    navigator.selectCommunityPost(post.id, post.title, post.rawType)
                }
            },
        )
        is CommunityPostRoute -> CompositionLocalProvider(
            LocalCommunityPresentation provides LocalCommunityPresentation.current.copy(interactive = interactive),
        ) {
            CommunityPostDetailRouteScreen(
                postId = key.postId,
                title = key.title,
                rawType = key.rawType,
                interactive = interactive,
                onBack = { if (interactive && navigator.state.currentKey == key) navigator.goBack() },
            )
        }
        else -> error("Unsupported community route: $key")
    }
}
