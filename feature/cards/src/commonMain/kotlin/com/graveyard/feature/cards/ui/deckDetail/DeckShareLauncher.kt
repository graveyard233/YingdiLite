package com.graveyard.feature.cards.ui.deckDetail

import androidx.compose.runtime.Composable

@Composable
internal expect fun rememberDeckShareLauncher(): (title: String, url: String) -> Boolean
