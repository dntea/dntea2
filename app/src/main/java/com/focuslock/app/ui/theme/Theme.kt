package com.focuslock.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object FocusColors {
    // Warm minimalist light palette
    val LightBackground = Color(0xFFF7F5F0)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFEEEAE2)
    val TomatoPrimary = Color(0xFFE05A47)
    val TomatoPrimarySoft = Color(0xFFFBEAE7)
    val CharcoalInk = Color(0xFF1C1E22)
    val MutedInk = Color(0xFF6B6E75)
    val DividerLight = Color(0xFFE6E2D9)
    val SuccessGreen = Color(0xFF2E8B57)
    val SuccessGreenSoft = Color(0xFFE7F4EC)
    val WarningAmber = Color(0xFFC47A16)
    val WarningAmberSoft = Color(0xFFFDF3E2)

    // Immersive dark lock-screen palette
    val LockBackground = Color(0xFF0E1014)
    val LockSurface = Color(0xFF1A1D24)
    val LockSurfaceElevated = Color(0xFF242833)
    val LockRingTrack = Color(0xFF252932)
    val LockAccentCoral = Color(0xFFF07167)
    val LockTextPrimary = Color(0xFFF5F3EF)
    val LockTextSecondary = Color(0xFF9EA3AE)
    val LockBorder = Color(0xFF2C313C)
}

private val FocusLightColorScheme = lightColorScheme(
    primary = FocusColors.TomatoPrimary,
    onPrimary = Color.White,
    primaryContainer = FocusColors.TomatoPrimarySoft,
    onPrimaryContainer = FocusColors.TomatoPrimary,
    secondary = FocusColors.CharcoalInk,
    onSecondary = Color.White,
    background = FocusColors.LightBackground,
    onBackground = FocusColors.CharcoalInk,
    surface = FocusColors.LightSurface,
    onSurface = FocusColors.CharcoalInk,
    surfaceVariant = FocusColors.LightSurfaceVariant,
    onSurfaceVariant = FocusColors.MutedInk,
    outline = FocusColors.DividerLight
)

private val FocusDarkLockColorScheme = darkColorScheme(
    primary = FocusColors.LockAccentCoral,
    onPrimary = FocusColors.LockBackground,
    primaryContainer = Color(0xFF3A2322),
    onPrimaryContainer = FocusColors.LockAccentCoral,
    secondary = FocusColors.LockTextPrimary,
    onSecondary = FocusColors.LockBackground,
    background = FocusColors.LockBackground,
    onBackground = FocusColors.LockTextPrimary,
    surface = FocusColors.LockSurface,
    onSurface = FocusColors.LockTextPrimary,
    surfaceVariant = FocusColors.LockSurfaceElevated,
    onSurfaceVariant = FocusColors.LockTextSecondary,
    outline = FocusColors.LockBorder
)

@Composable
fun FocusLockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FocusLightColorScheme,
        content = content
    )
}

@Composable
fun FocusLockDarkTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FocusDarkLockColorScheme,
        content = content
    )
}
