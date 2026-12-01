package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Authentic Windows 11 Pro Dark Mica & Fluent 2 Design Tokens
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
val IndigoAccent = Color(0xFF60CDFF)        // Secondary Fluent light blue (no neon purple)
val EmeraldSuccess = Color(0xFF6CCB5F)      // Win11 semantic green
val AmberWarning = Color(0xFFFCE100)        // Win11 folder gold / amber
val ShutdownRed = Color(0xFFC42B1C)         // Win11 titlebar close / danger red

val IceWhite = Color(0xFFFFFFFF)            // Crisp Windows primary text
val CoolGray = Color(0xFFC5C5C5)            // Win11 secondary neutral text
val DimSlate = Color(0xFF323232)            // Win11 standard button / control fill
val WinControlFill = Color(0xFF2D2D2D)      // Fluent control surface
val WinControlAlt = Color(0xFF3A3A3A)       // Fluent elevated key / hover fill
val WinSubtleFill = Color(0xFF272727)       // Fluent sidebar / card fill
val WinTextMuted = Color(0xFF9E9E9E)        // Fluent caption / muted text
val NightLightAmber = Color(0x26FF9800)     // Warm eye-care overlay

fun win11AccentColors(preset: com.example.model.Win11AccentPreset): Pair<Color, Color> = when (preset) {
    com.example.model.Win11AccentPreset.BLUE -> CyanAccent to CyanMuted
    com.example.model.Win11AccentPreset.TEAL -> Color(0xFF2DD4BF) to Color(0xFF0F766E)
    com.example.model.Win11AccentPreset.EMERALD -> Color(0xFF6CCB5F) to Color(0xFF15803D)
    com.example.model.Win11AccentPreset.VIOLET -> Color(0xFFA78BFA) to Color(0xFF5B21B6)
    com.example.model.Win11AccentPreset.AMBER -> Color(0xFFFBBF24) to Color(0xFFB45309)
    com.example.model.Win11AccentPreset.ROSE -> Color(0xFFFB7185) to Color(0xFFBE123C)
}

