package com.graveyard.feature.community.di

import com.graveyard.core.data.post.PostKind
import com.graveyard.feature.community.viewmodel.CommunityViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostContentViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostDetailViewModel
import com.graveyard.feature.community.viewmodel.postDetail.CommunityPostRepliesViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val communityModule = module {
    viewModel { CommunityViewModel(get(), get(PostKind.Community.qualifier), get()) }
    viewModel { parameters ->
        CommunityPostContentViewModel(get(), get(PostKind.Community.qualifier), get(), parameters[0])
    }
    viewModel { parameters ->
        CommunityPostDetailViewModel(get(), get(), parameters[0], get(), parameters[1], parameters[2], parameters[3])
    }
    viewModel { parameters ->
        CommunityPostRepliesViewModel(get(), get(), parameters[0], get(), parameters[1], parameters[2], parameters[3])
    }
}
