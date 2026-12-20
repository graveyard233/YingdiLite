package com.graveyard.yingdilite.navigation

import androidx.navigation3.runtime.NavKey
import com.graveyard.core.designsystem.navigation.Navigator
import com.graveyard.feature.community.navigation.CommunityPostRepliesRoute
import com.graveyard.feature.community.navigation.CommunityPostRoute
import com.graveyard.feature.community.navigation.CommunityRoute
import com.graveyard.feature.news.navigation.ArticleRepliesRoute
import com.graveyard.feature.news.navigation.ArticleRoute
import com.graveyard.yingdilite.navigation.community.isCurrentOrParentPost
import com.graveyard.yingdilite.navigation.news.canInteractWithArticle

internal fun Navigator.openImages(urls: List<String>, index: Int, source: NavKey) {
    if (index !in urls.indices || state.currentKey is ImageGalleryRoute) return
    val canOpen = when (source) {
        // 宽屏阅读时，回复页在栈顶，文章所在窗格仍可交互。
        is ArticleRoute -> canInteractWithArticle(source)
        is CommunityPostRoute -> isCurrentOrParentPost(source)
        is ArticleRepliesRoute, is CommunityPostRepliesRoute, CommunityRoute -> state.currentKey == source
        else -> false
    }
    if (canOpen) navigate(ImageGalleryRoute(urls, index))
}
