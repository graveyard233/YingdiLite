package com.graveyard.yingdilite.navigation.community

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation3.runtime.NavKey
import androidx.compose.ui.Modifier
import androidx.compose.runtime.DisposableEffect
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.designsystem.navigation.Navigator
import com.graveyard.core.designsystem.navigation.auth.AuthContinuation
import com.graveyard.core.designsystem.navigation.auth.AuthResult
import com.graveyard.core.model.card.Game
import com.graveyard.core.designsystem.component.ReplyTarget
import com.graveyard.core.model.news.TagInfo
import com.graveyard.feature.community.navigation.CommunityPostRepliesRoute
import com.graveyard.feature.community.navigation.CommunityPostRoute
import com.graveyard.feature.community.navigation.CommunityRoute
import com.graveyard.feature.community.navigation.LocalCommunityPresentation
import com.graveyard.feature.community.ui.CommunityRouteScreen
import com.graveyard.feature.community.ui.postDetail.screen.CommunityPostDetailRouteScreen
import com.graveyard.feature.community.ui.postDetail.screen.CommunityPostRepliesRouteScreen
import com.graveyard.yingdilite.navigation.cards.openCard
import com.graveyard.yingdilite.navigation.cards.openDeck
import com.graveyard.yingdilite.navigation.commentActionsHost
import com.graveyard.yingdilite.navigation.rememberCommunityCommentEditorBinding
import com.graveyard.yingdilite.navigation.news.openArticleFromCurrentStack
import com.graveyard.yingdilite.navigation.openImages

@Composable
internal fun CommunityAppNavEntry(
    key: NavKey,
    ownerTabKey: NavKey,
    categories: List<TagInfo>,
    selectedTagId: Int,
    onSelectTag: (Int) -> Unit,
    interactive: Boolean,
    canInteractNow: () -> Boolean,
    navigator: Navigator,
    authState: AuthState,
    authResult: AuthResult?,
    onTakeAuthResult: (AuthResult) -> AuthResult?,
    onRequireLogin: (AuthContinuation, String) -> Unit,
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
            fun active() = interactive && canInteractNow() && navigator.isCurrentOrParentPost(key)
            fun openImages(urls: List<String>, index: Int) {
                if (active()) navigator.openImages(urls, index, source = key)
            }
            fun openDeck(game: Game, id: Long) {
                if (active()) navigator.openDeck(game, id, source = key)
            }
            val editor = rememberCommunityCommentEditorBinding(
                postId = key.postId,
                interactive = interactive && !LocalCommunityPresentation.current.repliesVisible,
                authState = authState,
                authResult = authResult,
                onTakeAuthResult = { if (active()) onTakeAuthResult(it) else null },
                onRequireLogin = { action, message -> if (active()) onRequireLogin(action, message) },
                canInteractNow = ::active,
            )
            DisposableEffect(editor) { onDispose { editor.clearDrafts() } }
            CommunityPostDetailRouteScreen(
                actionsHost = commentActionsHost,
                postId = key.postId,
                title = key.title,
                rawType = key.rawType,
                interactive = interactive,
                authState = authState,
                authResult = authResult,
                onTakeAuthResult = { if (active()) onTakeAuthResult(it) else null },
                onRequireLogin = { action, message -> if (active()) onRequireLogin(action, message) },
                canInteractNow = ::active,
                onBack = { if (active()) navigator.goBack() },
                onImageClick = ::openImages,
                onViewReplies = { commentId ->
                    if (active()) navigator.openCommunityPostReplies(key, commentId)
                },
                onOpenEditor = editor.open,
                editorContent = editor.content.takeIf { editor.isVisible },
                onDeckClick = ::openDeck,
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
            editor.feedbackHost()
        }
        is CommunityPostRepliesRoute -> {
            fun active() = interactive && canInteractNow() && navigator.state.currentKey == key
            val editor = rememberCommunityCommentEditorBinding(
                postId = key.post.postId,
                interactive = interactive,
                authState = authState,
                authResult = authResult,
                onTakeAuthResult = { if (active()) onTakeAuthResult(it) else null },
                onRequireLogin = { action, message -> if (active()) onRequireLogin(action, message) },
                canInteractNow = ::active,
            )
            CommunityPostRepliesRouteScreen(
                actionsHost = commentActionsHost,
                postId = key.post.postId,
                parentOwner = navigator.state.rememberEntryViewModelStoreOwner(ownerTabKey, key.post.contentKey()),
                commentId = key.commentId,
                interactive = interactive,
                authState = authState,
                authResult = authResult,
                onTakeAuthResult = { if (active()) onTakeAuthResult(it) else null },
                onRequireLogin = { action, message -> if (active()) onRequireLogin(action, message) },
                canInteractNow = ::active,
                onBack = { if (active()) navigator.goBack() },
                onImageClick = { urls, index ->
                    if (active()) navigator.openImages(urls, index, source = key)
                },
                onOpenEditor = editor.open,
                editorContent = editor.content.takeIf { editor.isVisible },
            )
            editor.feedbackHost()
        }
        else -> error("Unsupported community route: $key")
    }
}
