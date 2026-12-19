package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.model.comment.CommentOrder
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_comments_order_checked
import yingdilite.feature.community.generated.resources.community_comments_order_created
import yingdilite.feature.community.generated.resources.community_comments_order_hot

@Composable
internal fun CommunityCommentOrderMenu(
    order: CommentOrder,
    enabled: Boolean,
    onOrder: (CommentOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember(order, enabled) { mutableStateOf(false) }
    val hotLabel = stringResource(Res.string.community_comments_order_hot)
    val createdLabel = stringResource(Res.string.community_comments_order_created)
    Box {
        TextButton(onClick = { expanded = true }, enabled = enabled, modifier = modifier) {
            Text(if (order == CommentOrder.Hot) hotLabel else createdLabel)
            Icon(AppIcon.ExpandMore.imageVector, contentDescription = null)
        }
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            CommentOrder.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(if (option == CommentOrder.Hot) hotLabel else createdLabel) },
                    onClick = {
                        expanded = false
                        if (option != order) onOrder(option)
                    },
                    leadingIcon = {
                        if (option == order) {
                            Icon(
                                AppIcon.Check.imageVector,
                                stringResource(Res.string.community_comments_order_checked),
                            )
                        }
                    },
                )
            }
        }
    }
}
