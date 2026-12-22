package com.bahiaradio.online.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.bahiaradio.online.ui.theme.BahiaObsidian
import com.bahiaradio.online.ui.theme.DynamicBackdropColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Rich, subtle dark backdrop tinted dynamically from the active album artwork palette.
 * Pauses its continuous drift animation while playback is paused to conserve GPU & battery.
 */
@Composable
fun AmbientBackground(
    colors: DynamicBackdropColors,
    dynamicEffectsEnabled: Boolean,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!dynamicEffectsEnabled) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(BahiaObsidian),
        )
        return
    }

    val primaryGlow by animateColorAsState(
        targetValue = colors.primaryGlow,
        animationSpec = tween(durationMillis = 1200),
        label = "primaryGlowColor",
    )
    val secondaryGlow by animateColorAsState(
        targetValue = colors.secondaryGlow,
        animationSpec = tween(durationMillis = 1200),
        label = "secondaryGlowColor",
    )
    val accentGlow by animateColorAsState(
        targetValue = colors.accent,
        animationSpec = tween(durationMillis = 1200),
        label = "accentGlowColor",
    )

    val phase = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "ambientDrift")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ambientPhase",
        )
        animated
    } else {
        0.4f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = BahiaObsidian)

        val w = size.width
        val h = size.height

        // Top ambient aura behind artwork
        val center1 = Offset(
            x = w * (0.48f + 0.12f * cos(phase)),
            y = h * (0.24f + 0.05f * sin(phase)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryGlow.copy(alpha = 0.62f),
                    primaryGlow.copy(alpha = 0.18f),
                    Color.Transparent,
                ),
                center = center1,
                radius = w * 0.92f,
            ),
            radius = w * 0.92f,
            center = center1,
        )

        // Lower counter-glow that gives depth under the Liquid Glass play button & nav bar
        val center2 = Offset(
            x = w * (0.55f - 0.15f * sin(phase)),
            y = h * (0.76f + 0.06f * cos(phase)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryGlow.copy(alpha = 0.45f),
                    accentGlow.copy(alpha = 0.14f),
                    Color.Transparent,
                ),
                center = center2,
                radius = w * 0.85f,
            ),
            radius = w * 0.85f,
            center = center2,
        )

        // Subtle vignette to keep high contrast for white typography
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0x6606090F),
                    Color(0x2206090F),
                    Color(0xB806090F),
                ),
            ),
        )
    }
}
