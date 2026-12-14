package com.graveyard.yingdilite.navigation.community

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation3.runtime.NavKey
import com.graveyard.core.designsystem.navigation.Navigator
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.news.TagInfo
import com.graveyard.feature.community.navigation.CommunityPostRoute
import com.graveyard.feature.community.navigation.CommunityRoute
import com.graveyard.feature.community.navigation.LocalCommunityPresentation
import com.graveyard.feature.community.ui.CommunityRouteScreen
import com.graveyard.feature.community.ui.postDetail.screen.CommunityPostDetailRouteScreen
import com.graveyard.feature.news.ui.articleDetail.NewsRichContent
import com.graveyard.feature.news.ui.articleDetail.component.ReadOnlyArticleCommentItem
import com.graveyard.yingdilite.navigation.cards.openCard
import com.graveyard.yingdilite.navigation.cards.openDeck
import com.graveyard.yingdilite.navigation.news.openArticleFromCurrentStack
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
            // 旧窗格在转场中可能仍收到 WebView 消息，跳转前再确认当前条目。
            fun active() = interactive && canInteractNow() && navigator.state.currentKey == key
            fun openImages(urls: List<String>, index: Int) {
                if (active()) navigator.openImages(urls, index, source = key)
            }
            fun openDeck(game: Game, id: Long) {
                if (active()) navigator.openDeck(game, id, source = key)
            }
            CommunityPostDetailRouteScreen(
                postId = key.postId,
                title = key.title,
                rawType = key.rawType,
                interactive = interactive,
                onBack = { if (active()) navigator.goBack() },
                onImageClick = ::openImages,
                onDeckClick = ::openDeck,
                commentItem = { ReadOnlyArticleCommentItem(it, ::openImages) },
                richContent = { post, html, reading, visible, copy ->
                    NewsRichContent(
                        contentKey = "community:${post.id}",
                        html = html,
                        baseUrl = post.originalUrl,
                        newsAuthor = post.author,
                        readingState = reading,
                        contentVisible = visible,
                        onImageClick = ::openImages,
                        onCopyCode = { if (active()) copy(it) },
                        onDeckLinkClick = { type, game, id ->
                            if (type.equals("old", true) && game.equals("hearthstone", true)) {
                                id?.toLongOrNull()?.let { openDeck(Game.Hearthstone, it) }
                            }
                        },
                        onCardOpen = { id, title ->
                            if (active()) navigator.openArticleFromCurrentStack(id, title)
                        },
                        onCommunityPostOpen = { id, title ->
                            if (active() && id.toLongOrNull() != key.postId) {
                                navigator.openCommunityPostFromCurrentStack(id, title)
                            }
                        },
                        onScanningCardOpen = { card ->
                            if (active() && card.game == "hearthstone") {
                                navigator.openCard(Game.Hearthstone, card.cardId, source = key)
                            }
                        },
                    )
                },
            )
        }
        else -> error("Unsupported community route: $key")
    }
}
