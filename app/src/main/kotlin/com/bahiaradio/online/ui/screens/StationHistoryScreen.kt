package com.bahiaradio.online.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bahiaradio.online.R
import com.bahiaradio.online.data.HistoryTrack
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.ui.RadioUiState
import com.bahiaradio.online.ui.components.LiquidGlassIconButton
import com.bahiaradio.online.ui.components.LiquidGlassPillButton
import com.bahiaradio.online.ui.theme.BahiaAccentBlue
import com.bahiaradio.online.ui.theme.BahiaDeepOcean
import com.bahiaradio.online.ui.theme.BahiaDivider
import com.bahiaradio.online.ui.theme.BahiaTextMuted
import com.bahiaradio.online.ui.theme.BahiaTextPrimary
import com.bahiaradio.online.ui.theme.BahiaTextSecondary
import com.kyant.backdrop.Backdrop

/**
 * Station overview & recently played tracklist inspired by the right-hand screen
 * of the user's reference design, keeping Liquid Glass strictly on interactive buttons.
 */
@Composable
fun StationHistoryScreen(
    uiState: RadioUiState,
    backdrop: Backdrop,
    onTogglePlayPause: () -> Unit,
    onShare: () -> Unit,
    onRequestSong: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val liquidGlass = uiState.preferences.liquidGlassEnabled
    val currentTitleNormalized = uiState.metadata.currentTrack?.title?.lowercase().orEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 24.dp,
            end = 24.dp,
            top = 12.dp,
            bottom = 188.dp, // Clearance for floating Liquid Glass mini-player + floating nav bar
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top minimal action bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Emisora",
                    style = MaterialTheme.typography.titleLarge,
                    color = BahiaTextPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                        .semantics { heading() },
                )

                LiquidGlassIconButton(
                    onClick = onOpenSettings,
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlass,
                    size = 40.dp,
                    contentDescription = "Abrir ajustes rápidos",
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = BahiaTextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Station Hero Header (Logo + Name + Slogan + Active Stream)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF152238),
                                    BahiaDeepOcean,
                                ),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(26.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_bahia_logo),
                        contentDescription = "Logo oficial de Bahía Radio Online",
                        modifier = Modifier.size(58.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "EN VIVO • 24/7 • ${uiState.activeStream.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = uiState.dynamicColors.accent,
                    )
                    Text(
                        text = StationConfig.STATION_NAME,
                        style = MaterialTheme.typography.headlineMedium,
                        color = BahiaTextPrimary,
                        maxLines = 2,
                    )
                    Text(
                        text = StationConfig.STATION_SLOGAN,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BahiaTextSecondary,
                    )
                }
            }
        }

        // Dual Primary Liquid Glass Action Buttons (mirrors Play + Shuffle in reference)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LiquidGlassPillButton(
                    onClick = onTogglePlayPause,
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlass,
                    tint = if (liquidGlass) uiState.dynamicColors.accent else BahiaAccentBlue,
                    modifier = Modifier.weight(1f),
                    contentDescription = if (uiState.isPlaying) {
                        "Pausar transmisión en vivo"
                    } else {
                        "Reproducir Bahía Radio Online"
                    },
                ) {
                    AnimatedContent(
                        targetState = uiState.isPlaying,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.8f, animationSpec = tween(180)))
                                .togetherWith(
                                    fadeOut(tween(140)) + scaleOut(targetScale = 0.8f, animationSpec = tween(140)),
                                )
                        },
                        label = "stationPlayIcon",
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = if (uiState.isPlaying) "Pausar" else "Escuchar",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }

                LiquidGlassPillButton(
                    onClick = onShare,
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlass,
                    modifier = Modifier.weight(1f),
                    contentDescription = "Compartir Bahía Radio Online",
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = BahiaTextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Compartir",
                        style = MaterialTheme.typography.labelLarge,
                        color = BahiaTextPrimary,
                    )
                }
            }
        }

        // Secondary Liquid Glass Community Buttons (WhatsApp, Pedir canción, Facebook)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LiquidGlassPillButton(
                    onClick = { onOpenUrl(StationConfig.WHATSAPP_URL) },
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlass,
                    modifier = Modifier.weight(1f),
                    horizontalPadding = 12.dp,
                    minHeight = 48.dp,
                    contentDescription = "Escribir a Bahía Radio Online por WhatsApp",
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_whatsapp),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "WhatsApp",
                        style = MaterialTheme.typography.labelMedium,
                        color = BahiaTextPrimary,
                        maxLines = 1,
                    )
                }

                LiquidGlassPillButton(
                    onClick = onRequestSong,
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlass,
                    modifier = Modifier.weight(1f),
                    horizontalPadding = 12.dp,
                    minHeight = 48.dp,
                    contentDescription = "Pedir una canción en Bahía Radio Online",
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = BahiaTextPrimary,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = "Pedir",
                        style = MaterialTheme.typography.labelMedium,
                        color = BahiaTextPrimary,
                        maxLines = 1,
                    )
                }

                LiquidGlassPillButton(
                    onClick = { onOpenUrl(StationConfig.FACEBOOK_URL) },
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlass,
                    modifier = Modifier.weight(1f),
                    horizontalPadding = 12.dp,
                    minHeight = 48.dp,
                    contentDescription = "Abrir página de Facebook de Bahía Radio Online",
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_facebook),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Facebook",
                        style = MaterialTheme.typography.labelMedium,
                        color = BahiaTextPrimary,
                        maxLines = 1,
                    )
                }
            }
        }

        // Next up editorial strip
        uiState.metadata.nextTrack?.let { next ->
            item {
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = BahiaDivider)
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Siguiente canción: ${next.displayLine}"
                        },
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "A CONTINUACIÓN",
                        style = MaterialTheme.typography.labelSmall,
                        color = BahiaTextMuted,
                    )
                    Text(
                        text = next.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = BahiaTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = next.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BahiaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Tracklist Section Heading
        item {
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = BahiaDivider)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Lo último que sonó",
                style = MaterialTheme.typography.titleLarge,
                color = BahiaTextPrimary,
                modifier = Modifier.semantics { heading() },
            )
        }

        if (uiState.history.isEmpty()) {
            item {
                Text(
                    text = "Cargando historial reciente de la emisora…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BahiaTextMuted,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        } else {
            itemsIndexed(
                items = uiState.history,
                key = { idx, track -> "${idx}_${track.raw}" },
            ) { idx, track ->
                val isCurrentTrack = idx == 0 && currentTitleNormalized.isNotBlank() &&
                    track.title.lowercase().contains(currentTitleNormalized.take(14))

                HistoryTrackRow(
                    number = idx + 1,
                    track = track,
                    isCurrentlyPlaying = isCurrentTrack,
                    isAudioPlaying = uiState.isPlaying,
                    accentColor = uiState.dynamicColors.accent,
                    modifier = Modifier.animateItem(),
                )
            }
        }

        // Clean station bio footer
        item {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = BahiaDivider)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Sobre la emisora",
                style = MaterialTheme.typography.labelLarge,
                color = BahiaTextPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = StationConfig.STATION_BIO,
                style = MaterialTheme.typography.bodyMedium,
                color = BahiaTextSecondary,
            )
        }
    }
}

@Composable
private fun HistoryTrackRow(
    number: Int,
    track: HistoryTrack,
    isCurrentlyPlaying: Boolean,
    isAudioPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val rowBg = if (isCurrentlyPlaying) {
        Color.White.copy(alpha = 0.08f)
    } else {
        Color.Transparent
    }

    val eqScale = if (isCurrentlyPlaying && isAudioPlaying) {
        val transition = rememberInfiniteTransition(label = "eqPulse")
        val pulse by transition.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(650),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "eqScaleValue",
        )
        pulse
    } else {
        1f
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(rowBg)
            .semantics(mergeDescendants = true) {
                contentDescription = if (isCurrentlyPlaying) {
                    "Sonando ahora: ${track.title} de ${track.artist}"
                } else {
                    "Canción $number: ${track.title} de ${track.artist}"
                }
            }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.width(34.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (isCurrentlyPlaying) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            scaleX = eqScale
                            scaleY = eqScale
                        },
                )
            } else {
                Text(
                    text = "%02d".format(number),
                    style = MaterialTheme.typography.labelLarge,
                    color = BahiaTextMuted,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrentlyPlaying) BahiaTextPrimary else BahiaTextPrimary.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = BahiaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
