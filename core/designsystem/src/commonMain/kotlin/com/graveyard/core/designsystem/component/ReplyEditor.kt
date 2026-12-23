package com.graveyard.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.requestFocus
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import kotlin.uuid.Uuid
import coil3.compose.AsyncImage
import com.graveyard.core.designsystem.icons.AppIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import yingdilite.core.designsystem.generated.resources.Res
import yingdilite.core.designsystem.generated.resources.reply_editor_add_image
import yingdilite.core.designsystem.generated.resources.reply_editor_attachment_count
import yingdilite.core.designsystem.generated.resources.reply_editor_close
import yingdilite.core.designsystem.generated.resources.reply_editor_show_keyboard
import yingdilite.core.designsystem.generated.resources.reply_editor_input_hint
import yingdilite.core.designsystem.generated.resources.reply_editor_remove_attachment
import yingdilite.core.designsystem.generated.resources.reply_editor_send
import yingdilite.core.designsystem.generated.resources.reply_editor_sticker
import yingdilite.core.designsystem.generated.resources.reply_editor_stickers
import yingdilite.core.designsystem.generated.resources.reply_editor_to_author
import yingdilite.core.designsystem.generated.resources.reply_editor_post_title
import yingdilite.core.designsystem.generated.resources.reply_sticker_pack_tx
import yingdilite.core.designsystem.generated.resources.reply_sticker_pack_ydw
import yingdilite.core.designsystem.generated.resources.ydw_1
import yingdilite.core.designsystem.generated.resources.ydw_2
import yingdilite.core.designsystem.generated.resources.ydw_3
import yingdilite.core.designsystem.generated.resources.ydw_4
import yingdilite.core.designsystem.generated.resources.ydw_5
import yingdilite.core.designsystem.generated.resources.ydw_6
import yingdilite.core.designsystem.generated.resources.ydw_7
import yingdilite.core.designsystem.generated.resources.ydw_8
import yingdilite.core.designsystem.generated.resources.tx_20
import yingdilite.core.designsystem.generated.resources.tx_21
import yingdilite.core.designsystem.generated.resources.tx_2
import yingdilite.core.designsystem.generated.resources.tx_1
import yingdilite.core.designsystem.generated.resources.tx_3
import yingdilite.core.designsystem.generated.resources.tx_13
import yingdilite.core.designsystem.generated.resources.tx_14
import yingdilite.core.designsystem.generated.resources.tx_15

data class ReplyTarget(
    val postId: String,
    val parentId: Long,
    val authorName: String,
    val excerpt: String,
    val imageCount: Int = 0,
    val rootCommentId: Long? = if (parentId == 0L) null else parentId,
)
data class ReplyLocalImage(val bytes: ByteArray, val mimeType: String = "image/*", val sourceKey: String = "")
sealed interface ReplyAttachment {
    val id: String
    data class Local(val image: ReplyLocalImage, override val id: String = Uuid.random().toString()) : ReplyAttachment
    data class Sticker(val item: ReplySticker, override val id: String = Uuid.random().toString()) : ReplyAttachment
}
data class ReplySticker(val packId: String, val id: String, val resource: DrawableResource, val remoteUrl: String)
data class ReplyStickerPack(val id: String, val title: StringResource, val stickers: List<ReplySticker>)

private enum class ReplyEditorInputMode { Text, Stickers }

private val ReplyEditorFallbackAccessoryHeight = 280.dp

val defaultReplyStickerPacks: List<ReplyStickerPack> = listOf(
    ReplyStickerPack("ydw", Res.string.reply_sticker_pack_ydw, listOf(ReplySticker("ydw", "ydw_1", Res.drawable.ydw_1, "https://wspic.iyingdi.cn/expression/ydw/ydw_1.png"), ReplySticker("ydw", "ydw_2", Res.drawable.ydw_2, "https://wspic.iyingdi.cn/expression/ydw/ydw_2.png"), ReplySticker("ydw", "ydw_3", Res.drawable.ydw_3, "https://wspic.iyingdi.cn/expression/ydw/ydw_3.png"), ReplySticker("ydw", "ydw_4", Res.drawable.ydw_4, "https://wspic.iyingdi.cn/expression/ydw/ydw_4.png"), ReplySticker("ydw", "ydw_5", Res.drawable.ydw_5, "https://wspic.iyingdi.cn/expression/ydw/ydw_5.png"), ReplySticker("ydw", "ydw_6", Res.drawable.ydw_6, "https://wspic.iyingdi.cn/expression/ydw/ydw_6.png"), ReplySticker("ydw", "ydw_7", Res.drawable.ydw_7, "https://wspic.iyingdi.cn/expression/ydw/ydw_7.png"), ReplySticker("ydw", "ydw_8", Res.drawable.ydw_8, "https://wspic.iyingdi.cn/expression/ydw/ydw_8.png"))),
    ReplyStickerPack("tx", Res.string.reply_sticker_pack_tx, listOf(ReplySticker("tx", "tx_20", Res.drawable.tx_20, "https://wspic.iyingdi.cn/expression/tx/tx_20.jpg"), ReplySticker("tx", "tx_21", Res.drawable.tx_21, "https://wspic.iyingdi.cn/expression/tx/tx_21.jpg"), ReplySticker("tx", "tx_2", Res.drawable.tx_2, "https://wspic.iyingdi.cn/expression/tx/tx_2.png"), ReplySticker("tx", "tx_1", Res.drawable.tx_1, "https://wspic.iyingdi.cn/expression/tx/tx_1.png"), ReplySticker("tx", "tx_3", Res.drawable.tx_3, "https://wspic.iyingdi.cn/expression/tx/tx_3.png"), ReplySticker("tx", "tx_13", Res.drawable.tx_13, "https://wspic.iyingdi.cn/expression/tx/tx_13.png"), ReplySticker("tx", "tx_14", Res.drawable.tx_14, "https://wspic.iyingdi.cn/expression/tx/tx_14.jpg"), ReplySticker("tx", "tx_15", Res.drawable.tx_15, "https://wspic.iyingdi.cn/expression/tx/tx_15.png"))),
)

@Composable
fun rememberReplyImagePicker(onImagesSelected: (List<ReplyLocalImage>) -> Unit): (Int) -> Unit = platformReplyImagePicker(onImagesSelected)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReplyEditorSheet(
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
    var inputMode by remember { mutableStateOf(ReplyEditorInputMode.Text) }
    var selectedPack by remember { mutableStateOf(0) }
    var lastImeHeightPx by remember { mutableStateOf(0) }
    var lockedAccessoryHeightPx by remember { mutableStateOf(0) }
    var keyboardAccessoryLocked by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val imeHeightPx = WindowInsets.ime.getBottom(density)
    val imeHeightState = rememberUpdatedState(imeHeightPx)
    val picker = key(target.postId, target.parentId) {
        rememberReplyImagePicker { images -> onAddAttachments(images.map { ReplyAttachment.Local(it) }) }
    }
    val remaining = (3 - attachments.size).coerceAtLeast(0)
    val showingStickers = inputMode == ReplyEditorInputMode.Stickers
    val fallbackAccessoryHeightPx = with(density) { ReplyEditorFallbackAccessoryHeight.roundToPx() }
    // Keep the keyboard and sticker panel in one measured slot so switching modes does not move the composer.
    val fallbackOrLastImeHeightPx = lastImeHeightPx.coerceAtLeast(fallbackAccessoryHeightPx)
    val lockedOrFallbackAccessoryHeightPx = lockedAccessoryHeightPx.coerceAtLeast(fallbackOrLastImeHeightPx)
    val accessoryHeightPx = if (inputMode == ReplyEditorInputMode.Stickers || keyboardAccessoryLocked) {
        lockedOrFallbackAccessoryHeightPx
    } else {
        imeHeightPx
    }
    val accessoryHeight = with(density) { accessoryHeightPx.toDp() }
    LaunchedEffect(inputMode) {
        if (inputMode != ReplyEditorInputMode.Text) return@LaunchedEffect
        snapshotFlow { imeHeightState.value }.collectLatest { heightPx ->
            if (heightPx <= 0) return@collectLatest
            delay(120)
            val settledHeightPx = imeHeightState.value
            if (settledHeightPx <= 0) return@collectLatest
            lastImeHeightPx = settledHeightPx
            if (keyboardAccessoryLocked) {
                lockedAccessoryHeightPx = settledHeightPx
                keyboardAccessoryLocked = false
            }
        }
    }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }
    Surface(
        modifier = modifier,
        tonalElevation = 8.dp,
        shadowElevation = 12.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (target.parentId == 0L) stringResource(Res.string.reply_editor_post_title)
                        else stringResource(Res.string.reply_editor_to_author, target.authorName),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (target.excerpt.isNotBlank()) {
                        Text(
                            text = target.excerpt,
                            maxLines = 2,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onDismiss, enabled = !isSending) {
                    Icon(
                        imageVector = AppIcon.Close.imageVector,
                        contentDescription = stringResource(Res.string.reply_editor_close),
                    )
                }
            }

            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                enabled = !isSending,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged {
                        if (it.isFocused) {
                            val returningFromStickers = inputMode == ReplyEditorInputMode.Stickers
                            inputMode = ReplyEditorInputMode.Text
                            if (returningFromStickers) keyboardAccessoryLocked = true
                        }
                    }
                    .heightIn(min = 88.dp, max = 160.dp)
                    .padding(vertical = 8.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                decorationBox = { inner ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                    ) {
                        if (text.isBlank()) {
                            Text(
                                text = stringResource(Res.string.reply_editor_input_hint),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        inner()
                    }
                },
            )
            if (errorMessage != null) {
                Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (attachments.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    attachments.forEach { attachment ->
                        Box(Modifier.size(72.dp).clip(RoundedCornerShape(8.dp))) {
                            when (attachment) {
                                is ReplyAttachment.Local -> AsyncImage(
                                    model = attachment.image.bytes,
                                    contentDescription = null,
                                    modifier = Modifier.size(72.dp),
                                    contentScale = ContentScale.Crop,
                                )
                                is ReplyAttachment.Sticker -> Image(
                                    painter = painterResource(attachment.item.resource),
                                    contentDescription = stringResource(Res.string.reply_editor_sticker, attachment.item.id),
                                    modifier = Modifier.size(72.dp),
                                    contentScale = ContentScale.Crop,
                                )
                            }
                            IconButton(
                                onClick = { onRemoveAttachment(attachment) },
                                enabled = !isSending,
                                modifier = Modifier.align(Alignment.TopEnd).size(28.dp),
                            ) {
                                Icon(
                                    imageVector = AppIcon.Close.imageVector,
                                    contentDescription = stringResource(Res.string.reply_editor_remove_attachment),
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { if (remaining > 0) picker(remaining) },
                    enabled = !isSending && remaining > 0,
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Icon(
                        imageVector = AppIcon.Image.imageVector,
                        contentDescription = stringResource(Res.string.reply_editor_add_image),
                        modifier = Modifier.size(24.dp),
                    )
                }
                IconButton(
                    enabled = !isSending,
                    onClick = {
                        if (inputMode == ReplyEditorInputMode.Stickers) {
                            inputMode = ReplyEditorInputMode.Text
                            keyboardAccessoryLocked = true
                            focusRequester.requestFocus()
                            keyboardController?.show()
                        } else {
                            lockedAccessoryHeightPx = imeHeightPx
                                .takeIf { it > 0 }
                                ?: lastImeHeightPx.coerceAtLeast(fallbackAccessoryHeightPx)
                            inputMode = ReplyEditorInputMode.Stickers
                            keyboardAccessoryLocked = true
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        }
                    },
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (showingStickers) MaterialTheme.colorScheme.inversePrimary else Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Icon(
                        imageVector = if (showingStickers) AppIcon.Keyboard.imageVector else AppIcon.Sticker.imageVector,
                        contentDescription = stringResource(
                            if (showingStickers) Res.string.reply_editor_show_keyboard else Res.string.reply_editor_stickers,
                        ),
                        modifier = Modifier.size(24.dp),
                    )
                }
                Box(
                    modifier = Modifier.widthIn(min = 48.dp).heightIn(min = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.reply_editor_attachment_count, attachments.size),
                        modifier = Modifier.padding(horizontal = 12.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onSend,
                    enabled = text.isNotBlank() && !isSending,
                ) {
                    if (isSending) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text(stringResource(Res.string.reply_editor_send))
                }
            }
            if (inputMode == ReplyEditorInputMode.Stickers) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(accessoryHeight),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 10.dp),
                    ) {
                        stickerPacks.getOrNull(selectedPack)?.stickers?.forEach { sticker ->
                            Image(
                                painter = painterResource(sticker.resource),
                                contentDescription = stringResource(Res.string.reply_editor_sticker, sticker.id),
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !isSending && remaining > 0) {
                                        onAddAttachments(listOf(ReplyAttachment.Sticker(sticker)))
                                    },
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()).fillMaxWidth()) {
                        stickerPacks.forEachIndexed { index, pack ->
                            Tab(
                                selected = selectedPack == index,
                                enabled = !isSending,
                                onClick = { selectedPack = index },
                                text = { Text(stringResource(pack.title)) },
                            )
                        }
                    }
                }
            } else if (accessoryHeightPx > 0) {
                Spacer(Modifier.fillMaxWidth().height(accessoryHeight))
            }
        }
    }
}
