package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.Win11AccentPreset

val LocalWin11Accent = staticCompositionLocalOf { CyanAccent }

private fun buildDeskDroidColorScheme(accentPreset: Win11AccentPreset) = run {
    val (accentPrimary, accentContainer) = win11AccentColors(accentPreset)
    darkColorScheme(
        primary = accentPrimary,
        onPrimary = Color.Black,
        primaryContainer = accentContainer,
        onPrimaryContainer = IceWhite,
        secondary = WinBlue,
        onSecondary = IceWhite,
        tertiary = EmeraldSuccess,
        error = ShutdownRed,
        onError = IceWhite,
        background = ObsidianBg,
        onBackground = IceWhite,
        surface = ObsidianSurface,
        onSurface = IceWhite,
        surfaceVariant = WinControlFill,
        onSurfaceVariant = CoolGray,
        outline = GlassBorder
    )
}

// Fluent 2 Crisp Desktop Shapes (replaces mobile rounded capsules & pills)
val DeskDroidFluentShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(8.dp)
)

@Composable
fun DeskDroidTheme(
    accentPreset: Win11AccentPreset = Win11AccentPreset.BLUE,
    content: @Composable () -> Unit
) {
    val (accentPrimary, _) = win11AccentColors(accentPreset)
    val colorScheme = buildDeskDroidColorScheme(accentPreset)
    CompositionLocalProvider(LocalWin11Accent provides accentPrimary) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DeskDroidTypography,
            shapes = DeskDroidFluentShapes,
            content = content
        )
    }
}

