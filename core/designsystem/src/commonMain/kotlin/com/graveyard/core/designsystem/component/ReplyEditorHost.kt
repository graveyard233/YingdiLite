package com.graveyard.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/**
 * Shared overlay host for reply composition. The host itself stays in the layout tree when hidden
 * so adaptive pane measurement remains stable; only the scrim and sheet are conditionally composed.
 */
@Composable
fun ReplyEditorHost(
    visible: Boolean,
    target: ReplyTarget,
    text: String,
    attachments: List<ReplyAttachment>,
    onTextChange: (String) -> Unit,
    onAddAttachments: (List<ReplyAttachment>) -> Unit,
    onRemoveAttachment: (ReplyAttachment) -> Unit,
    onDismiss: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    stickerPacks: List<ReplyStickerPack> = defaultReplyStickerPacks,
    isSending: Boolean = false,
    errorMessage: String? = null,
) {
    val backState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = visible,
        onBackCompleted = { if (!isSending) onDismiss() },
    )
    Box(modifier = modifier.zIndex(if (visible) 1f else 0f)) {
        if (visible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                    .clickable { if (!isSending) onDismiss() },
            )
            ReplyEditorSheet(
                target = target,
                text = text,
                attachments = attachments,
                onTextChange = onTextChange,
                onAddAttachments = onAddAttachments,
                onRemoveAttachment = onRemoveAttachment,
                onDismiss = onDismiss,
                onSend = onSend,
                modifier = Modifier.align(Alignment.BottomCenter),
                stickerPacks = stickerPacks,
                isSending = isSending,
                errorMessage = errorMessage,
            )
        }
    }
}
