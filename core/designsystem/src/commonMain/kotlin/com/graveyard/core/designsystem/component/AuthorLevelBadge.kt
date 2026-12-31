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
 * 配色按 Material 3 的容器色角色组织：保留 1–7 档色相递进，按等级段取一档经 HctSolver 校准的 tone 对：
 * 浅色主题用 tone 90 容器 + tone 30 文字，深色主题用 tone 30 容器 + tone 90 文字，
 * 亮暗互为镜像，对比度由 tone 差保证，在四套主题色板下均均衡可读。
 *
 * 尺寸仍为 `labelSmall` + `extraSmall` 圆角 + 5×1dp 内边距，避免改变既有作者行排版。
 *
 * [level] <= 0 表示等级未知（见 `Author.level`），此时不渲染任何内容。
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

// 1..7 档 HCT 校准色值（顺序：1-5 / 6-10 / 11-15 / 16-20 / 21-30 / 31-40 / 41+）。
// 亮色 T90 容器 / T30 文字；暗色 T30 容器 / T90 文字，互为镜像。模板侧通过 `levelBadgeRoles()` 复用同一份色板。
internal val LevelBadgeLightTones = listOf(
    Color(0xFFDAE3F3) to Color(0xFF3E4754), // Tier 1: 初阶灰蓝 (H=254°, C=13)
    Color(0xFFA2F3CE) to Color(0xFF00513A), // Tier 2: 林境翠青 (H=168°, C=38)
    Color(0xFFC1E8FF) to Color(0xFF004D67), // Tier 3: 冰川天青 (H=232°, C=42)
    Color(0xFFD1E4FF) to Color(0xFF00497D), // Tier 4: 营火蔚蓝 (H=254°, C=56)
    Color(0xFFE1E0FF) to Color(0xFF383B98), // Tier 5: 奥术靛紫 (H=284°, C=52)
    Color(0xFFFFDDBA) to Color(0xFF673D00), // Tier 6: 流金琥珀 (H=68°, C=44)
    Color(0xFFFFDAD2) to Color(0xFF872107), // Tier 7: 余烬炽红 (H=32°, C=62)
)

internal val LevelBadgeDarkTones = listOf(
    Color(0xFF3E4754) to Color(0xFFDAE3F3), // Tier 1: 初阶灰蓝 (H=254°, C=13)
    Color(0xFF00513A) to Color(0xFFA2F3CE), // Tier 2: 林境翠青 (H=168°, C=38)
    Color(0xFF004D67) to Color(0xFFC1E8FF), // Tier 3: 冰川天青 (H=232°, C=42)
    Color(0xFF00497D) to Color(0xFFD1E4FF), // Tier 4: 营火蔚蓝 (H=254°, C=56)
    Color(0xFF383B98) to Color(0xFFE1E0FF), // Tier 5: 奥术靛紫 (H=284°, C=52)
    Color(0xFF673D00) to Color(0xFFFFDDBA), // Tier 6: 流金琥珀 (H=68°, C=44)
    Color(0xFF872107) to Color(0xFFFFDAD2), // Tier 7: 余烬炽红 (H=32°, C=62)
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
