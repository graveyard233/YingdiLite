package com.graveyard.feature.cards.ui.cardDetail.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.graveyard.core.model.card.Game
import com.graveyard.feature.cards.navigation.CardDetailRoute
import com.graveyard.feature.cards.viewmodel.CardDetailViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun CardDetailRouteScreen(
    route: CardDetailRoute,
    darkTheme: Boolean,
    interactive: Boolean,
    onBack: () -> Unit,
    onOpenRelatedCard: (Game, String) -> Unit,
) {
    val viewModel = koinViewModel<CardDetailViewModel> { parametersOf(route.game, route.cardId) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel, interactive) {
        if (interactive) viewModel.loadIfNeeded()
    }
    CardDetailScreen(
        uiState = uiState,
        darkTheme = darkTheme,
        interactive = interactive,
        onBack = onBack,
        onRetry = viewModel::retry,
        onOpenRelatedCard = onOpenRelatedCard,
    )
}
