package com.graveyard.core.designsystem.component.comment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.icons.AppIcon
import org.jetbrains.compose.resources.stringResource
import yingdilite.core.designsystem.generated.resources.Res
import yingdilite.core.designsystem.generated.resources.comment_reply
import yingdilite.core.designsystem.generated.resources.replies_back
import yingdilite.core.designsystem.generated.resources.replies_title

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepliesScaffold(
    listState: LazyListState,
    replyCount: Int?,
    onBack: () -> Unit,
    showReplyBar: Boolean,
    modifier: Modifier = Modifier,
    onReply: (() -> Unit)? = null,
    composerVisible: Boolean = false,
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) {
    // 顶栏保持小标题高度，仅随内容滚动在 surface / surfaceContainer 之间切换底色。
    val topBarState = rememberSaveable(saver = TopAppBarState.Saver) {
        TopAppBarState(initialHeightOffsetLimit = -Float.MAX_VALUE, initialHeightOffset = 0f, initialContentOffset = 0f)
    }
    val topBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(
        scrollableState = listState,
        state = topBarState,
    )
    // 下拉刷新会在 onPostScroll 中把下拉位移作为 consumed 上报给外层，不能直接交给 pinned 行为，
    // 否则 contentOffset 会被加成正数，导致列表仍在顶部时顶栏就切换到 scrolled 底色。
    val topBarConnection = rememberTopBarScrollConnection(topBarScrollBehavior, listState)
    val stableSafeDrawing = WindowInsets.safeDrawing.exclude(WindowInsets.ime)
    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(topBarConnection),
        contentWindowInsets = stableSafeDrawing,
        snackbarHost = snackbarHost,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            stringResource(Res.string.replies_title),
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (replyCount != null) Text(
                            replyCount.toString(), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(AppIcon.ArrowBack.imageVector, stringResource(Res.string.replies_back))
                    }
                },
                scrollBehavior = topBarScrollBehavior,
            )
        },
        bottomBar = {
            if (showReplyBar) {
                Surface(
                    modifier = Modifier.fillMaxWidth().alpha(if (composerVisible) 0f else 1f),
                ) {
                    Box(
                        Modifier.fillMaxWidth().windowInsetsPadding(
                            stableSafeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                        ),
                    ) {
                        TextButton(
                            onClick = { onReply?.invoke() },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            enabled = !composerVisible && onReply != null,
                        ) {
                            Text(stringResource(Res.string.comment_reply))
                        }
                    }
                }
            }
        },
    ) { padding ->
        content(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding))
    }
}
