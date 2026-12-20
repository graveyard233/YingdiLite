package com.graveyard.core.designsystem.component.comment

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.icons.AppIcon
import org.jetbrains.compose.resources.stringResource
import yingdilite.core.designsystem.generated.resources.Res
import yingdilite.core.designsystem.generated.resources.comment_blocked
import yingdilite.core.designsystem.generated.resources.comment_blocked_user_id
import yingdilite.core.designsystem.generated.resources.comment_unblock
import yingdilite.core.designsystem.generated.resources.comment_unblock_user_description

/** Only the author identity is composed; blocked text, images and normal actions stay absent. */
@Composable
internal fun BlockedCommentContent(
    userId: Long,
    username: String,
    pending: Boolean,
    onUnblock: ((Long) -> Unit)?,
    compact: Boolean = false,
) {
    val name = username.ifBlank { stringResource(Res.string.comment_blocked_user_id, userId) }
    val unblockDescription = stringResource(Res.string.comment_unblock_user_description, name)
    val blockedLabel = stringResource(Res.string.comment_blocked)
    val textStyle = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium
    val contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    val largeText = LocalDensity.current.fontScale > 1.3f
    Row(
        modifier = Modifier.fillMaxWidth()
            .then(
                if (compact) Modifier else Modifier.clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
            )
            .heightIn(min = if (compact) 48.dp else 56.dp)
            .padding(
                if (compact) PaddingValues(0.dp)
                else PaddingValues(start = 12.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
            ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            AppIcon.VisibilityOff.imageVector, contentDescription = null,
            modifier = Modifier.size(if (compact) 16.dp else 18.dp),
            tint = contentColor,
        )
        if (largeText) {
            Column(Modifier.weight(1f)) {
                Text(name, style = textStyle, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(blockedLabel, style = textStyle, color = contentColor)
            }
        } else {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    name, modifier = Modifier.weight(1f, fill = false),
                    style = textStyle, color = contentColor, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "·", modifier = Modifier.clearAndSetSemantics {},
                    style = textStyle, color = MaterialTheme.colorScheme.outline,
                )
                Text(blockedLabel, style = textStyle, color = contentColor, maxLines = 1)
            }
        }
        TextButton(
            onClick = { onUnblock?.invoke(userId) }, enabled = !pending && onUnblock != null,
            modifier = Modifier.heightIn(min = 48.dp)
                .semantics { contentDescription = unblockDescription },
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Keep the label measured while progress occupies the same action slot.
                Text(
                    stringResource(Res.string.comment_unblock),
                    modifier = Modifier.alpha(if (pending) 0f else 1f).clearAndSetSemantics {},
                )
                if (pending) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        }
    }
}
