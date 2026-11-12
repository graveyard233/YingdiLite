package com.graveyard.feature.news.ui.articleDetail.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.graveyard.feature.news.ui.newsList.component.newsErrorMessage
import com.graveyard.feature.news.viewmodel.HearthstoneCardDialogState
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.article_card_loading
import yingdilite.feature.news.generated.resources.article_card_title
import yingdilite.feature.news.generated.resources.news_retry

@Composable
internal fun HearthstoneCardDialog(
    state: HearthstoneCardDialogState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
) {
    val card = state.card
    val name = card?.name?.takeIf { it.isNotBlank() } ?: state.cardName
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(name.ifBlank { stringResource(Res.string.article_card_title) }) },
        text = {
            key(state.cardId) {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val preferredImage = card?.imageUrl ?: state.imageUrl
                    var imageFailed by remember(preferredImage) { mutableStateOf(false) }
                    val imageUrl = if (imageFailed) state.imageUrl?.takeUnless { it == preferredImage } else preferredImage
                    if (imageUrl != null) {
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(320.dp),
                            onError = { imageFailed = true },
                        )
                    }
                    when {
                        state.isLoading -> Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(Modifier.size(24.dp))
                            Text(stringResource(Res.string.article_card_loading))
                        }
                        state.error != null -> Text(
                            text = state.error.newsErrorMessage(),
                            color = MaterialTheme.colorScheme.error,
                        )
                        card != null -> {
                            if (card.rule.isNotBlank()) {
                                Text(
                                    text = card.rule,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            if (state.error != null) {
                TextButton(onClick = onRetry) { Text(stringResource(Res.string.news_retry)) }
            }
        },
    )
}
