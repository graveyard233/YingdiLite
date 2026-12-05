package com.graveyard.feature.community.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.component.CategoryPager
import com.graveyard.core.model.news.TagInfo

@Composable
internal fun CommunityScreen(
    categories: List<TagInfo>,
    pager: CategoryPager,
    snackbarHostState: SnackbarHostState,
    pageContent: @Composable (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val selectedIndex = pager.state.currentPage.coerceIn(categories.indices)
    Scaffold(
        containerColor = colors.surface,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colors.surfaceContainerLowest,
                        scrolledContainerColor = colors.surfaceContainerLowest,
                    ),
                    title = {
                        PrimaryScrollableTabRow(
                            selectedTabIndex = selectedIndex,
                            containerColor = colors.surfaceContainerLowest,
                            edgePadding = 16.dp,
                            divider = {},
                        ) {
                            categories.forEachIndexed { index, tag ->
                                Tab(
                                    selected = index == selectedIndex,
                                    onClick = { pager.selectTag(tag.id) },
                                    text = { Text(tag.title) },
                                )
                            }
                        }
                    },
                )
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))
            }
        },
    ) { padding ->
        HorizontalPager(
            state = pager.state,
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            userScrollEnabled = pager.userScrollEnabled,
            key = { index -> categories.getOrNull(index)?.id ?: "community-page-$index" },
        ) { index ->
            categories.getOrNull(index)?.let { pageContent(it.id) }
        }
    }
}
