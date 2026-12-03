package com.graveyard.feature.community.di

import com.graveyard.feature.community.viewmodel.CommunityViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val communityModule = module {
    viewModelOf(::CommunityViewModel)
}
