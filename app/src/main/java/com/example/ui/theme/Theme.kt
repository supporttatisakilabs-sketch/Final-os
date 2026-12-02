package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.Win11AccentPreset

val LocalWin11Accent = staticCompositionLocalOf { CyanAccent }
val LocalWin11Palette = staticCompositionLocalOf { DarkWin11Palette }

private fun buildDeskDroidColorScheme(
    isDarkTheme: Boolean,
    accentPreset: Win11AccentPreset
) = run {
    val (accentPrimary, accentContainer) = win11AccentColors(accentPreset, isDarkTheme)
    if (isDarkTheme) {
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
            background = DarkWin11Palette.shellBg,
            onBackground = DarkWin11Palette.textPrimary,
            surface = DarkWin11Palette.windowSurface,
            onSurface = DarkWin11Palette.textPrimary,
            surfaceVariant = DarkWin11Palette.controlFill,
            onSurfaceVariant = DarkWin11Palette.textSecondary,
            outline = DarkWin11Palette.glassBorder
        )
    } else {
        lightColorScheme(
            primary = accentPrimary,
            onPrimary = Color.White,
            primaryContainer = accentContainer,
            onPrimaryContainer = LightWin11Palette.textPrimary,
            secondary = WinBlue,
            onSecondary = Color.White,
            tertiary = LightWin11Palette.successGreen,
            error = ShutdownRed,
            onError = Color.White,
            background = LightWin11Palette.shellBg,
            onBackground = LightWin11Palette.textPrimary,
            surface = LightWin11Palette.windowSurface,
            onSurface = LightWin11Palette.textPrimary,
            surfaceVariant = LightWin11Palette.controlFill,
            onSurfaceVariant = LightWin11Palette.textSecondary,
            outline = LightWin11Palette.glassBorder
        )
    }
}

// Fluent 2 Crisp Desktop Shapes
val DeskDroidFluentShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(8.dp)
)

@Composable
fun DeskDroidTheme(
    isDarkTheme: Boolean = true,
    accentPreset: Win11AccentPreset = Win11AccentPreset.BLUE,
    content: @Composable () -> Unit
) {
    val (accentPrimary, _) = win11AccentColors(accentPreset, isDarkTheme)
    val basePalette = if (isDarkTheme) DarkWin11Palette else LightWin11Palette
    val palette = basePalette.copy(
        accent = accentPrimary,
        glassBorderActive = accentPrimary.copy(alpha = 0.65f)
    )
    val colorScheme = buildDeskDroidColorScheme(isDarkTheme, accentPreset)
    CompositionLocalProvider(
        LocalWin11Accent provides accentPrimary,
        LocalWin11Palette provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DeskDroidTypography,
            shapes = DeskDroidFluentShapes,
            content = content
        )
    }
}
