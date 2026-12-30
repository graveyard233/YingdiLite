package com.graveyard.core.designsystem.component.comment

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import com.graveyard.core.designsystem.component.AuthorLevelBadge
import com.graveyard.core.designsystem.component.AuthorNameLine
import com.graveyard.core.designsystem.icons.AppIcon
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.jetbrains.compose.resources.stringResource
import yingdilite.core.designsystem.generated.resources.Res
import yingdilite.core.designsystem.generated.resources.comment_avatar
import yingdilite.core.designsystem.generated.resources.comment_collapse
import yingdilite.core.designsystem.generated.resources.comment_deleted
import yingdilite.core.designsystem.generated.resources.comment_dislike
import yingdilite.core.designsystem.generated.resources.comment_dislike_count
import yingdilite.core.designsystem.generated.resources.comment_expand
import yingdilite.core.designsystem.generated.resources.comment_like
import yingdilite.core.designsystem.generated.resources.comment_like_count
import yingdilite.core.designsystem.generated.resources.comment_manager
import yingdilite.core.designsystem.generated.resources.comment_more
import yingdilite.core.designsystem.generated.resources.comment_reply
import yingdilite.core.designsystem.generated.resources.comment_reply_to
import yingdilite.core.designsystem.generated.resources.comment_view_all_replies
import yingdilite.core.designsystem.generated.resources.comment_view_image

private const val ReplyPreviewLimit = 3
private const val CollapsedCommentLines = 5

/**
 * 评论列表中的一条主评论及其回复预览。
 *
 * 传入 [actions] 为 null 时只渲染评论内容和图片，不渲染操作栏与“更多”按钮；
 * 回复区域由 [showReplies] 单独控制，便于业务层在尚未接入完整交互时复用同一套样式。
 */
@Composable
fun CommentItem(
    thread: CommentThreadUi,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    actions: CommentItemActions?,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    showReplies: Boolean = true,
    voteStates: Map<Long, CommentVoteVisualState> = emptyMap(),
    blockedUserIds: Set<Long> = emptySet(),
    pendingUnblockUserIds: Set<Long> = emptySet(),
    onUnblockUser: ((Long) -> Unit)? = null,
) {
    val comment = thread.mainComment
    val replies = if (showReplies) thread.replies.take(ReplyPreviewLimit) else emptyList()
    val replyCount = if (showReplies) maxOf(comment.replyNum, thread.replies.size) else 0
    val needShowReply = replyCount > 0
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = if (needShowReply) 8.dp else 0.dp),
        ) {
            CommentBody(
                comment, comment.id, thread.isManager, true, true,
                onImageClick, actions, voteStates,
                isBlocked = comment.author.id in blockedUserIds,
                unblockPending = comment.author.id in pendingUnblockUserIds,
                onUnblockUser = onUnblockUser,
            )
            if (needShowReply) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .padding(top = if (comment.author.id in blockedUserIds) 8.dp else 0.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 10.dp),
                ) {
                    replies.forEachIndexed { index, reply ->
                        if (index > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                        ReplyPreview(
                            reply, comment.id, onImageClick, actions, voteStates,
                            isBlocked = reply.author.id in blockedUserIds,
                            unblockPending = reply.author.id in pendingUnblockUserIds,
                            onUnblockUser = onUnblockUser,
                        )
                    }
                    if (actions != null && replyCount > replies.size) {
                        val onViewReplies = actions.onViewReplies
                        TextButton(
                            onClick = { onViewReplies?.invoke(comment.id) },
                            enabled = onViewReplies != null,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.comment_view_all_replies, replyCount),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** 回复列表中单独展示的一条评论。 */
@Composable
fun CommentThreadItem(
    comment: CommentUi,
    parentCommentId: Long,
    isManager: Boolean,
    isRoot: Boolean,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    actions: CommentItemActions?,
    voteStates: Map<Long, CommentVoteVisualState> = emptyMap(),
    blockedUserIds: Set<Long> = emptySet(),
    pendingUnblockUserIds: Set<Long> = emptySet(),
    onUnblockUser: ((Long) -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp)) {
            CommentBody(
                comment, parentCommentId, isManager, isRoot, isRoot,
                onImageClick, actions, voteStates,
                isBlocked = comment.author.id in blockedUserIds,
                unblockPending = comment.author.id in pendingUnblockUserIds,
                onUnblockUser = onUnblockUser,
            )
        }
        if (!isRoot) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun CommentBody(
    comment: CommentUi,
    parentCommentId: Long,
    isManager: Boolean,
    showLevel: Boolean,
    collapsible: Boolean,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    actions: CommentItemActions?,
    voteStates: Map<Long, CommentVoteVisualState>,
    isBlocked: Boolean = false,
    unblockPending: Boolean = false,
    onUnblockUser: ((Long) -> Unit)? = null,
) {
    if (isBlocked) {
        BlockedCommentContent(comment.author.id, comment.author.username, unblockPending, onUnblockUser)
        return
    }
    val onMoreClicked: (() -> Unit)? = actions?.onMoreClicked?.let { more ->
        { more(comment.id, parentCommentId) }
    }
    CommentItemHeader(
        comment, isManager, showLevel = showLevel, onMoreClicked = onMoreClicked,
        moreEnabled = actions?.canOpenMenu(comment) == true,
    )
    CommentItemContent(comment, Modifier.padding(top = 6.dp), collapsible = collapsible)
    if (!comment.isDeleted) {
        CommentItemImages(comment.imageUrls, onImageClick)
        if (actions != null) {
            CommentActions(comment, parentCommentId, actions, voteStates = voteStates)
        }
    }
}

@Composable
private fun ReplyPreview(
    comment: CommentUi,
    parentCommentId: Long,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    actions: CommentItemActions?,
    voteStates: Map<Long, CommentVoteVisualState>,
    isBlocked: Boolean = false,
    unblockPending: Boolean = false,
    onUnblockUser: ((Long) -> Unit)? = null,
) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        if (isBlocked) {
            BlockedCommentContent(comment.author.id, comment.author.username, unblockPending, onUnblockUser, compact = true)
            return@Column
        }
        ReplyContent(comment)
        if (!comment.isDeleted) {
            CommentItemImages(comment.imageUrls, onImageClick, compact = true)
        }
        if (actions != null) {
            ReplyFooter(comment, parentCommentId, actions, voteStates)
        }
    }
}

/** 评论项的作者信息行，也供业务层组合临时评论项样式时复用。 */
@Composable
fun CommentItemHeader(
    comment: CommentUi,
    isManager: Boolean,
    onMoreClicked: (() -> Unit)?,
    showLevel: Boolean = true,
    moreEnabled: Boolean = true,
) {
    val author = comment.author
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CommentAvatar(author, 40.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            AuthorNameLine(
                // Reply rows hide level, so they hide badges as well.
                badges = if (showLevel) author.badges else emptyList(),
                modifier = Modifier.fillMaxWidth(),
                tags = {
                    if (showLevel) {
                        AuthorLevelBadge(level = author.level)
                    }
                    if (isManager) {
                        Text(
                            text = stringResource(Res.string.comment_manager),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                },
            ) {
                Text(
                    text = author.username.ifBlank { "—" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            CommentMetadataText(AnnotatedString(comment.metadataText))
        }
        if (onMoreClicked != null) CommentIconButton(
            icon = AppIcon.MoreVert,
            label = stringResource(Res.string.comment_more),
            onClick = onMoreClicked,
            enabled = moreEnabled,
        )
    }
}

@Composable
private fun CommentAvatar(author: CommentAuthorUi, size: Dp) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (author.avatarUrl.isNotBlank()) {
            AsyncImage(
                model = author.avatarUrl,
                contentDescription = stringResource(Res.string.comment_avatar, author.username),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = author.username.take(1).ifBlank { "?" },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

@Composable
private fun ReplyContent(comment: CommentUi) {
    val deleted = comment.isDeleted
    val avatarDescription = stringResource(Res.string.comment_avatar, comment.author.username)
    val deletedText = stringResource(Res.string.comment_deleted)
    val receiver = if (comment.receiverName.isNotBlank()) {
        stringResource(Res.string.comment_reply_to, comment.receiverName)
    } else ""
    val nicknameStyle = MaterialTheme.typography.labelLarge.toSpanStyle().copy(fontWeight = FontWeight.SemiBold)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val primary = MaterialTheme.colorScheme.primary
    val text = buildAnnotatedString {
        appendInlineContent("avatar", avatarDescription)
        withStyle(nicknameStyle) { append(comment.author.username.ifBlank { "—" }) }
        append(": ")
        if (deleted) {
            withStyle(SpanStyle(color = muted)) { append(deletedText) }
        } else {
            if (receiver.isNotBlank()) {
                withStyle(SpanStyle(color = primary)) { append(receiver) }
                if (comment.content.isNotBlank()) append(" ")
            }
            append(comment.content)
        }
    }
    val density = LocalDensity.current
    // Convert dp to sp so font scaling does not enlarge the inline avatar or its gap.
    val avatarPlaceholder = with(density) {
        Placeholder(width = 30.dp.toSp(), height = 24.dp.toSp(), placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter)
    }
    SelectionContainer {
        Text(
            text = text,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            inlineContent = mapOf("avatar" to InlineTextContent(avatarPlaceholder) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                    CommentAvatar(comment.author, 24.dp)
                }
            }),
        )
    }
}

/** 评论正文，包含删除占位、回复对象前缀和折叠/展开。 */
@Composable
fun CommentItemContent(comment: CommentUi, modifier: Modifier = Modifier, collapsible: Boolean = true) {
    if (comment.isDeleted) {
        Text(
            text = stringResource(Res.string.comment_deleted),
            modifier = modifier,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        val receiver = if (comment.receiverName.isNotBlank()) {
            stringResource(Res.string.comment_reply_to, comment.receiverName)
        } else ""
        val primary = MaterialTheme.colorScheme.primary
        val text = remember(receiver, comment.content, primary) {
            buildAnnotatedString {
                if (receiver.isNotBlank()) {
                    withStyle(SpanStyle(color = primary)) { append(receiver) }
                    if (comment.content.isNotBlank()) append(" ")
                }
                append(comment.content)
            }
        }
        if (text.isNotBlank()) {
            var expanded by rememberSaveable(comment.id, comment.content, comment.receiverName) { mutableStateOf(false) }
            var canExpand by remember(text) { mutableStateOf(false) }
            Column(modifier = modifier) {
                SelectionContainer {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = if (!collapsible || expanded) Int.MAX_VALUE else CollapsedCommentLines,
                        overflow = TextOverflow.Ellipsis,
                        onTextLayout = { layout ->
                            // Expanded layouts must not erase the collapsed overflow state.
                            if (!expanded) canExpand = layout.hasVisualOverflow
                        },
                    )
                }
                if (collapsible && (expanded || canExpand)) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Text(stringResource(if (expanded) Res.string.comment_collapse else Res.string.comment_expand))
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentMetadataText(metadata: AnnotatedString, modifier: Modifier = Modifier) {
    if (metadata.isBlank()) return
    Text(
        text = metadata,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ReplyFooter(
    comment: CommentUi,
    parentCommentId: Long,
    actions: CommentItemActions,
    voteStates: Map<Long, CommentVoteVisualState>,
) {
    val metadata = AnnotatedString(comment.metadataText)
    val deleted = comment.isDeleted
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val countStyle = MaterialTheme.typography.labelMedium
    val metadataStyle = MaterialTheme.typography.bodySmall
    val voteState = voteStates[comment.id]
    val likeCount = voteState?.likeNum ?: comment.likeNum
    val hateCount = voteState?.hateNum ?: comment.hateNum
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val countWidths = listOf(likeCount, hateCount).map { count ->
            val textWidth = if (count > 0) {
                with(density) { textMeasurer.measure(AnnotatedString(count.toString()), countStyle).size.width.toDp() }
            } else 0.dp
            maxOf(48.dp, 12.dp + 20.dp + (if (count > 0) 4.dp + textWidth else 0.dp))
        }
        val actionsWidth = minOf(maxWidth, if (deleted) 48.dp else 96.dp + countWidths[0] + countWidths[1])
        val metadataWidth = with(density) {
            textMeasurer.measure(metadata, metadataStyle, maxLines = 1).size.width.toDp()
        }
        if (metadataWidth + 8.dp + actionsWidth <= maxWidth) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CommentMetadataText(metadata, Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                CommentActions(
                    comment, parentCommentId, actions,
                    modifier = Modifier.width(actionsWidth),
                    voteStates = voteStates,
                    onMoreClicked = actions.onMoreClicked,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CommentMetadataText(metadata)
                CommentActions(
                    comment, parentCommentId, actions,
                    voteStates = voteStates,
                    onMoreClicked = actions.onMoreClicked,
                )
            }
        }
    }
}

/** 评论图片网格，供评论项和业务层临时组合样式时复用。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommentItemImages(
    imageUrls: List<String>,
    onImageClick: (urls: List<String>, index: Int) -> Unit,
    compact: Boolean = false,
) {
    if (imageUrls.isEmpty()) return
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        val spacing = if (compact) 6.dp else 8.dp
        val imageWidth = if (compact) {
            minOf(maxWidth, 72.dp)
        } else {
            minOf(104.dp, ((maxWidth - spacing * 2) / 3).coerceAtLeast(0.dp))
        }
        val imageHeight = if (compact) 56.dp else imageWidth
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            imageUrls.forEachIndexed { index, url ->
                CommentItemImage(
                    url = url,
                    imageDescription = stringResource(Res.string.comment_view_image, index + 1),
                    onClick = { onImageClick(imageUrls, index) },
                    modifier = Modifier.size(imageWidth, imageHeight),
                )
            }
        }
    }
}

@Composable
private fun CommentItemImage(
    url: String,
    imageDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .semantics(mergeDescendants = true) { contentDescription = imageDescription }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isBlank()) {
            ImagePlaceholder()
        } else {
            SubcomposeAsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { ImagePlaceholder() },
                error = { ImagePlaceholder() },
            )
        }
    }
}

@Composable
private fun ImagePlaceholder() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(
            AppIcon.Image.imageVector,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        )
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun CommentActions(
    comment: CommentUi,
    parentCommentId: Long,
    actions: CommentItemActions,
    modifier: Modifier = Modifier,
    voteStates: Map<Long, CommentVoteVisualState> = emptyMap(),
    onMoreClicked: ((commentId: Long, parentCommentId: Long) -> Unit)? = null,
) {
    val voteState = voteStates[comment.id]
    val liked = voteState?.liked ?: comment.liked
    val disliked = voteState?.disliked ?: comment.disliked
    val voteEnabled = actions.voteEnabled && comment.id > 0
    val likeAllowed = !disliked
    val dislikeAllowed = !liked
    val likeNum = voteState?.likeNum ?: comment.likeNum
    val hateNum = voteState?.hateNum ?: comment.hateNum
    val pending = voteState?.isPending == true
    val coolingDown = voteState?.isCoolingDown == true
    val cooldownDeadline = voteState?.cooldownUntilMillis ?: 0L
    val cooldownProgress = remember(comment.id, cooldownDeadline) { Animatable(if (coolingDown) 0f else 1f) }
    LaunchedEffect(cooldownDeadline) {
        if (cooldownDeadline > 0L) {
            val remaining = (cooldownDeadline - Clock.System.now().toEpochMilliseconds()).coerceAtLeast(0L)
            cooldownProgress.snapTo(0f)
            if (remaining > 0L) cooldownProgress.animateTo(1f, tween(remaining.toInt()))
        } else cooldownProgress.snapTo(1f)
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val fixedActionsWidth = if (onMoreClicked != null) 96.dp else 48.dp
        val maxVoteWidth = maxOf(48.dp, (maxWidth - fixedActionsWidth) / 2)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (!comment.isDeleted) {
                CommentIconButton(
                    icon = AppIcon.Reply,
                    label = stringResource(Res.string.comment_reply),
                    onClick = { actions.onReplyClick(comment.id, parentCommentId) },
                    enabled = actions.replyEnabled,
                )
                Spacer(Modifier.weight(1f))
                CommentAction(
                    modifier = Modifier.widthIn(max = maxVoteWidth),
                    icon = if (liked) AppIcon.FireFill else AppIcon.Fire,
                    count = likeNum,
                    label = stringResource(Res.string.comment_like),
                    countLabel = stringResource(Res.string.comment_like_count, likeNum.toString()),
                    onClick = { actions.onLikeClicked(comment.id, parentCommentId) },
                    selected = liked,
                    tint = if (liked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    enabled = voteEnabled && !pending && !coolingDown && likeAllowed,
                    coolingDown = coolingDown && likeAllowed,
                    cooldownProgress = { cooldownProgress.value },
                )
                CommentAction(
                    modifier = Modifier.widthIn(max = maxVoteWidth),
                    icon = if (disliked) AppIcon.ThumbDownFill else AppIcon.ThumbDown,
                    count = hateNum,
                    label = stringResource(Res.string.comment_dislike),
                    countLabel = stringResource(Res.string.comment_dislike_count, hateNum.toString()),
                    onClick = { actions.onDislikeClicked(comment.id, parentCommentId) },
                    selected = disliked,
                    enabled = voteEnabled && !pending && !coolingDown && dislikeAllowed,
                    coolingDown = coolingDown && dislikeAllowed,
                    cooldownProgress = { cooldownProgress.value },
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            onMoreClicked?.let { onMoreClick ->
                CommentIconButton(
                    icon = AppIcon.MoreVert,
                    label = stringResource(Res.string.comment_more),
                    onClick = { onMoreClick(comment.id, parentCommentId) },
                    enabled = actions.canOpenMenu(comment),
                )
            }
        }
    }
}

@Composable
private fun CommentAction(
    icon: AppIcon,
    count: Int,
    label: String,
    countLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
    coolingDown: Boolean = false,
    cooldownProgress: () -> Float = { 1f },
) {
    val disabledTint = tint.copy(alpha = tint.alpha * 0.38f)
    CommentTooltip(label) {
        TextButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.widthIn(min = 48.dp).heightIn(min = 48.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "$label, $countLabel"
                    this.selected = selected
                },
            colors = ButtonDefaults.textButtonColors(
                contentColor = tint,
                disabledContentColor = disabledTint,
            ),
            contentPadding = PaddingValues(horizontal = 6.dp),
        ) {
            if (coolingDown) Box {
                CommentActionContent(icon, count, disabledTint)
                CommentActionContent(
                    icon, count, tint,
                    Modifier.matchParentSize().drawWithContent {
                        val fraction = cooldownProgress().coerceIn(0f, 1f)
                        if (fraction > 0f) clipRect(bottom = size.height * fraction) { this@drawWithContent.drawContent() }
                    },
                )
            } else CommentActionContent(icon, count, if (enabled) tint else disabledTint)
        }
    }
}

@Composable
private fun CommentActionContent(icon: AppIcon, count: Int, tint: Color, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon.imageVector, contentDescription = null, modifier = Modifier.size(20.dp), tint = tint)
        if (count > 0) {
            Spacer(Modifier.width(4.dp))
            Text(
                text = count.toString(),
                modifier = Modifier.clearAndSetSemantics {},
                color = tint,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CommentIconButton(
    icon: AppIcon,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    CommentTooltip(label) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
        ) {
            Icon(icon.imageVector, contentDescription = label, modifier = Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentTooltip(label: String, content: @Composable () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            positioning = TooltipAnchorPosition.Above,
        ),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        content()
    }
}
