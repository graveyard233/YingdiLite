package com.graveyard.feature.news.di

import com.graveyard.core.data.post.PostKind
import com.graveyard.feature.news.viewmodel.ArticleViewModel
import com.graveyard.feature.news.viewmodel.ArticleRepliesViewModel
import com.graveyard.feature.news.viewmodel.NewsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val newsModule = module {
    viewModel { parameters ->
        ArticleRepliesViewModel(
            commentRepository = get(),
            userSettingRepository = get(),
            commentId = parameters[0],
            readingSession = parameters[1],
            savedStateHandle = get(),
        )
    }
    viewModel { parameters ->
        ArticleViewModel(
            repository = get(),
            commentRepository = get(),
            cardRepository = get(),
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
