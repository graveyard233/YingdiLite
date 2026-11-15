package com.graveyard.feature.mine.ui.localBlocklist.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.graveyard.feature.mine.viewmodel.LocalBlocklistUiEvent
import com.graveyard.feature.mine.viewmodel.LocalBlocklistViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import yingdilite.feature.mine.generated.resources.Res
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_unblock_failed
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_unblock_succeeded

@Composable
fun LocalBlocklistRouteScreen(
    interactive: Boolean,
    onBack: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    viewModel: LocalBlocklistViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val succeededMessage = stringResource(Res.string.mine_local_blocklist_unblock_succeeded)
    val failedMessage = stringResource(Res.string.mine_local_blocklist_unblock_failed)
    val showMessage by rememberUpdatedState(onShowMessage)

    LaunchedEffect(viewModel, succeededMessage, failedMessage) {
        viewModel.events.collect { event ->
            showMessage(
                when (event) {
                    LocalBlocklistUiEvent.UnblockSucceeded -> succeededMessage
                    LocalBlocklistUiEvent.UnblockFailed -> failedMessage
                },
            )
        }
    }

    LocalBlocklistScreen(
        uiState = uiState,
        interactive = interactive,
        onBack = onBack,
        onRetry = { if (interactive) viewModel.retry() },
        onUnblock = { if (interactive) viewModel.unblockUser(it) },
    )
}
