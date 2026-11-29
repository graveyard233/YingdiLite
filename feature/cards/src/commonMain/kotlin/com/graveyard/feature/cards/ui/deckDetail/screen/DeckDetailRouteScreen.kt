package com.graveyard.feature.cards.ui.deckDetail.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.graveyard.core.model.card.Game
import com.graveyard.feature.cards.navigation.DeckDetailRoute
import com.graveyard.feature.cards.viewmodel.DeckDetailViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun DeckDetailRouteScreen(
    route: DeckDetailRoute,
    interactive: Boolean,
    onBack: () -> Unit,
    onOpenCard: (Game, String) -> Unit,
) {
    val viewModel = koinViewModel<DeckDetailViewModel> {
        parametersOf(route.game, route.deckId)
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DeckDetailScreen(
        uiState = uiState,
        interactive = interactive,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenCard = onOpenCard,
    )
}
