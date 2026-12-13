package com.graveyard.feature.community.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.intl.Locale
import com.graveyard.core.data.result.DataError
import com.graveyard.core.data.result.DataException
import com.graveyard.core.model.card.Game
import com.graveyard.core.model.community.CommunityDeckSummary
import org.jetbrains.compose.resources.stringResource
import yingdilite.feature.community.generated.resources.Res
import yingdilite.feature.community.generated.resources.community_class_death_knight
import yingdilite.feature.community.generated.resources.community_class_demon_hunter
import yingdilite.feature.community.generated.resources.community_class_druid
import yingdilite.feature.community.generated.resources.community_class_hunter
import yingdilite.feature.community.generated.resources.community_class_mage
import yingdilite.feature.community.generated.resources.community_class_neutral
import yingdilite.feature.community.generated.resources.community_class_paladin
import yingdilite.feature.community.generated.resources.community_class_priest
import yingdilite.feature.community.generated.resources.community_class_rogue
import yingdilite.feature.community.generated.resources.community_class_shaman
import yingdilite.feature.community.generated.resources.community_class_warlock
import yingdilite.feature.community.generated.resources.community_class_warrior
import yingdilite.feature.community.generated.resources.community_count_ten_thousand
import yingdilite.feature.community.generated.resources.community_error_business
import yingdilite.feature.community.generated.resources.community_error_generic
import yingdilite.feature.community.generated.resources.community_error_http
import yingdilite.feature.community.generated.resources.community_error_network
import yingdilite.feature.community.generated.resources.community_error_parsing
import yingdilite.feature.community.generated.resources.community_error_timeout
import yingdilite.feature.community.generated.resources.community_time_days_ago
import yingdilite.feature.community.generated.resources.community_time_hours_ago
import yingdilite.feature.community.generated.resources.community_time_just_now
import yingdilite.feature.community.generated.resources.community_time_minutes_ago
import kotlin.math.roundToInt

@Composable
internal fun relativeCommunityTime(epochSeconds: Long, nowEpochSeconds: Long): String? {
    if (epochSeconds <= 0L || epochSeconds > nowEpochSeconds) return null
    val elapsed = nowEpochSeconds - epochSeconds
    return when {
        elapsed < 60L -> stringResource(Res.string.community_time_just_now)
        elapsed < 3_600L -> stringResource(
            Res.string.community_time_minutes_ago,
            (elapsed / 60L).toInt(),
        )
        elapsed < 86_400L -> stringResource(
            Res.string.community_time_hours_ago,
            (elapsed / 3_600L).toInt(),
        )
        else -> stringResource(
            Res.string.community_time_days_ago,
            (elapsed / 86_400L).toInt(),
        )
    }
}

/**
 * 格式化帖子互动数（评论/点火/票数）：
 * - 中文语言下 `< 10,000` 显示原值，`>= 10,000` 按「万」保留一位小数（向下取整到 0.1 万，如 `12,345` -> `1.2万`）；
 * - 其他语言下 `< 1,000` 显示原值，`>= 1,000` 按 `k` 保留一位小数。
 */
@Composable
internal fun formatCommunityCount(count: Int): String {
    val safe = count.coerceAtLeast(0)
    val isChinese = Locale.current.language == "zh"
    return if (isChinese) {
        if (safe < 10_000) {
            safe.toString()
        } else {
            val tenths = safe / 1_000
            val whole = tenths / 10
            val decimal = tenths % 10
            stringResource(Res.string.community_count_ten_thousand, "$whole.$decimal")
        }
    } else {
        if (safe < 1_000) {
            safe.toString()
        } else {
            val tenths = safe / 100
            val whole = tenths / 10
            val decimal = tenths % 10
            stringResource(Res.string.community_count_ten_thousand, "$whole.$decimal")
        }
    }
}

internal fun CommunityDeckSummary.supportedGame(): Game? = when (deckType.trim().lowercase()) {
    "hearthstone" -> Game.Hearthstone
    else -> null
}

internal fun formatCommunityDust(value: Int): String =
    value.coerceAtLeast(0).toString().reversed().chunked(3).joinToString(",").reversed()

/** 计算 PK 投票两个阵营的整数百分比，保证有票时两者之和为 100。 */
internal fun calculatePkPercentages(firstVotes: Int, secondVotes: Int): Pair<Int, Int> {
    val first = firstVotes.coerceAtLeast(0)
    val second = secondVotes.coerceAtLeast(0)
    val total = first + second
    if (total <= 0) return 50 to 50
    val firstPct = ((first * 100.0) / total).roundToInt().coerceIn(0, 100)
    return firstPct to (100 - firstPct)
}

@Composable
internal fun communityFactionLabel(faction: String): String = when (faction.trim().lowercase()) {
    "deathknight", "death_knight" -> stringResource(Res.string.community_class_death_knight)
    "demonhunter", "demon_hunter" -> stringResource(Res.string.community_class_demon_hunter)
    "druid" -> stringResource(Res.string.community_class_druid)
    "hunter" -> stringResource(Res.string.community_class_hunter)
    "mage" -> stringResource(Res.string.community_class_mage)
    "paladin" -> stringResource(Res.string.community_class_paladin)
    "priest" -> stringResource(Res.string.community_class_priest)
    "rogue" -> stringResource(Res.string.community_class_rogue)
    "shaman" -> stringResource(Res.string.community_class_shaman)
    "warlock" -> stringResource(Res.string.community_class_warlock)
    "warrior" -> stringResource(Res.string.community_class_warrior)
    "neutral" -> stringResource(Res.string.community_class_neutral)
    else -> faction.trim()
}

@Composable
internal fun Throwable.communityErrorMessage(): String =
    (this as? DataException)?.error?.communityErrorMessage()
        ?: stringResource(Res.string.community_error_generic)

@Composable
internal fun DataError.communityErrorMessage(): String = when (this) {
    DataError.Network -> stringResource(Res.string.community_error_network)
    DataError.Timeout -> stringResource(Res.string.community_error_timeout)
    is DataError.Http -> stringResource(Res.string.community_error_http)
    is DataError.Business -> stringResource(Res.string.community_error_business)
    DataError.Parsing -> stringResource(Res.string.community_error_parsing)
    DataError.Unknown -> stringResource(Res.string.community_error_generic)
}
