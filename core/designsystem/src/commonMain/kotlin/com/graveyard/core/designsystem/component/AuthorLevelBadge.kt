package com.graveyard.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import yingdilite.core.designsystem.generated.resources.Res
import yingdilite.core.designsystem.generated.resources.author_level_label
import yingdilite.core.designsystem.generated.resources.author_level_value

/**
 * 作者等级徽章：`Lv.N` 小胶囊标签。
 *
 * 配色按 Material 3 的容器色角色组织：色相取自站点的 7 档徽章色
 * （见 `.docs/level/level-badge-bg-reverse.md`），按等级段取一档 tone 对：
 * 浅色主题用 tone 90 容器 + tone 10 文字，深色主题用 tone 30 容器 + tone 90 文字，
 * 对比度由 tone 差保证，不随动态取色变化。
 *
 * 尺寸仍为 `labelSmall` + `extraSmall` 圆角 + 5×1dp 内边距，避免改变既有作者行排版。
 *
 * [level] <= 0 表示等级未知（见 `NewsAuthor.level`），此时不渲染任何内容。
 */
@Composable
fun AuthorLevelBadge(
    level: Int,
    modifier: Modifier = Modifier,
) {
    if (level <= 0) return
    val text = stringResource(Res.string.author_level_value, level)
    // semantics 闭包不是 @Composable 上下文，无障碍文案需先在此处解析。
    val description = stringResource(Res.string.author_level_label, level)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val (background, content) = levelBadgeTone(level, isDark)
    Text(
        text = text,
        modifier = modifier
            .background(background, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 5.dp, vertical = 1.dp)
            .semantics { contentDescription = description },
        style = MaterialTheme.typography.labelSmall,
        color = content,
        maxLines = 1,
    )
}

// 7 档容器色对，顺序：1-5 / 6-10 / 11-15 / 16-20 / 21-30 / 31-40 / 41+。
// 浅色主题：容器 tone 90 + 文字 tone 10。模板侧通过 `levelBadgeRoles()` 复用同一份色板。
internal val LevelBadgeLightTones = listOf(
    Color(0xFFE7DDFF) to Color(0xFF21005D),
    Color(0xFFDBE2FF) to Color(0xFF00174A),
    Color(0xFFC3E8F9) to Color(0xFF001F29),
    Color(0xFFB9F0DA) to Color(0xFF00382A),
    Color(0xFFF8E3AA) to Color(0xFF3B2F00),
    Color(0xFFFFDBC8) to Color(0xFF3B0A00),
    Color(0xFFFFDAD5) to Color(0xFF410100),
)

// 深色主题：容器 tone 30 + 文字 tone 90。
internal val LevelBadgeDarkTones = listOf(
    Color(0xFF443091) to Color(0xFFE7DDFF),
    Color(0xFF1B3A8F) to Color(0xFFDBE2FF),
    Color(0xFF004B61) to Color(0xFFC3E8F9),
    Color(0xFF00513D) to Color(0xFFB9F0DA),
    Color(0xFF584300) to Color(0xFFF8E3AA),
    Color(0xFF703000) to Color(0xFFFFDBC8),
    Color(0xFF93000A) to Color(0xFFFFDAD5),
)

/** 按等级段返回徽章容器的底色与文字色，边界与原站 `getLevelImg` 一致。 */
private fun levelBadgeTone(level: Int, isDark: Boolean): Pair<Color, Color> {
    val index = when {
        level <= 5 -> 0
        level <= 10 -> 1
        level <= 15 -> 2
        level <= 20 -> 3
        level <= 30 -> 4
        level <= 40 -> 5
        else -> 6
    }
    return if (isDark) LevelBadgeDarkTones[index] else LevelBadgeLightTones[index]
}
