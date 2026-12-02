package com.bahiaradio.online.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BahiaDarkColorScheme = darkColorScheme(
    primary = BahiaAccentBlue,
    onPrimary = BahiaTextPrimary,
    secondary = BahiaTealGlow,
    onSecondary = BahiaTextPrimary,
    background = BahiaObsidian,
    onBackground = BahiaTextPrimary,
    surface = BahiaSurface,
    onSurface = BahiaTextPrimary,
    surfaceVariant = BahiaSurfaceElevated,
    onSurfaceVariant = BahiaTextSecondary,
    outline = BahiaDivider,
    error = BahiaLiveRed,
)

@Composable
fun BahiaRadioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BahiaDarkColorScheme,
        typography = BahiaTypography,
        content = content,
    )
}
