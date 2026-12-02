package com.bahiaradio.online.ui.theme

import androidx.compose.ui.graphics.Color

val BahiaObsidian = Color(0xFF070A10)
val BahiaSurface = Color(0xFF101520)
val BahiaSurfaceElevated = Color(0xFF182030)
val BahiaAccentBlue = Color(0xFF2B82FF)
val BahiaDeepOcean = Color(0xFF0D2E66)
val BahiaTealGlow = Color(0xFF14597A)
val BahiaLiveRed = Color(0xFFFF3B4E)
val BahiaTextPrimary = Color(0xFFF5F7FB)
val BahiaTextSecondary = Color(0xFFA7B3C7)
val BahiaTextMuted = Color(0xFF6F7C92)
val BahiaDivider = Color(0x1FFFFFFF)

data class DynamicBackdropColors(
    val primaryGlow: Color = BahiaDeepOcean,
    val secondaryGlow: Color = BahiaTealGlow,
    val accent: Color = BahiaAccentBlue,
)
