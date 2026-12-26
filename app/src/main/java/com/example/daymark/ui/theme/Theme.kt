package com.example.daymark.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class AccentOption(val label: String, val color: Color) {
    VIOLET("Violet", AccentViolet),
    PINK("Pink", AccentPink),
    CORAL("Coral", AccentCoral),
    MINT("Mint", AccentMint),
    BLUE("Blue", AccentBlue),
    AMBER("Amber", AccentAmber)
}

private fun lightScheme(accent: Color): ColorScheme {
    val onAccent = if (accent.luminance() > 0.4f) LightText else Color.White
    return lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = lerp(accent, Color.White, 0.85f),
        onPrimaryContainer = lerp(accent, Color.Black, 0.6f),
        secondary = LightRose,
        onSecondary = Color.White,
        secondaryContainer = LightPinkTint,
        onSecondaryContainer = LightOnPinkTint,
        tertiary = LightCoral,
        onTertiary = Color.White,
        tertiaryContainer = LightPeachTint,
        onTertiaryContainer = LightOnPeachTint,
        background = LightBackground,
        onBackground = LightText,
        surface = LightBackground,
        onSurface = LightText,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightTextSoft,
        outline = LightOutlineStrong,
        outlineVariant = LightOutlineSoft,
        surfaceContainerLowest = LightCard,
        surfaceContainerLow = LightContainerLow,
        surfaceContainer = LightCard,
        surfaceContainerHigh = LightContainerHigh,
        surfaceContainerHighest = LightContainerHighest
    )
}

private fun darkScheme(accent: Color): ColorScheme {
    return darkColorScheme(
        primary = lerp(accent, Color.White, 0.3f),
        onPrimary = DarkOnAccent,
        primaryContainer = lerp(accent, DarkBackground, 0.7f),
        onPrimaryContainer = lerp(accent, Color.White, 0.8f),
        secondary = DarkRose,
        onSecondary = DarkOnAccent,
        secondaryContainer = DarkPinkTint,
        onSecondaryContainer = DarkOnPinkTint,
        tertiary = DarkCoral,
        onTertiary = DarkOnAccent,
        tertiaryContainer = DarkPeachTint,
        onTertiaryContainer = DarkOnPeachTint,
        background = DarkBackground,
        onBackground = DarkText,
        surface = DarkBackground,
        onSurface = DarkText,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkTextSoft,
        outline = DarkOutlineStrong,
        outlineVariant = DarkOutlineSoft,
        surfaceContainerLowest = DarkContainerLowest,
        surfaceContainerLow = DarkContainerLow,
        surfaceContainer = DarkCard,
        surfaceContainerHigh = DarkContainerHigh,
        surfaceContainerHighest = DarkContainerHighest
    )
}

@Composable
fun DayMarkTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accent: AccentOption = AccentOption.VIOLET,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) darkScheme(accent.color) else lightScheme(accent.color),
        typography = Typography,
        content = content
    )
}