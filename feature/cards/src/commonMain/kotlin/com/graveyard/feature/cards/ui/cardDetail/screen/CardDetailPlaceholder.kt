package com.graveyard.feature.cards.ui.cardDetail.screen

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.graveyard.core.designsystem.icons.AppIcon
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.cards.generated.resources.Res
import yingdilite.feature.cards.generated.resources.cards_back
import yingdilite.feature.cards.generated.resources.cards_card_detail_title

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailPlaceholder(interactive: Boolean, onBack: () -> Unit) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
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
    ) {}
}
