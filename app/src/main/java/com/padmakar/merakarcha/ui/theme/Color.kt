package com.padmakar.merakarcha.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core District-inspired dark-first palette
val VoidBlack = Color(0xFF0B0B0F)
val ObsidianSurface = Color(0xFF13131A)
val ElevatedCharcoal = Color(0xFF1B1B24)
val HighCharcoal = Color(0xFF232330)
val DarkHairline = Color(0xFF282836)
val DarkTextPrimary = Color(0xFFF5F5F7)
val DarkTextSecondary = Color(0xFF9E9EB3)
val DarkTextMuted = Color(0xFF68687D)

// Clean Light palette
val PorcelainWhite = Color(0xFFF7F7FA)
val PureCard = Color(0xFFFFFFFF)
val SoftMist = Color(0xFFEEEEF4)
val LightHairline = Color(0xFFE3E3EE)
val LightTextPrimary = Color(0xFF111118)
val LightTextSecondary = Color(0xFF5A5A6E)
val LightTextMuted = Color(0xFF8C8CA1)

// Signature Vivid Violet -> Magenta Accent
val AccentViolet = Color(0xFF8B5CF6)
val AccentMagenta = Color(0xFFEC4899)
val AccentVioletSoft = Color(0x268B5CF6)
val AccentMagentaSoft = Color(0x26EC4899)

// Semantic tokens
val WarningAmber = Color(0xFFF59E0B)
val DangerRose = Color(0xFFF43F5E)
val SuccessEmerald = Color(0xFF10B981)

@Immutable
data class MeraKarchaExtendedColors(
    val isDark: Boolean,
    val background: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val surfaceNav: Color,
    val borderSubtle: Color,
    val innerGlowTop: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentStart: Color,
    val accentEnd: Color,
    val warning: Color,
    val danger: Color,
    val success: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color
) {
    val accentGradient: Brush
        get() = Brush.linearGradient(listOf(accentStart, accentEnd))

    val cardBorderBrush: Brush
        get() = Brush.verticalGradient(
            listOf(
                innerGlowTop,
                borderSubtle.copy(alpha = 0.55f),
                borderSubtle.copy(alpha = 0.25f)
            )
        )
}

val DarkExtendedColors = MeraKarchaExtendedColors(
    isDark = true,
    background = VoidBlack,
    surfaceCard = ObsidianSurface,
    surfaceElevated = ElevatedCharcoal,
    surfaceNav = Color(0xEB15151E),
    borderSubtle = DarkHairline,
    innerGlowTop = Color(0x29FFFFFF),
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    accentStart = AccentViolet,
    accentEnd = AccentMagenta,
    warning = WarningAmber,
    danger = DangerRose,
    success = SuccessEmerald,
    shimmerBase = ElevatedCharcoal,
    shimmerHighlight = HighCharcoal
)

val LightExtendedColors = MeraKarchaExtendedColors(
    isDark = false,
    background = PorcelainWhite,
    surfaceCard = PureCard,
    surfaceElevated = SoftMist,
    surfaceNav = Color(0xF2FFFFFF),
    borderSubtle = LightHairline,
    innerGlowTop = Color(0xB3FFFFFF),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    accentStart = AccentViolet,
    accentEnd = AccentMagenta,
    warning = Color(0xFFD97706),
    danger = Color(0xFFE11D48),
    success = Color(0xFF059669),
    shimmerBase = SoftMist,
    shimmerHighlight = Color(0xFFE2E2EC)
)

val LocalMeraKarchaColors = staticCompositionLocalOf { DarkExtendedColors }
