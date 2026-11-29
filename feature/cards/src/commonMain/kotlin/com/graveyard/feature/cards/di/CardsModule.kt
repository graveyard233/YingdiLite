package com.graveyard.feature.cards.di

import com.graveyard.feature.cards.viewmodel.CardDetailViewModel
import com.graveyard.feature.cards.viewmodel.DeckDetailViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val cardsModule = module {
    viewModel { parameters ->
        DeckDetailViewModel(
            game = parameters[0],
            deckId = parameters[1],
            repository = get(),
        )
    }
    viewModel { parameters ->
        CardDetailViewModel(
            game = parameters[0],
            routeCardId = parameters[1],
            repository = get(),
        )
    }
}
