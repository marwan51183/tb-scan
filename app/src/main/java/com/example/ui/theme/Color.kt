package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Palette Brand Colors
val PrimaryBlue = Color(0xFF0F62FE)
val PrimaryDarkBlue = Color(0xFF1D4ED8)
val SecondarySoftBlue = Color(0xFFE5F0FF)

// Light Neutral & Surface Colors
val BackgroundLight = Color(0xFFF8FAFC)
val SurfaceWhite = Color(0xFFFFFFFF)
val BorderSubtle = Color(0xFFE2E8F0)
val DisabledSlate = Color(0xFFCBD5E1)

// Light Typography Colors
val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF475569)
val TextDisabled = Color(0xFF94A3B8)

// Light Semantic Status Colors
val StatusLowBg = Color(0xFFDCFCE7)
val StatusLowText = Color(0xFF16A34A)

val StatusMediumBg = Color(0xFFFEF3C7)
val StatusMediumText = Color(0xFFD97706)

val StatusHighBg = Color(0xFFFEE2E2)
val StatusHighText = Color(0xFFDC2626)

// Dark Palette (Eye-comfortable deep slate-navy)
val DarkPrimaryBlue = Color(0xFF5B9BFF)
val DarkPrimaryDarkBlue = Color(0xFF2563EB)
val DarkSecondarySoftBlue = Color(0xFF172B4D)

val DarkBackground = Color(0xFF0B1220)
val DarkSurface = Color(0xFF131D31)
val DarkSurfaceElevated = Color(0xFF1A2740)
val DarkBorderSubtle = Color(0xFF263552)
val DarkDisabledSlate = Color(0xFF334155)

val DarkTextPrimary = Color(0xFFF1F5F9)
val DarkTextSecondary = Color(0xFF9FB0C7)
val DarkTextDisabled = Color(0xFF64748B)

val DarkStatusLowBg = Color(0xFF0F2E1E)
val DarkStatusLowText = Color(0xFF4ADE80)

val DarkStatusMediumBg = Color(0xFF33240B)
val DarkStatusMediumText = Color(0xFFFBBF24)

val DarkStatusHighBg = Color(0xFF3B1418)
val DarkStatusHighText = Color(0xFFF87171)

@Immutable
data class TbScanPalette(
    val isDark: Boolean,
    val primary: Color,
    val primaryDark: Color,
    val secondarySoft: Color,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val borderSubtle: Color,
    val disabledSlate: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val onPrimary: Color,
    val statusLowBg: Color,
    val statusLowText: Color,
    val statusMediumBg: Color,
    val statusMediumText: Color,
    val statusHighBg: Color,
    val statusHighText: Color,
    val heroStart: Color,
    val heroEnd: Color
)

val LightTbScanPalette = TbScanPalette(
    isDark = false,
    primary = PrimaryBlue,
    primaryDark = PrimaryDarkBlue,
    secondarySoft = SecondarySoftBlue,
    background = BackgroundLight,
    surface = SurfaceWhite,
    surfaceElevated = BackgroundLight,
    borderSubtle = BorderSubtle,
    disabledSlate = DisabledSlate,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textDisabled = TextDisabled,
    onPrimary = SurfaceWhite,
    statusLowBg = StatusLowBg,
    statusLowText = StatusLowText,
    statusMediumBg = StatusMediumBg,
    statusMediumText = StatusMediumText,
    statusHighBg = StatusHighBg,
    statusHighText = StatusHighText,
    heroStart = PrimaryBlue,
    heroEnd = PrimaryDarkBlue
)

val DarkTbScanPalette = TbScanPalette(
    isDark = true,
    primary = DarkPrimaryBlue,
    primaryDark = DarkPrimaryDarkBlue,
    secondarySoft = DarkSecondarySoftBlue,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceElevated = DarkSurfaceElevated,
    borderSubtle = DarkBorderSubtle,
    disabledSlate = DarkDisabledSlate,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textDisabled = DarkTextDisabled,
    onPrimary = Color(0xFFFFFFFF),
    statusLowBg = DarkStatusLowBg,
    statusLowText = DarkStatusLowText,
    statusMediumBg = DarkStatusMediumBg,
    statusMediumText = DarkStatusMediumText,
    statusHighBg = DarkStatusHighBg,
    statusHighText = DarkStatusHighText,
    heroStart = Color(0xFF1D4ED8),
    heroEnd = Color(0xFF0F296B)
)
