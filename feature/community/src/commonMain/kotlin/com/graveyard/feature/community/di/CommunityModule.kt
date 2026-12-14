package com.graveyard.feature.community.di

import com.graveyard.feature.community.viewmodel.CommunityViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostDetailViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val communityModule = module {
    viewModelOf(::CommunityViewModel)
    viewModel { parameters ->
        CommunityPostDetailViewModel(get(), get(), get(), parameters[0], get())
    }
}
