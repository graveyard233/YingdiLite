package com.graveyard.feature.community.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboard
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.graveyard.core.designsystem.component.rememberCategoryPager
import com.graveyard.core.designsystem.platform.plainTextClipEntry
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.community.CommunityPost
import com.graveyard.core.model.community.CommunityTopPost
import com.graveyard.core.model.news.TagInfo
import com.graveyard.feature.community.viewmodel.CommunityViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_deck_copied
import yingdilite.feature.community.generated.resources.community_deck_copy_failed

@Composable
fun CommunityRouteScreen(
    categories: List<TagInfo>,
    selectedTagId: Int,
    onSelectTag: (Int) -> Unit,
    interactive: Boolean,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    onDeckClick: (game: Game, deckId: Long) -> Unit,
    onPostClick: (CommunityPost) -> Unit,
    onTopPostClick: (CommunityTopPost) -> Unit,
) {
    val viewModel = koinViewModel<CommunityViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val listLikeCounts by viewModel.listLikeCounts.collectAsState(initial = emptyMap())
    val listReplyCounts by viewModel.listReplyCounts.collectAsState(initial = emptyMap())
    val tagIds = remember(categories) { categories.map { it.id } }
    val pager = rememberCategoryPager(tagIds, selectedTagId, interactive, onSelectTag)
    val stateHolder = rememberSaveableStateHolder()
    var visited by rememberSaveable { mutableStateOf(emptyList<Int>()) }

    val snackbarHostState = remember { SnackbarHostState() }
    val copyDeckCode = rememberDeckCopyAction(interactive, snackbarHostState)

    LaunchedEffect(viewModel, tagIds, selectedTagId) {
        viewModel.updateCategories(tagIds, selectedTagId)
        for (removed in visited - tagIds.toSet()) {
            stateHolder.removeState(removed)
        }
        visited = (visited + selectedTagId).distinct().filter { it in tagIds }
    }

    // Keep an active presenter for visited pages, including while another tab is visible.
    val presenters = mutableMapOf<Int, CommunityPostPresenter>()
    for (tagId in (visited + selectedTagId).distinct()) {
        val tag = uiState.tags[tagId] ?: continue
        if (tagId !in tagIds) continue
        presenters[tagId] = key(tagId, tag.order) {
            val flow = remember(viewModel) { viewModel.postsFor(tagId) }
            val items = flow.collectAsLazyPagingItems()
            remember(items) { CommunityPostPresenter(items) }
        }
    }

    CommunityScreen(
        categories = categories,
        pager = pager,
        snackbarHostState = snackbarHostState,
    ) { tagId ->
        LaunchedEffect(tagId) {
            if (tagId !in visited) visited = visited + tagId
        }
        val tag = uiState.tags[tagId]
        val presenter = presenters[tagId]
        if (tag == null || presenter == null) {
            CommunityLoading()
        } else {
            // The header and scroll state belong to the board, while paging is scoped to its order.
            stateHolder.SaveableStateProvider(tagId) {
                CommunityCategoryPage(
                    tag = tag,
                    presenter = presenter,
                    listLikeCounts = listLikeCounts,
                    listReplyCounts = listReplyCounts,
                    isCurrentPage = { pager.isCurrentPage(tagId) },
                    onRefreshTopPosts = { viewModel.refreshTopPosts(tagId) },
                    onSelectOrder = { order -> viewModel.selectOrder(tagId, order) },
                    onImageClick = onImageClick,
                    onDeckClick = onDeckClick,
                    onCopyDeckCode = copyDeckCode,
                    onPostClick = onPostClick,
                    onTopPostClick = onTopPostClick,
                )
            }
        }
    }
}

internal class CommunityPostPresenter(val items: LazyPagingItems<CommunityPost>) {
    var hasPresentedContent by mutableStateOf(false)
}

/** 列表、详情和富文本共用剪贴板反馈，取消页面时同步取消提示。 */
@Composable
internal fun rememberDeckCopyAction(interactive: Boolean, snackbarHostState: SnackbarHostState): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()
    val deckCopiedMessage = stringResource(Res.string.community_deck_copied)
    val deckCopyFailedMessage = stringResource(Res.string.community_deck_copy_failed)

    fun copyDeckCode(code: String) {
        if (!interactive || code.isBlank()) return
        coroutineScope.launch {
            val message = try {
                clipboard.setClipEntry(plainTextClipEntry(code))
                deckCopiedMessage
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                deckCopyFailedMessage
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    return ::copyDeckCode
}
