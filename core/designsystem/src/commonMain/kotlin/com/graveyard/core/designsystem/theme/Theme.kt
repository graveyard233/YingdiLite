package com.graveyard.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.graveyard.core.designsystem.dynamicAppColorScheme
import com.graveyard.core.designsystem.supportsDynamicTheming

// DESIGN.md's rem values use a 16-unit baseline, expressed in dp for Compose.
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

val lightDefaultScheme: ColorScheme
    get() = ActiveAppPalette.light

val darkDefaultScheme: ColorScheme
    get() = ActiveAppPalette.dark

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppColorPalette = ActiveAppPalette,
    useDynamicTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        useDynamicTheme && supportsDynamicTheming() -> dynamicAppColorScheme(darkTheme)
        darkTheme -> palette.dark
        else -> palette.light
    }

    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp()
    }
    val typography = if (windowWidth < 600.dp) AppMobileTypography else AppTypography

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = AppShapes,
        typography = typography,
        content = content,
    )
}
