package com.graveyard.feature.community.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.graveyard.core.model.news.TagInfo
import com.graveyard.feature.community.viewmodel.CommunityViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CommunityRouteScreen(
    categories: List<TagInfo>,
    selectedTagId: Int,
    onOpenChild: () -> Unit,
) {
    val viewModel = koinViewModel<CommunityViewModel>()
    val tagIds = remember(categories) { categories.map { it.id } }
    LaunchedEffect(viewModel, tagIds, selectedTagId) {
        viewModel.updateCategories(tagIds, selectedTagId)
    }

    CommunityScreen(onOpenChild = onOpenChild)
}
