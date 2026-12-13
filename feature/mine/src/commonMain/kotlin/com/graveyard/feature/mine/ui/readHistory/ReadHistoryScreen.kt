package com.graveyard.feature.mine.ui.readHistory

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.graveyard.core.data.auth.AuthState
import com.graveyard.core.data.mapper.toReadHistoryEntry
import com.graveyard.core.data.repository.AuthRepository
import com.graveyard.core.data.repository.UserSettingRepository
import com.graveyard.core.data.result.DataResult
import com.graveyard.core.designsystem.component.CommonList
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.model.user.ReadHistoryEntry
import com.graveyard.core.model.user.ReadHistoryKind
import com.graveyard.core.model.user.ReadRecord
import com.graveyard.core.utils.logging.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import yingdilite.feature.mine.generated.resources.Res
import yingdilite.feature.mine.generated.resources.mine_history_community
import yingdilite.feature.mine.generated.resources.mine_history_empty
import yingdilite.feature.mine.generated.resources.mine_history_load_failed
import yingdilite.feature.mine.generated.resources.mine_history_news
import yingdilite.feature.mine.generated.resources.mine_history_other
import yingdilite.feature.mine.generated.resources.mine_history_refresh_failed
import yingdilite.feature.mine.generated.resources.mine_history_untitled
import yingdilite.feature.mine.generated.resources.mine_local_blocklist_back
import yingdilite.feature.mine.generated.resources.mine_my_history
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private sealed interface ReadHistoryState {
    data object Loading : ReadHistoryState
    data object Failed : ReadHistoryState
    data class Loaded(val entries: List<ReadHistoryEntry>) : ReadHistoryState
}

private data class DatedEntry(val entry: ReadHistoryEntry, val date: ReadHistoryDate)

private val HistorySideCalendarBreakpoint = 840.dp
private val HistorySideCalendarWidth = 356.dp
private val HistorySideCalendarPadding = PaddingValues(top = 20.dp, bottom = 24.dp)
private val HistoryCompactCalendarPadding = PaddingValues(top = 12.dp, bottom = 8.dp)
private val HistoryColumnGap = 24.dp
private val HistoryHorizontalPadding = 16.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadHistoryRouteScreen(
    interactive: Boolean,
    onBack: () -> Unit,
    onOpenNews: (articleId: String, articleTitle: String) -> Unit,
    onOpenCommunityPost: (postId: String, postTitle: String) -> Unit,
    repository: UserSettingRepository = koinInject(),
    authRepository: AuthRepository = koinInject(),
) {
    val history = remember(repository) {
        repository.readHistory
            .map<List<ReadHistoryEntry>, ReadHistoryState> { ReadHistoryState.Loaded(it) }
            .catch { emit(ReadHistoryState.Failed) }
    }
    val state by history.collectAsStateWithLifecycle(initialValue = ReadHistoryState.Loading)
    val authState by authRepository.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val refreshFailedMessage = stringResource(Res.string.mine_history_refresh_failed)
    var isRefreshing by remember { mutableStateOf(false) }

    fun refresh() {
        if (isRefreshing) return
        val userId = (authRepository.state.value as? AuthState.Authenticated)?.userId ?: return
        isRefreshing = true
        scope.launch {
            val failed = try {
                when (val result = authRepository.getReadRecordPage(userId, page = 1, size = 10)) {
                    is DataResult.Success -> {
                        if ((authRepository.state.value as? AuthState.Authenticated)?.userId != userId) return@launch
                        repository.mergeReadHistory(result.data.map(ReadRecord::toReadHistoryEntry))
                        if (!listState.canScrollBackward) listState.requestScrollToItem(0)
                        false
                    }
                    is DataResult.Failure -> true
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Logger.e("ReadHistory", "合并远端浏览历史失败", exception)
                true
            } finally {
                isRefreshing = false
            }
            if (failed && (authRepository.state.value as? AuthState.Authenticated)?.userId == userId) {
                snackbarHostState.showSnackbar(refreshFailedMessage)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                TopAppBar(
                    modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth(),
                    title = { Text(stringResource(Res.string.mine_my_history)) },
                    navigationIcon = {
                        IconButton(onClick = onBack, enabled = interactive) {
                            Icon(AppIcon.ArrowBack.imageVector, stringResource(Res.string.mine_local_blocklist_back))
                        }
                    },
                )
            }
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            contentAlignment = Alignment.Center,
        ) {
            when (val current = state) {
                ReadHistoryState.Loading -> CircularProgressIndicator()
                ReadHistoryState.Failed -> Text(stringResource(Res.string.mine_history_load_failed))
                is ReadHistoryState.Loaded -> ReadHistoryContent(
                    entries = current.entries,
                    listState = listState,
                    interactive = interactive,
                    onOpenNews = onOpenNews,
                    onOpenCommunityPost = onOpenCommunityPost,
                    isRefreshing = isRefreshing,
                    onRefresh = if (interactive && authState is AuthState.Authenticated) ::refresh else null,
                )
            }
        }
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun ReadHistoryContent(
    entries: List<ReadHistoryEntry>,
    listState: LazyListState,
    interactive: Boolean,
    onOpenNews: (articleId: String, articleTitle: String) -> Unit,
    onOpenCommunityPost: (postId: String, postTitle: String) -> Unit,
    isRefreshing: Boolean,
    onRefresh: (() -> Unit)?,
) {
    val formatter = remember { ReadHistoryDateFormatter() }
    val days = remember(entries, formatter) {
        entries.map { DatedEntry(it, formatter.format(it.readAt)) }
            .groupBy { it.date.dayStartEpochSeconds }
    }
    val dates = remember(entries, formatter) { formatter.daysEndingAt(Clock.System.now().epochSeconds, 28) }
    val dayCounts = remember(days) { days.mapValues { (_, rows) -> rows.size } }
    val headingIndices = remember(days) {
        buildMap {
            var index = 0
            for ((day, rows) in days) {
                put(day, index)
                index += rows.size + 1
            }
        }
    }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val highlightedDay = selectedDay?.takeIf { it in dayCounts } ?: days.keys.firstOrNull()
    val scope = rememberCoroutineScope()

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val weekCount = (dates.first().weekdayIndex + dates.size + 6) / 7
        val fontScale = LocalDensity.current.fontScale
        val sideCalendarLayout = when {
            highlightedDay == null || maxWidth < HistorySideCalendarBreakpoint -> null
            maxHeight >= ReadHistoryHeatmapLayout.Standard.requiredSideHeight(weekCount, fontScale) +
                HistorySideCalendarPadding.calculateTopPadding() + HistorySideCalendarPadding.calculateBottomPadding() ->
                ReadHistoryHeatmapLayout.Standard
            maxHeight >= ReadHistoryHeatmapLayout.Compact.requiredSideHeight(weekCount, fontScale) +
                HistoryCompactCalendarPadding.calculateTopPadding() + HistoryCompactCalendarPadding.calculateBottomPadding() ->
                ReadHistoryHeatmapLayout.Compact
            else -> null
        }
        val showSideCalendar = sideCalendarLayout != null
        val listHeaderCount = if (!showSideCalendar && highlightedDay != null) 1 else 0
        val contentWidth = minOf(maxWidth, if (showSideCalendar) 1120.dp else 860.dp)
        val listWidth = contentWidth - HistoryHorizontalPadding * 2 -
            (if (showSideCalendar) HistorySideCalendarWidth + HistoryColumnGap else 0.dp)
        val onSelectDay: (Long) -> Unit = { day ->
            headingIndices[day]?.let { index ->
                selectedDay = day
                scope.launch { listState.animateScrollToItem(index + listHeaderCount) }
            }
        }

        Row(
            modifier = Modifier.width(contentWidth).fillMaxHeight().padding(horizontal = HistoryHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(HistoryColumnGap),
        ) {
            CommonList(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                state = listState,
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
                header = {
                    if (!showSideCalendar && highlightedDay != null) {
                        item(key = "reading-heatmap", contentType = "heatmap") {
                            ReadHistoryHeatmap(
                                dates = dates,
                                counts = dayCounts,
                                selectedDay = highlightedDay,
                                expanded = expanded,
                                interactive = interactive,
                                onToggle = { expanded = !expanded },
                                onSelectDay = onSelectDay,
                                modifier = Modifier.padding(bottom = 24.dp),
                            )
                        }
                    }
                },
                content = {
                    if (days.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                stringResource(Res.string.mine_history_empty),
                                modifier = Modifier.padding(vertical = 24.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    for ((dayKey, day) in days) {
                        val date = day.first().date
                        item(key = "day:$dayKey", contentType = "day") {
                            Row(
                                Modifier.padding(start = 12.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(date.day, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                                Text(date.weekday, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        itemsIndexed(day, key = { _, row -> "post:${row.entry.postId}" }, contentType = { _, _ -> "post" }) { index, row ->
                            val first = index == 0
                            val last = index == day.lastIndex
                            val top = if (first) 24.dp else 0.dp
                            val bottom = if (last) 24.dp else 0.dp
                            Column(
                                Modifier
                                    .padding(bottom = if (last) 22.dp else 0.dp)
                                    .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                            ) {
                                ReadHistoryRow(row, interactive, wide = listWidth >= 680.dp) {
                                    when (row.entry.kind) {
                                        ReadHistoryKind.News -> openNewsFromHistory(row.entry, onOpenNews)
                                        ReadHistoryKind.Community -> openCommunityPostFromHistory(row.entry, onOpenCommunityPost)
                                        ReadHistoryKind.Other -> Unit
                                    }
                                }
                                if (!last) HorizontalDivider(
                                    modifier = Modifier
                                        .fillMaxWidth(0.9f)
                                        .align(Alignment.CenterHorizontally)
                                    ,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                },
            )
            if (sideCalendarLayout != null && highlightedDay != null) {
                val calendarPadding = if (sideCalendarLayout == ReadHistoryHeatmapLayout.Compact) {
                    HistoryCompactCalendarPadding
                } else {
                    HistorySideCalendarPadding
                }
                ReadHistoryHeatmap(
                    dates = dates,
                    counts = dayCounts,
                    selectedDay = highlightedDay,
                    expanded = true,
                    interactive = interactive,
                    onToggle = null,
                    onSelectDay = onSelectDay,
                    modifier = Modifier.width(HistorySideCalendarWidth).padding(calendarPadding),
                    layout = sideCalendarLayout,
                )
            }
        }
    }
}

private fun openNewsFromHistory(
    entry: ReadHistoryEntry,
    onOpenNews: (articleId: String, articleTitle: String) -> Unit,
) {
    onOpenNews(entry.postId, entry.title)
}

private fun openCommunityPostFromHistory(
    entry: ReadHistoryEntry,
    onOpenCommunityPost: (postId: String, postTitle: String) -> Unit,
) {
    onOpenCommunityPost(entry.postId, entry.title)
}

@Composable
private fun ReadHistoryRow(row: DatedEntry, interactive: Boolean, wide: Boolean, onClick: () -> Unit) {
    val entry = row.entry
    val colors = MaterialTheme.colorScheme
    val canOpen = entry.kind != ReadHistoryKind.Other
    val (label, containerColor, contentColor) = when (entry.kind) {
        ReadHistoryKind.News -> Triple(Res.string.mine_history_news, colors.primaryContainer, colors.onPrimaryContainer)
        ReadHistoryKind.Community -> Triple(Res.string.mine_history_community, colors.tertiaryContainer, colors.onTertiaryContainer)
        ReadHistoryKind.Other -> Triple(Res.string.mine_history_other, colors.secondaryContainer, colors.onSecondaryContainer)
    }
    Row(
        Modifier.fillMaxWidth()
            .then(if (canOpen) Modifier.clickable(enabled = interactive, role = Role.Button, onClick = onClick) else Modifier)
            .heightIn(min = 96.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(shape = MaterialTheme.shapes.small, color = containerColor, contentColor = contentColor) {
                Text(stringResource(label), Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
            }
            Text(
                entry.title.ifBlank { stringResource(Res.string.mine_history_untitled) },
                style = MaterialTheme.typography.titleMedium,
            )
            val metadata = if (entry.author.isBlank()) row.date.time else "${entry.author} · ${row.date.time}"
            Text(metadata, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        if (entry.cover.isNotBlank()) {
            AsyncImage(
                model = entry.cover,
                contentDescription = null,
                modifier = Modifier.size(if (wide) 120.dp else 82.dp, if (wide) 74.dp else 62.dp)
                    .clip(MaterialTheme.shapes.medium),
                contentScale = ContentScale.Crop,
            )
        }
    }
}
