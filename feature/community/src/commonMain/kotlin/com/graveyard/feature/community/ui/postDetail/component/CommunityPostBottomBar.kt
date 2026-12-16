package com.graveyard.feature.community.ui.postDetail.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.BottomAppBarScrollBehavior
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FlexibleBottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.icons.AppIcon
import com.graveyard.core.designsystem.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_comments
import yingdilite.feature.community.generated.resources.community_comments_count
import yingdilite.feature.community.generated.resources.community_comments_fire_count
import yingdilite.feature.community.generated.resources.community_comments_hate
import yingdilite.feature.community.generated.resources.community_comments_write_short

internal val CommunityPostBottomBarHeight = 56.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CommunityPostBottomBar(
    replyNum: Int?,
    likeNum: Int?,
    enabled: Boolean,
    commentsSelected: Boolean,
    onCommentsClick: () -> Unit,
    onFireClick: (() -> Unit)?,
    onHateClick: (() -> Unit)?,
    onWriteCommentClick: (() -> Unit)?,
    scrollBehavior: BottomAppBarScrollBehavior?,
) {
    val visible = (scrollBehavior?.state?.collapsedFraction ?: 0f) < 1f
    val interactive = enabled && visible
    val repliesDescription = if (replyNum == null) stringResource(Res.string.community_comments)
    else stringResource(Res.string.community_comments_count, replyNum)
    val likes = likeNum?.toString() ?: "—"
    val fireDescription = stringResource(Res.string.community_comments_fire_count, likes)
    FlexibleBottomAppBar(
        modifier = Modifier.fillMaxWidth().then(if (visible) Modifier else Modifier.clearAndSetSemantics {}),
        expandedHeight = CommunityPostBottomBarHeight,
        horizontalArrangement = Arrangement.Center,
        contentPadding = PaddingValues(0.dp),
        windowInsets = WindowInsets(0, 0, 0, 0),
        scrollBehavior = scrollBehavior,
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier.widthIn(max = 406.dp).fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val colors = MaterialTheme.colorScheme
                TextButton(
                    onClick = { onWriteCommentClick?.invoke() },
                    enabled = interactive && onWriteCommentClick != null,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).padding(vertical = 3.5.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = colors.surfaceContainerLow,
                        contentColor = colors.onSurfaceVariant,
                        disabledContainerColor = colors.surfaceContainerLow,
                        disabledContentColor = colors.onSurfaceVariant,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                ) {
                    Icon(AppIcon.Edit.imageVector, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.community_comments_write_short), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.weight(1f))
                }
                TextButton(
                    onClick = onCommentsClick,
                    enabled = interactive,
                    modifier = Modifier.widthIn(min = 48.dp, max = 84.dp).heightIn(min = 48.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = repliesDescription
                            selected = commentsSelected
                        },
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = colors.onSurfaceVariant,
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) {
                    Icon(AppIcon.Comment.imageVector, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        replyNum?.toString() ?: "—",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                TextButton(
                    onClick = { onFireClick?.invoke() },
                    enabled = interactive && onFireClick != null,
                    modifier = Modifier
                        .widthIn(min = 48.dp, max = 84.dp)
                        .heightIn(min = 48.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = fireDescription
                            selected = false
                        },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.onSurfaceVariant),
                ) {
                    Icon(AppIcon.Fire.imageVector, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = likes,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                IconButton(
                    onClick = { onHateClick?.invoke() },
                    enabled = interactive && onHateClick != null,
                    modifier = Modifier.size(48.dp).semantics { selected = false },
                ) {
                    Icon(AppIcon.ThumbDown.imageVector, stringResource(Res.string.community_comments_hate))
                }
            }
        }
    }
}

@Preview(name = "Compact 360dp", widthDp = 360, showBackground = true, locale = "zh")
@Preview(name = "Wide 600dp", widthDp = 600, showBackground = true, locale = "zh")
@Preview(name = "Large Font 1.5x", widthDp = 360, fontScale = 1.5f, showBackground = true, locale = "zh")
@Composable
private fun CommunityPostBottomBarPreview() {
    CommunityPostBottomBarPreviewContent(
        replyNum = 128,
        likeNum = 2_340,
        enabled = true,
        commentsSelected = false,
    )
}

@Preview(name = "Comments selected", widthDp = 360, showBackground = true, locale = "zh")
@Composable
private fun CommunityPostBottomBarCommentsSelectedPreview() {
    CommunityPostBottomBarPreviewContent(
        replyNum = 128,
        likeNum = 2_340,
        enabled = true,
        commentsSelected = true,
    )
}

@Preview(name = "Disabled", widthDp = 360, showBackground = true, locale = "zh")
@Composable
private fun CommunityPostBottomBarDisabledPreview() {
    CommunityPostBottomBarPreviewContent(
        replyNum = 128,
        likeNum = 2_340,
        enabled = false,
        commentsSelected = false,
    )
}

@Preview(name = "Empty counts", widthDp = 360, showBackground = true, locale = "zh")
@Composable
private fun CommunityPostBottomBarEmptyPreview() {
    CommunityPostBottomBarPreviewContent(
        replyNum = null,
        likeNum = null,
        enabled = true,
        commentsSelected = false,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommunityPostBottomBarPreviewContent(
    replyNum: Int?,
    likeNum: Int?,
    enabled: Boolean,
    commentsSelected: Boolean,
) {
    AppTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(BottomAppBarDefaults.containerColor),
            contentAlignment = Alignment.BottomCenter,
        ) {
            CommunityPostBottomBar(
                replyNum = replyNum,
                likeNum = likeNum,
                enabled = enabled,
                commentsSelected = commentsSelected,
                onCommentsClick = {},
                onFireClick = {},
                onHateClick = {},
                onWriteCommentClick = {},
                scrollBehavior = null,
            )
        }
    }
}
