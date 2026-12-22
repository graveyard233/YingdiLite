package com.graveyard.core.data.di

import com.graveyard.core.data.comment.PostCommentVotes
import com.graveyard.core.data.post.PostInteractions
import com.graveyard.core.data.post.PostKind
import com.graveyard.core.data.post.communityPostReader
import com.graveyard.core.data.post.newsPostReader
import com.graveyard.core.data.repository.DefaultNewsRepository
import com.graveyard.core.data.repository.CommentRepository
import com.graveyard.core.data.repository.DefaultCommentRepository
import com.graveyard.core.data.repository.CardRepository
import com.graveyard.core.data.repository.CommunityRepository
import com.graveyard.core.data.repository.DefaultCardRepository
import com.graveyard.core.data.repository.DefaultCommunityRepository
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.DefaultAuthRepository
import com.graveyard.core.data.repository.UserSettingRepository
import com.graveyard.core.data.repository.NewsRepository
import com.graveyard.core.data.repository.PostInteractionWriter
import org.koin.core.module.dsl.singleOf
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose

val repositoryModule = module {
    single<AuthRepository>(createdAtStart = true) {
        DefaultAuthRepository(
            remote = get(),
            requests = get(),
            settings = get(),
            scope = get(named("authScope")),
        )
    }
    singleOf(::PostInteractionWriter)
    singleOf(::DefaultNewsRepository).bind(NewsRepository::class)
    singleOf(::DefaultCommentRepository).bind(CommentRepository::class)
    singleOf(::DefaultCardRepository).bind(CardRepository::class)
    singleOf(::DefaultCommunityRepository).bind(CommunityRepository::class)
    singleOf(::UserSettingRepository)
    single { PostCommentVotes(get(), get()) } onClose { it?.close() }
    single(PostKind.News.qualifier) {
        PostInteractions(newsPostReader(get()), get(), get())
    } onClose { it?.close() }
    single(PostKind.Community.qualifier) {
        PostInteractions(communityPostReader(get()), get(), get())
    } onClose { it?.close() }
}
