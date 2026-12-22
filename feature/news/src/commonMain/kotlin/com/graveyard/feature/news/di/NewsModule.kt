package com.graveyard.feature.news.di

import com.graveyard.core.data.post.PostKind
import com.graveyard.feature.news.viewmodel.ArticleViewModel
import com.graveyard.feature.news.viewmodel.ArticleRepliesViewModel
import com.graveyard.feature.news.viewmodel.NewsViewModel
import com.graveyard.feature.news.viewmodel.UserSettingViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val newsModule = module {
    viewModel { parameters ->
        UserSettingViewModel(parameters[0], get(), get())
    }
    viewModel { parameters ->
        ArticleRepliesViewModel(
            commentRepository = get(),
            authRepository = get(),
            userSettingRepository = get(),
            articleId = parameters[0],
            commentId = parameters[1],
            readingSession = parameters[2],
            savedStateHandle = get(),
        )
    }
    viewModel { parameters ->
        ArticleViewModel(
            repository = get(),
            commentRepository = get(),
            cardRepository = get(),
            authRepository = get(),
            userSettingRepository = get(),
            postCommentVotes = get(),
            interactions = get(PostKind.News.qualifier),
            articleId = parameters[0],
            articleTitle = parameters[1],
            savedStateHandle = get(),
        )
    }
    viewModelOf(::NewsViewModel)
}
