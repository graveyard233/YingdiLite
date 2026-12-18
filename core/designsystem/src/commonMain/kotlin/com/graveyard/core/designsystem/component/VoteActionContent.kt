package com.graveyard.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.icons.AppIcon

/**
 * 带数量的投票动作内容（图标 + 数量），供文章底部栏与社区底部栏共用。
 *
 * [voteCoolingDown] 期间先以 [disabledTint] 画出未生效的样子，
 * 再按 [cooldownProgress] 从下往上揭示 [activeTint]，表示服务端状态已追上本地点击。
 */
@Composable
fun RowScope.CountActionContent(
    icon: AppIcon,
    count: String,
    tint: Color = LocalContentColor.current,
    countTint: Color = LocalContentColor.current,
    voteCoolingDown: Boolean = false,
    cooldownProgress: () -> Float = { 1f },
    activeTint: Color = tint,
    disabledTint: Color = activeTint.copy(alpha = activeTint.alpha * 0.38f),
) {
    if (!voteCoolingDown) {
        CountActionLabel(icon = icon, count = count, tint = tint, countTint = countTint)
        return
    }
    Box(Modifier.weight(1f, fill = false)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CountActionLabel(icon = icon, count = count, tint = disabledTint, countTint = disabledTint)
        }
        Row(
            modifier = Modifier
                .matchParentSize()
                .clearAndSetSemantics {}
                .voteCooldownReveal(cooldownProgress),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CountActionLabel(icon = icon, count = count, tint = activeTint, countTint = activeTint)
        }
    }
}

@Composable
private fun RowScope.CountActionLabel(
    icon: AppIcon,
    count: String,
    tint: Color,
    countTint: Color,
) {
    Icon(icon.imageVector, null, Modifier.size(24.dp), tint = tint)
    Spacer(Modifier.width(4.dp))
    Text(
        text = count,
        color = countTint,
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f, fill = false).clearAndSetSemantics {},
    )
}

/** 与 [CountActionContent] 同一套冷却表现的纯图标版本，用于点踩这类不带数量的动作。 */
@Composable
fun VoteCooldownIcon(
    icon: AppIcon,
    isCoolingDown: Boolean,
    progress: () -> Float,
    activeTint: Color,
    disabledTint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val iconModifier = modifier.size(24.dp)
    if (!isCoolingDown) {
        Icon(icon.imageVector, contentDescription, iconModifier)
        return
    }
    Box(iconModifier) {
        Icon(icon.imageVector, contentDescription, Modifier.fillMaxSize(), tint = disabledTint)
        Icon(
            imageVector = icon.imageVector,
            contentDescription = null,
            modifier = Modifier.fillMaxSize().voteCooldownReveal(progress),
            tint = activeTint,
        )
    }
}

// Read progress only during drawing so animation frames do not recompose or measure the content.
private fun Modifier.voteCooldownReveal(progress: () -> Float): Modifier = drawWithContent {
    val visibleFraction = progress().coerceIn(0f, 1f)
    if (visibleFraction > 0f) {
        clipRect(bottom = size.height * visibleFraction) {
            this@drawWithContent.drawContent()
        }
    }
}
