package com.graveyard.feature.community.di

import com.graveyard.feature.community.viewmodel.CommunityViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostContentViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostDetailViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostRepliesViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val communityModule = module {
    viewModelOf(::CommunityViewModel)
    viewModel { parameters ->
        CommunityPostContentViewModel(get(), parameters[0])
    }
    viewModel { parameters ->
        CommunityPostDetailViewModel(get(), get(), parameters[0], get(), parameters[1])
    }
    viewModel { parameters ->
        CommunityPostRepliesViewModel(get(), get(), parameters[0], get(), parameters[1])
    }
}
