package com.graveyard.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

// DESIGN.md's typography applies to both color schemes. Use system sans-serif
// fonts, including platform fallback for Chinese, without bundling font assets.
// Font sizes, line heights and px tracking are expressed in sp for font scaling.
// Roles absent from the document retain the Material 3 defaults.
val AppTypography = Typography(
    displayLarge = appTextStyle(57, FontWeight.Bold, 64, (-0.25).sp),
    headlineLarge = appTextStyle(32, FontWeight.Bold, 40),
    headlineMedium = appTextStyle(24, FontWeight.SemiBold, 32),
    headlineSmall = appTextStyle(20, FontWeight.SemiBold, 28),
    titleLarge = appTextStyle(18, FontWeight.SemiBold, 24),
    titleMedium = appTextStyle(16, FontWeight.SemiBold, 22),
    bodyLarge = appTextStyle(16, FontWeight.Normal, 24, 0.15.sp),
    bodyMedium = appTextStyle(14, FontWeight.Normal, 20, 0.25.sp),
    bodySmall = appTextStyle(12, FontWeight.Normal, 16, 0.4.sp),
    labelLarge = appTextStyle(14, FontWeight.SemiBold, 20, 0.1.sp),
    labelMedium = appTextStyle(12, FontWeight.SemiBold, 16, 0.5.sp),
    labelSmall = appTextStyle(11, FontWeight.SemiBold, 14, 0.5.sp),
).withExpressiveEmphasis()

val AppMobileTypography = AppTypography.copy(
    headlineLarge = appTextStyle(28, FontWeight.Bold, 36),
).withExpressiveEmphasis()

/**
 * 基于工程原有的基础 Typography（保留原有自定义 fontFamily / 中文 lineHeight），
 * 统一派生 M3 Expressive 的 15 个 *Emphasized 强调槽位。
 */
internal fun Typography.withExpressiveEmphasis(): Typography = Typography(
    displayLarge = displayLarge,
    displayMedium = displayMedium,
    displaySmall = displaySmall,
    headlineLarge = headlineLarge,
    headlineMedium = headlineMedium,
    headlineSmall = headlineSmall,
    titleLarge = titleLarge,
    titleMedium = titleMedium,
    titleSmall = titleSmall,
    bodyLarge = bodyLarge,
    bodyMedium = bodyMedium,
    bodySmall = bodySmall,
    labelLarge = labelLarge,
    labelMedium = labelMedium,
    labelSmall = labelSmall,
    displayLargeEmphasized = displayLarge.emphasized(FontWeight.Medium),
    displayMediumEmphasized = displayMedium.emphasized(FontWeight.Medium),
    displaySmallEmphasized = displaySmall.emphasized(FontWeight.Medium),
    headlineLargeEmphasized = headlineLarge.emphasized(FontWeight.SemiBold),
    headlineMediumEmphasized = headlineMedium.emphasized(FontWeight.SemiBold),
    headlineSmallEmphasized = headlineSmall.emphasized(FontWeight.SemiBold),
    titleLargeEmphasized = titleLarge.emphasized(FontWeight.SemiBold),
    titleMediumEmphasized = titleMedium.emphasized(FontWeight.SemiBold),
    titleSmallEmphasized = titleSmall.emphasized(FontWeight.Bold),
    bodyLargeEmphasized = bodyLarge.emphasized(FontWeight.Medium),
    bodyMediumEmphasized = bodyMedium.emphasized(FontWeight.Medium),
    bodySmallEmphasized = bodySmall.emphasized(FontWeight.Medium),
    labelLargeEmphasized = labelLarge.emphasized(FontWeight.SemiBold),
    labelMediumEmphasized = labelMedium.emphasized(FontWeight.SemiBold),
    labelSmallEmphasized = labelSmall.emphasized(FontWeight.SemiBold),
)

private fun TextStyle.emphasized(targetWeight: FontWeight): TextStyle =
    copy(fontWeight = targetWeight)

private fun appTextStyle(
    fontSize: Int,
    fontWeight: FontWeight,
    lineHeight: Int,
    letterSpacing: TextUnit = 0.sp,
): TextStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontSize = fontSize.sp,
    fontWeight = fontWeight,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing,
)
