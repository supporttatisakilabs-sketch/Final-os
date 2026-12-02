package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Legacy static tokens kept for backward compatibility in specialized dark panels (Terminal/Boot)
val ObsidianDeep = Color(0xFF0C0C0C)        // Console & deep backdrop
val ObsidianBg = Color(0xFF191919)          // Win11 Shell base
val ObsidianSurface = Color(0xFF202020)     // Win11 Mica dark window base
val GlassSurface = Color(0xF2202020)        // ~95% Mica Window surface
val GlassElevated = Color(0xF72B2B2B)       // ~97% Acrylic Flyout / Start Menu / Dialog
val GlassTaskbar = Color(0xEB1C1C1C)        // ~92% Win11 Acrylic Taskbar
val GlassBorder = Color(0xFF383838)         // Crisp Fluent 1dp subtle hairline border
val GlassBorderActive = Color(0x994CC2FF)   // Fluent active window stroke

val WinBlue = Color(0xFF0078D4)             // Windows Brand Blue
val CyanAccent = Color(0xFF4CC2FF)          // Authentic Windows 11 Dark Accent Blue
val CyanMuted = Color(0xFF005A9E)           // Windows pressed / container blue
val IndigoAccent = Color(0xFF60CDFF)        // Secondary Fluent light blue
val EmeraldSuccess = Color(0xFF6CCB5F)      // Win11 semantic green
val AmberWarning = Color(0xFFFCE100)        // Win11 folder gold / amber
val ShutdownRed = Color(0xFFC42B1C)         // Win11 titlebar close / danger red

val IceWhite = Color(0xFFFFFFFF)            // Crisp Windows dark-mode primary text
val CoolGray = Color(0xFFC5C5C5)            // Win11 dark-mode secondary neutral text
val DimSlate = Color(0xFF323232)            // Win11 standard button / control fill
val WinControlFill = Color(0xFF2D2D2D)      // Fluent control surface
val WinControlAlt = Color(0xFF3A3A3A)       // Fluent elevated key / hover fill
val WinSubtleFill = Color(0xFF272727)       // Fluent sidebar / card fill
val WinTextMuted = Color(0xFF9E9E9E)        // Fluent caption / muted text
val NightLightAmber = Color(0x26FF9800)     // Warm eye-care overlay

@Immutable
data class Win11Palette(
    val isDark: Boolean,
    val deepBackdrop: Color,
    val shellBg: Color,
    val windowSurface: Color,
    val glassSurface: Color,
    val glassElevated: Color,
    val glassTaskbar: Color,
    val glassBorder: Color,
    val glassBorderActive: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val controlFill: Color,
    val controlFillHover: Color,
    val controlAlt: Color,
    val subtleFill: Color,
    val inputBg: Color,
    val inputFill: Color,
    val titleBarFocused: Color,
    val titleBarUnfocused: Color,
    val trackBg: Color,
    val folderAmber: Color,
    val successGreen: Color,
    val accent: Color,
    val onAccent: Color,
    val scrim: Color
)

val DarkWin11Palette = Win11Palette(
    isDark = true,
    deepBackdrop = ObsidianDeep,
    shellBg = ObsidianBg,
    windowSurface = ObsidianSurface,
    glassSurface = GlassSurface,
    glassElevated = GlassElevated,
    glassTaskbar = GlassTaskbar,
    glassBorder = GlassBorder,
    glassBorderActive = GlassBorderActive,
    textPrimary = IceWhite,
    textSecondary = CoolGray,
    textMuted = WinTextMuted,
    controlFill = WinControlFill,
    controlFillHover = WinControlAlt,
    controlAlt = WinControlAlt,
    subtleFill = WinSubtleFill,
    inputBg = Color(0xFF1F1F1F),
    inputFill = Color(0xFF1F1F1F),
    titleBarFocused = Color(0xFF23262B),
    titleBarUnfocused = Color(0xFF1D1F22),
    trackBg = Color(0xFF454545),
    folderAmber = AmberWarning,
    successGreen = EmeraldSuccess,
    accent = CyanAccent,
    onAccent = Color.Black,
    scrim = Color(0xB3080808)
)

val LightWin11Palette = Win11Palette(
    isDark = false,
    deepBackdrop = Color(0xFFE7EDF5),
    shellBg = Color(0xFFF3F6FA),
    windowSurface = Color(0xFFF7F9FC),
    glassSurface = Color(0xF5F6F8FC),
    glassElevated = Color(0xFAFFFFFF),
    glassTaskbar = Color(0xECF2F6FA),
    glassBorder = Color(0xFFD0D8E3),
    glassBorderActive = Color(0xAA0067C0),
    textPrimary = Color(0xFF1A1D21),
    textSecondary = Color(0xFF4B5565),
    textMuted = Color(0xFF6B7280),
    controlFill = Color(0xFFFFFFFF),
    controlFillHover = Color(0xFFE5ECF4),
    controlAlt = Color(0xFFE5ECF4),
    subtleFill = Color(0xFFEDF1F7),
    inputBg = Color(0xFFFFFFFF),
    inputFill = Color(0xFFFFFFFF),
    titleBarFocused = Color(0xFFEBF1F8),
    titleBarUnfocused = Color(0xFFF3F6FA),
    trackBg = Color(0xFFC9D2DF),
    folderAmber = Color(0xFFD97706),
    successGreen = Color(0xFF15803D),
    accent = Color(0xFF0067C0),
    onAccent = Color.White,
    scrim = Color(0x660F172A)
)

fun win11AccentColors(
    preset: com.example.model.Win11AccentPreset,
    isDarkTheme: Boolean = true
): Pair<Color, Color> = if (isDarkTheme) {
    when (preset) {
        com.example.model.Win11AccentPreset.BLUE -> CyanAccent to CyanMuted
        com.example.model.Win11AccentPreset.TEAL -> Color(0xFF2DD4BF) to Color(0xFF0F766E)
        com.example.model.Win11AccentPreset.EMERALD -> Color(0xFF6CCB5F) to Color(0xFF15803D)
        com.example.model.Win11AccentPreset.VIOLET -> Color(0xFFA78BFA) to Color(0xFF5B21B6)
        com.example.model.Win11AccentPreset.AMBER -> Color(0xFFFBBF24) to Color(0xFFB45309)
        com.example.model.Win11AccentPreset.ROSE -> Color(0xFFFB7185) to Color(0xFFBE123C)
    }
} else {
    when (preset) {
        com.example.model.Win11AccentPreset.BLUE -> Color(0xFF0067C0) to Color(0xFFD6E9FA)
        com.example.model.Win11AccentPreset.TEAL -> Color(0xFF0F766E) to Color(0xFFCCFBF1)
        com.example.model.Win11AccentPreset.EMERALD -> Color(0xFF107C10) to Color(0xFFDCFCE7)
        com.example.model.Win11AccentPreset.VIOLET -> Color(0xFF6D28D9) to Color(0xFFEDE9FE)
        com.example.model.Win11AccentPreset.AMBER -> Color(0xFFB45309) to Color(0xFFFEF3C7)
        com.example.model.Win11AccentPreset.ROSE -> Color(0xFFC42B1C) to Color(0xFFFFE4E6)
    }
}
