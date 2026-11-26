package com.graveyard.feature.cards.ui.deckDetail.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.graveyard.core.model.card.DeckDetail
import com.graveyard.core.model.card.DeckGame
import com.graveyard.core.model.card.HearthstoneDeckDetail
import com.graveyard.feature.cards.viewmodel.DeckDetailUiState

@Composable
internal fun DeckDetailScreen(
    game: DeckGame,
    deckId: Long,
    uiState: DeckDetailUiState,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Button(onClick = onBack) {
            Text("返回")
        }
        when (uiState) {
            DeckDetailUiState.Loading -> CircularProgressIndicator()
            is DeckDetailUiState.Content -> DeckGameContent(game, uiState.detail, deckId)
            DeckDetailUiState.Error -> Text("卡组加载失败")
        }
    }
}

@Composable
private fun DeckGameContent(game: DeckGame, detail: DeckDetail, deckId: Long) {
    when (game) {
        DeckGame.Hearthstone -> HearthstoneDeckContent(detail as HearthstoneDeckDetail, deckId)
    }
}

@Composable
private fun HearthstoneDeckContent(detail: HearthstoneDeckDetail, deckId: Long) {
    Text(
        text = detail.name.ifBlank { "卡组 $deckId" },
        style = MaterialTheme.typography.titleLarge,
    )
}
