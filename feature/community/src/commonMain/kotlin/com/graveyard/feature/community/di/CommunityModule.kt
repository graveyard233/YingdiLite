package com.graveyard.feature.community.di

import com.graveyard.feature.community.viewmodel.CommunityViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityCommentVotes
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostContentViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostDetailViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostInteractions
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostRepliesViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.koin.dsl.onClose

val communityModule = module {
    single { CommunityPostInteractions(get(), get()) } onClose { it?.close() }
    single { CommunityCommentVotes(get(), get()) } onClose { it?.close() }
    viewModelOf(::CommunityViewModel)
    viewModel { parameters ->
        CommunityPostContentViewModel(get(), get(), parameters[0])
    }
    viewModel { parameters ->
        CommunityPostDetailViewModel(get(), get(), parameters[0], get(), parameters[1], parameters[2])
    }
    viewModel { parameters ->
        CommunityPostRepliesViewModel(get(), get(), parameters[0], get(), parameters[1], parameters[2])
    }
}
