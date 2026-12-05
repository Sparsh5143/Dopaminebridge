package com.dopaminebridge.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val LocalAccentPalette = staticCompositionLocalOf { paletteFor(ThemeId.DEFAULT_CYAN) }

private val DopamineTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp)
)

@Composable
fun DopamineBridgeTheme(
    activeTheme: ThemeId = ThemeId.DEFAULT_CYAN,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(activeTheme)
    val colorScheme = darkColorScheme(
        primary = palette.primary,
        onPrimary = palette.onPrimary,
        secondary = palette.primaryDim,
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = ObsidianSurface,
        onSurface = TextPrimary,
        surfaceVariant = ObsidianSurfaceElevated,
        error = CrimsonWarning
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalAccentPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DopamineTypography,
            content = content
        )
    }
}

internal fun isDark(): Boolean = true
@Composable
internal fun systemDarkHint() = isSystemInDarkTheme()
