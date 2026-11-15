package com.graveyard.feature.news.ui.articleDetail.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.graveyard.feature.news.viewmodel.CommentActionsState
import com.graveyard.feature.news.viewmodel.CommentEditorController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.news.generated.resources.Res
import yingdilite.feature.news.generated.resources.relationship_back

/** 页面状态控制的临时菜单；遮罩、拖动和返回均限制在当前评论窗格。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommentActionsSheet(
    state: CommentActionsState,
    editor: CommentEditorController,
    interactive: Boolean,
    onDismiss: () -> Unit,
    onLogin: (String) -> Unit,
    onCompleted: (String) -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val backState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = interactive,
        onBackCompleted = onDismiss,
    )
    LaunchedEffect(sheetState) {
        sheetState.expand()
    }
    LaunchedEffect(sheetState) {
        // 独立观察关闭，避免下滑或点遮罩取消展开动画时一起取消关闭监听。
        snapshotFlow { sheetState.targetValue }.first { it != SheetValue.Hidden }
        snapshotFlow { sheetState.currentValue == SheetValue.Hidden && sheetState.targetValue == SheetValue.Hidden }
            .first { it }
        currentOnDismiss()
    }
    BottomSheetScaffold(
        modifier = Modifier.fillMaxSize().clipToBounds(),
        scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState),
        sheetPeekHeight = 0.dp,
        sheetMaxWidth = Dp.Unspecified,
        sheetSwipeEnabled = interactive,
        sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        sheetContentColor = MaterialTheme.colorScheme.onSurface,
        containerColor = Color.Transparent,
        sheetContent = {
            Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))) {
                if (state.deleteCommentId != null) {
                    OwnCommentActionsSheetContent(editor, state.deleteCommentId, interactive, onDismiss)
                } else {
                    UserRelationshipSheetContent(
                        targetUserId = state.targetUserId,
                        targetUsername = state.targetUsername,
                        targetAvatarUrl = state.targetAvatarUrl,
                        interactive = interactive,
                        onLogin = onLogin,
                        onCompleted = onCompleted,
                    )
                }
            }
        },
    ) {
        Box(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                .clickable(
                    enabled = interactive,
                    interactionSource = null, indication = null,
                    onClickLabel = stringResource(Res.string.relationship_back),
                ) { scope.launch { sheetState.hide() } },
        )
    }
}
