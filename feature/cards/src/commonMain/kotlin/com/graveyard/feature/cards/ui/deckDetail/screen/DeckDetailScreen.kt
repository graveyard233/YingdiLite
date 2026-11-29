package com.graveyard.feature.cards.ui.deckDetail.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.designsystem.platform.plainTextClipEntry
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.card.HearthstoneDeckDetail
import com.graveyard.feature.cards.ui.deckDetail.component.DeckActions
import com.graveyard.feature.cards.ui.deckDetail.component.HearthstoneDeckContent
import com.graveyard.feature.cards.ui.deckDetail.rememberDeckShareLauncher
import com.graveyard.feature.cards.viewmodel.DeckDetailUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.cards.generated.resources.Res
import yingdilite.feature.cards.generated.resources.cards_back
import yingdilite.feature.cards.generated.resources.cards_deck_code_copied
import yingdilite.feature.cards.generated.resources.cards_deck_copy_failed
import yingdilite.feature.cards.generated.resources.cards_deck_detail_title
import yingdilite.feature.cards.generated.resources.cards_deck_link_copied
import yingdilite.feature.cards.generated.resources.cards_deck_load_failed
import yingdilite.feature.cards.generated.resources.cards_deck_loading
import yingdilite.feature.cards.generated.resources.cards_deck_share
import yingdilite.feature.cards.generated.resources.cards_deck_share_title
import yingdilite.feature.cards.generated.resources.cards_retry

@Composable
internal fun DeckDetailScreen(
    uiState: DeckDetailUiState,
    interactive: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenCard: (Game, String) -> Unit,
) {
    when (uiState) {
        DeckDetailUiState.Loading -> DeckDetailScaffold(interactive, onBack) { modifier ->
            val loading = stringResource(Res.string.cards_deck_loading)
            Box(modifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.semantics { contentDescription = loading })
            }
        }
        DeckDetailUiState.Error -> DeckDetailScaffold(interactive, onBack) { modifier ->
            Box(modifier, contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(Res.string.cards_deck_load_failed))
                    TextButton(onClick = onRetry, enabled = interactive) {
                        Text(stringResource(Res.string.cards_retry))
                    }
                }
            }
        }
        is DeckDetailUiState.Content -> when (val detail = uiState.detail) {
            is HearthstoneDeckDetail -> HearthstoneDeckDetailPage(detail, interactive, onBack, onOpenCard)
        }
    }
}

@Composable
private fun HearthstoneDeckDetailPage(
    detail: HearthstoneDeckDetail,
    interactive: Boolean,
    onBack: () -> Unit,
    onOpenCard: (Game, String) -> Unit,
) {
    val clipboard = LocalClipboard.current
    val share = rememberDeckShareLauncher()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copyFailed = stringResource(Res.string.cards_deck_copy_failed)
    val codeCopied = stringResource(Res.string.cards_deck_code_copied)
    val linkCopied = stringResource(Res.string.cards_deck_link_copied)
    val shareTitle = stringResource(Res.string.cards_deck_share_title)

    fun copy(text: String, successMessage: String) {
        scope.launch {
            val message = try {
                clipboard.setClipEntry(plainTextClipEntry(text))
                successMessage
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                copyFailed
            }
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }

    DeckDetailScaffold(
        interactive = interactive,
        onBack = onBack,
        actions = {
            IconButton(
                enabled = interactive,
                onClick = {
                    val link = "https://www.iyingdi.com/web/tools/hearthstone/userdecks/deckdetail/${detail.id}"
                    if (!share(detail.name.ifBlank { shareTitle }, link)) {
                        copy(link, linkCopied)
                    }
                },
            ) {
                ShareIcon()
            }
        },
        bottomBar = {
            DeckActions(detail, interactive) {
                detail.code?.let { copy(it, codeCopied) }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { modifier ->
        HearthstoneDeckContent(
            detail = detail,
            interactive = interactive,
            onCardClick = { entry ->
                onOpenCard(Game.Hearthstone, entry.card.id.toString())
            },
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeckDetailScaffold(
    interactive: Boolean,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.cards_deck_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = interactive) {
                        Icon(AppIcon.ArrowBack.imageVector, contentDescription = stringResource(Res.string.cards_back))
                    }
                },
                actions = actions,
                windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top),
            )
        },
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
    ) { insets ->
        content(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets))
    }
}

@Composable
private fun ShareIcon() {
    val color = LocalContentColor.current
    val shareLabel = stringResource(Res.string.cards_deck_share)
    Canvas(Modifier.size(24.dp).semantics { contentDescription = shareLabel }) {
        val unit = size.minDimension / 24f
        val left = Offset(5f, 12f) * unit
        val top = Offset(19f, 5f) * unit
        val bottom = Offset(19f, 19f) * unit
        val stroke = 1.8f * unit
        drawLine(color, left, top, stroke)
        drawLine(color, left, bottom, stroke)
        drawCircle(color, 3f * unit, left)
        drawCircle(color, 3f * unit, top)
        drawCircle(color, 3f * unit, bottom)
    }
}
