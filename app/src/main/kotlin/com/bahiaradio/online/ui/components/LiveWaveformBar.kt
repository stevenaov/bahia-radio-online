package com.bahiaradio.online.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.bahiaradio.online.ui.theme.BahiaTextMuted
import com.bahiaradio.online.ui.theme.BahiaTextPrimary
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay

private val WaveformProfile = floatArrayOf(
    0.18f, 0.30f, 0.22f, 0.48f, 0.36f, 0.65f, 0.42f, 0.84f, 0.52f, 0.94f,
    0.70f, 0.56f, 0.88f, 0.62f, 0.40f, 0.78f, 0.96f, 0.68f, 0.46f, 0.82f,
    0.58f, 0.34f, 0.72f, 0.90f, 0.64f, 0.44f, 0.76f, 0.86f, 0.54f, 0.38f,
    0.66f, 0.92f, 0.60f, 0.42f, 0.74f, 0.50f, 0.32f, 0.62f, 0.46f, 0.28f,
    0.54f, 0.36f, 0.24f, 0.40f, 0.26f, 0.18f,
)

/**
 * Editorial waveform progress indicator synced to `/sonando` elapsed/duration seconds.
 * Isolates the 1-second clock ticker locally so the rest of the app never recomposes every second,
 * and stops GPU wave animation when playback is paused (C5).
 */
@Composable
fun LiveWaveformBar(
    baseElapsedSeconds: Int,
    durationSeconds: Int,
    fetchedAtElapsedRealtimeMs: Long,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    var elapsedSeconds by remember(baseElapsedSeconds, durationSeconds, fetchedAtElapsedRealtimeMs) {
        mutableIntStateOf(
            computeElapsed(baseElapsedSeconds, durationSeconds, fetchedAtElapsedRealtimeMs),
        )
    }

    LaunchedEffect(baseElapsedSeconds, durationSeconds, fetchedAtElapsedRealtimeMs) {
        if (durationSeconds <= 0) {
            elapsedSeconds = 0
            return@LaunchedEffect
        }
        while (true) {
            elapsedSeconds = computeElapsed(
                baseElapsedSeconds,
                durationSeconds,
                fetchedAtElapsedRealtimeMs,
            )
            if (elapsedSeconds >= durationSeconds) break
            delay(1_000L)
        }
    }

    val progress = if (durationSeconds > 0) {
        (elapsedSeconds.toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        0.5f
    }

    val pulsePhase = if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "waveformPulse")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "pulsePhase",
        )
        animated
    } else {
        0f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { },
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
        ) {
            val count = WaveformProfile.size
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.46f).coerceIn(2.2.dp.toPx(), 4.dp.toPx())
            val maxBarHeight = size.height
            val centerY = size.height / 2f
            val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

            for (i in 0 until count) {
                val fraction = i.toFloat() / (count - 1).coerceAtLeast(1)
                val baseAmp = WaveformProfile[i]
                val animatedAmp = if (isPlaying) {
                    val wave = 0.16f * sin(pulsePhase + i * 0.52f)
                    (baseAmp + wave).coerceIn(0.14f, 1f)
                } else {
                    baseAmp * 0.72f
                }

                val barHeight = (maxBarHeight * animatedAmp).coerceAtLeast(4.dp.toPx())
                val x = i * slotWidth + (slotWidth - barWidth) / 2f
                val top = centerY - barHeight / 2f

                val distanceToPlayhead = abs(fraction - progress)
                val barColor = when {
                    distanceToPlayhead < 0.035f -> accentColor
                    fraction <= progress -> BahiaTextPrimary.copy(alpha = 0.92f)
                    else -> Color.White.copy(alpha = 0.22f)
                }

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = corner,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (durationSeconds > 0) formatTime(elapsedSeconds) else "EN DIRECTO",
                style = MaterialTheme.typography.labelMedium,
                color = BahiaTextMuted,
            )
            Text(
                text = if (durationSeconds > 0) formatTime(durationSeconds) else "24/7",
                style = MaterialTheme.typography.labelMedium,
                color = BahiaTextMuted,
            )
        }
    }
}

private fun computeElapsed(baseElapsed: Int, duration: Int, fetchedAtMs: Long): Int {
    if (duration <= 0) return 0
    val delta = if (fetchedAtMs > 0L) {
        ((SystemClock.elapsedRealtime() - fetchedAtMs) / 1000L).toInt().coerceAtLeast(0)
    } else {
        0
    }
    return (baseElapsed + delta).coerceIn(0, duration)
}

private fun formatTime(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(Locale.US, mins, secs)
}
