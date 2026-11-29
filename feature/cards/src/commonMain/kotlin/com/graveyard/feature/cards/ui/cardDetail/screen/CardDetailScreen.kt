package com.graveyard.feature.cards.ui.cardDetail.screen

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.designsystem.platform.plainTextClipEntry
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.card.HearthstoneCard
import com.graveyard.feature.cards.ui.cardDetail.component.HearthstoneCardContent
import com.graveyard.feature.cards.viewmodel.CardDetailUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.cards.generated.resources.Res
import yingdilite.feature.cards.generated.resources.cards_back
import yingdilite.feature.cards.generated.resources.cards_card_detail_copied
import yingdilite.feature.cards.generated.resources.cards_card_detail_invalid
import yingdilite.feature.cards.generated.resources.cards_card_detail_load_failed
import yingdilite.feature.cards.generated.resources.cards_card_detail_loading
import yingdilite.feature.cards.generated.resources.cards_card_detail_title
import yingdilite.feature.cards.generated.resources.cards_deck_copy_failed
import yingdilite.feature.cards.generated.resources.cards_retry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CardDetailScreen(
    uiState: CardDetailUiState,
    darkTheme: Boolean,
    interactive: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenRelatedCard: (Game, String) -> Unit,
) {
    val clipboard = LocalClipboard.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copied = stringResource(Res.string.cards_card_detail_copied)
    val copyFailed = stringResource(Res.string.cards_deck_copy_failed)
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.cards_card_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = interactive) {
                        Icon(AppIcon.ArrowBack.imageVector, contentDescription = stringResource(Res.string.cards_back))
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
            )
        },
    ) { insets ->
        val modifier = Modifier.fillMaxSize().padding(insets)
        when (uiState) {
            CardDetailUiState.Idle, CardDetailUiState.Loading -> {
                val loading = stringResource(Res.string.cards_card_detail_loading)
                Box(modifier, contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.semantics { contentDescription = loading })
                }
            }
            is CardDetailUiState.Error -> Box(modifier, contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val message = if (uiState.canRetry) Res.string.cards_card_detail_load_failed
                    else Res.string.cards_card_detail_invalid
                    Text(stringResource(message))
                    if (uiState.canRetry) {
                        TextButton(onClick = onRetry, enabled = interactive) {
                            Text(stringResource(Res.string.cards_retry))
                        }
                    }
                }
            }
            is CardDetailUiState.Content -> when (val detail = uiState.detail) {
                is HearthstoneCard -> HearthstoneCardContent(
                    card = detail,
                    darkTheme = darkTheme,
                    interactive = interactive,
                    scrollState = rememberLazyGridState(),
                    onCopyName = { name ->
                        scope.launch {
                            val message = try {
                                clipboard.setClipEntry(plainTextClipEntry(name))
                                copied
                            } catch (exception: CancellationException) {
                                throw exception
                            } catch (_: Exception) {
                                copyFailed
                            }
                            snackbar.currentSnackbarData?.dismiss()
                            snackbar.showSnackbar(message)
                        }
                    },
                    onOpenRelatedCard = onOpenRelatedCard,
                    modifier = modifier,
                )
            }
        }
    }
}
