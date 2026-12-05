package com.dopaminebridge.app.ui.theme

import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF050508)
val ObsidianSurface = Color(0xFF0D0D14)
val ObsidianSurfaceElevated = Color(0xFF14141E)

enum class ThemeId(val displayName: String, val unlockCost: Int) {
    DEFAULT_CYAN("Default Cyan", 0),
    SOLAR_AMBER("Solar Amber", 3),
    NEURAL_VIOLET("Neural Violet", 5),
    EMERALD_PULSE("Emerald Pulse", 5),
    MONOCHROME_EINK("Monochrome E-Ink", 8)
}

data class AccentPalette(
    val primary: Color,
    val primaryBright: Color,
    val primaryDim: Color,
    val onPrimary: Color
)

fun paletteFor(themeId: ThemeId): AccentPalette = when (themeId) {
    ThemeId.DEFAULT_CYAN -> AccentPalette(
        primary = Color(0xFF00F0FF),
        primaryBright = Color(0xFF8CFBFF),
        primaryDim = Color(0xFF007A82),
        onPrimary = Color(0xFF00141A)
    )
    ThemeId.SOLAR_AMBER -> AccentPalette(
        primary = Color(0xFFFFB800),
        primaryBright = Color(0xFFFFE08C),
        primaryDim = Color(0xFF8A6200),
        onPrimary = Color(0xFF1A1200)
    )
    ThemeId.NEURAL_VIOLET -> AccentPalette(
        primary = Color(0xFF9D4EDD),
        primaryBright = Color(0xFFD5A8FF),
        primaryDim = Color(0xFF522975),
        onPrimary = Color(0xFF160A1F)
    )
    ThemeId.EMERALD_PULSE -> AccentPalette(
        primary = Color(0xFF00E676),
        primaryBright = Color(0xFF8CFFC3),
        primaryDim = Color(0xFF00753D),
        onPrimary = Color(0xFF001A0C)
    )
    ThemeId.MONOCHROME_EINK -> AccentPalette(
        primary = Color(0xFFE8E8E8),
        primaryBright = Color(0xFFFFFFFF),
        primaryDim = Color(0xFF6B6B6B),
        onPrimary = Color(0xFF0A0A0A)
    )
}

val CrimsonWarning = Color(0xFFFF2A5F)
val AmberDiamond = Color(0xFFFFB800)
val CyanHexagon = Color(0xFF00F0FF)
val TextPrimary = Color(0xFFF2F2F7)
val TextSecondary = Color(0xFF8E8E9E)
