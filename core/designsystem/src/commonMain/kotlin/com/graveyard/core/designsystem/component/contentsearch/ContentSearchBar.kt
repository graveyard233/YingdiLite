package com.graveyard.core.designsystem.component.contentsearch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.icons.AppIcon
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import yingdilite.core.designsystem.generated.resources.*

val ContentSearchBarHeight = 56.dp

/** 关闭操作由宿主叠加时传入空的 onClose，栏内会为它留出触控区。 */
@Composable
fun ContentSearchBar(
    search: ContentSearchState,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focusReady: Boolean = true,
    progress: Float = 1f,
    hint: String = stringResource(Res.string.content_search_hint),
    morphInput: Boolean = false,
    onInputWidth: (Int) -> Unit = {},
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val colors = MaterialTheme.colorScheme
    val display = search.display
    val reveal = ((progress - .4f) / .6f).coerceIn(0f, 1f)
    val fieldColor = if (!morphInput || progress >= 1f) colors.surfaceContainerLow else Color.Transparent
    val canMove = enabled && !search.pending && search.count > 1
    LaunchedEffect(focusReady, search.active) {
        if (focusReady && search.active && enabled) {
            focus.requestFocus()
            keyboard?.show()
        }
    }
    fun move(direction: Int) {
        keyboard?.hide()
        search.move(direction)
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val compact = maxWidth < 360.dp || LocalDensity.current.fontScale > 1.3f
        Row(
            Modifier.widthIn(max = 406.dp).fillMaxWidth().heightIn(min = ContentSearchBarHeight)
                .padding(horizontal = if (compact) 8.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val field = Modifier.weight(1f).onSizeChanged { onInputWidth(it.width) }
                .graphicsLayer { alpha = reveal }
                .background(fieldColor, RoundedCornerShape(16.dp))
                .heightIn(min = 44.dp).padding(horizontal = 12.dp, vertical = 6.dp)
            val decoration: @Composable (@Composable () -> Unit) -> Unit = { inner ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!compact) {
                        Icon(AppIcon.Search.imageVector, null, Modifier.size(20.dp), tint = colors.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (display.input.text.isEmpty()) Text(
                            hint, color = colors.onSurfaceVariant, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge,
                        )
                        inner()
                    }
                }
            }
            val style = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface)
            if (search.active) BasicTextField(
                value = display.input,
                onValueChange = search::edit,
                enabled = enabled,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    search.submit()
                    keyboard?.hide()
                }),
                textStyle = style,
                cursorBrush = SolidColor(colors.primary),
                modifier = field.focusRequester(focus).semantics { contentDescription = hint },
                decorationBox = decoration,
            ) else {
                // 退出帧只绘制内容，触摸直接交给下方已经恢复的普通底栏。
                Box(field, contentAlignment = Alignment.CenterStart) {
                    decoration { Text(display.input.text, style = style, maxLines = 1, overflow = TextOverflow.Clip) }
                }
            }
            Row(Modifier.contentSearchActionFade(reveal), verticalAlignment = Alignment.CenterVertically) {
                MatchCounter(display)
                SearchAction(search.active, canMove, { move(-1) }) {
                    Icon(AppIcon.ExpandMore.imageVector, stringResource(Res.string.content_search_previous), Modifier.rotate(180f))
                }
                SearchAction(search.active, canMove, { move(1) }) {
                    Icon(AppIcon.ExpandMore.imageVector, stringResource(Res.string.content_search_next))
                }
                if (onClose != null) SearchAction(search.active, enabled, onClose) {
                    Icon(AppIcon.Close.imageVector, stringResource(Res.string.content_search_close))
                }
            }
            if (onClose == null) Spacer(Modifier.width(48.dp))
        }
    }
}

@Composable
private fun SearchAction(active: Boolean, enabled: Boolean, onClick: () -> Unit, icon: @Composable () -> Unit) {
    if (active) {
        IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp), content = icon)
    } else {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { icon() }
    }
}

@Composable
private fun MatchCounter(search: ContentSearchState.Display) {
    var showProgress by remember(search.pending) { mutableStateOf(false) }
    LaunchedEffect(search.pending) {
        if (search.pending) {
            delay(300)
            showProgress = true
        }
    }
    Box(Modifier.widthIn(min = 56.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
        when {
            !search.hasQuery -> Unit
            showProgress -> CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            search.pending -> Unit
            search.count == 0 -> Text(stringResource(Res.string.content_search_empty), style = MaterialTheme.typography.labelMedium)
            else -> {
                val number = search.index + 1
                val description = stringResource(Res.string.content_search_position, number, search.count)
                Text(
                    "$number/${search.count}", style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                )
            }
        }
    }
}
