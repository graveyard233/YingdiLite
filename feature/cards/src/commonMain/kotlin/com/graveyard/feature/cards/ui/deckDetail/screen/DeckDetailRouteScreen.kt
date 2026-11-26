package com.graveyard.feature.cards.ui.deckDetail.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.graveyard.feature.cards.navigation.DeckDetailRoute
import com.graveyard.feature.cards.viewmodel.DeckDetailViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun DeckDetailRouteScreen(
    route: DeckDetailRoute,
    onBack: () -> Unit,
) {
    val viewModel = koinViewModel<DeckDetailViewModel> {
        parametersOf(route.game, route.deckId)
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DeckDetailScreen(
        game = route.game,
        deckId = route.deckId,
        uiState = uiState,
        onBack = onBack,
    )
}
