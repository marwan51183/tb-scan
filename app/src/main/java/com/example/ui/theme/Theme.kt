package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val LightTbScanColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = SurfaceWhite,
    primaryContainer = SecondarySoftBlue,
    onPrimaryContainer = PrimaryDarkBlue,
    secondary = PrimaryDarkBlue,
    onSecondary = SurfaceWhite,
    secondaryContainer = SecondarySoftBlue,
    onSecondaryContainer = TextPrimary,
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = SecondarySoftBlue,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = DisabledSlate,
    error = StatusHighText,
    onError = SurfaceWhite,
    errorContainer = StatusHighBg,
    onErrorContainer = StatusHighText
)

private val DarkTbScanColorScheme = darkColorScheme(
    primary = DarkPrimaryBlue,
    onPrimary = DarkBackground,
    primaryContainer = DarkSecondarySoftBlue,
    onPrimaryContainer = DarkTextPrimary,
    secondary = DarkPrimaryDarkBlue,
    onSecondary = DarkTextPrimary,
    secondaryContainer = DarkSecondarySoftBlue,
    onSecondaryContainer = DarkTextPrimary,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorderSubtle,
    outlineVariant = DarkDisabledSlate,
    error = DarkStatusHighText,
    onError = DarkBackground,
    errorContainer = DarkStatusHighBg,
    onErrorContainer = DarkStatusHighText
)

private val TbScanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val LocalTbScanPalette = staticCompositionLocalOf { LightTbScanPalette }

object TbScanColors {
    val current: TbScanPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalTbScanPalette.current
}

@Composable
fun resolveIsDarkTheme(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.AUTO -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
}

@Composable
fun TbScanTheme(
    isArabic: Boolean = true,
    themeMode: ThemeMode = ThemeMode.AUTO,
    content: @Composable () -> Unit
) {
    val isDark = resolveIsDarkTheme(themeMode)
    val colorScheme = if (isDark) DarkTbScanColorScheme else LightTbScanColorScheme
    val palette = if (isDark) DarkTbScanPalette else LightTbScanPalette
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalTbScanPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = tbScanTypography(isArabic),
            shapes = TbScanShapes,
            content = content
        )
    }
}
