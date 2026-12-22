package com.graveyard.core.designsystem.component.comment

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
import androidx.compose.material3.SnackbarHostState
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
import com.graveyard.core.designsystem.navigation.auth.AuthResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import yingdilite.core.designsystem.generated.resources.Res
import yingdilite.core.designsystem.generated.resources.comment_action_failed
import yingdilite.core.designsystem.generated.resources.comment_action_network
import yingdilite.core.designsystem.generated.resources.comment_action_timeout
import yingdilite.core.designsystem.generated.resources.comment_deleted_success
import yingdilite.core.designsystem.generated.resources.local_block_action_failed
import yingdilite.core.designsystem.generated.resources.local_user_blocked
import yingdilite.core.designsystem.generated.resources.local_user_unblocked
import yingdilite.core.designsystem.generated.resources.relationship_back
import yingdilite.core.designsystem.generated.resources.relationship_blocked
import yingdilite.core.designsystem.generated.resources.relationship_followed
import yingdilite.core.designsystem.generated.resources.relationship_unblocked
import yingdilite.core.designsystem.generated.resources.relationship_unfollowed

/** The app binds domain state once. Each feature places the resulting sheet inside its own pane. */
typealias CommentSheetContent = @Composable () -> Unit

typealias CommentActionsHost<T> = @Composable (
    controller: T,
    interactive: Boolean,
    snackbar: SnackbarHostState,
    authResult: AuthResult?,
    takeResult: (AuthResult) -> AuthResult?,
    canInteract: () -> Boolean,
    login: (String) -> Unit,
) -> CommentSheetContent?

object CommentActionStrings {
    val deleted get() = Res.string.comment_deleted_success
    val followed get() = Res.string.relationship_followed
    val unfollowed get() = Res.string.relationship_unfollowed
    val blocked get() = Res.string.relationship_blocked
    val unblocked get() = Res.string.relationship_unblocked
    val locallyBlocked get() = Res.string.local_user_blocked
    val locallyUnblocked get() = Res.string.local_user_unblocked
    val localFailure get() = Res.string.local_block_action_failed
    val failure get() = Res.string.comment_action_failed
    val network get() = Res.string.comment_action_network
    val timeout get() = Res.string.comment_action_timeout
}

/** 页面状态控制的临时菜单；遮罩、拖动和返回均限制在当前评论窗格。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentActionsSheet(
    interactive: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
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
                content()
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
