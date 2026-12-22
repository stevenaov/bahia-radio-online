package com.bahiaradio.online.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.bahiaradio.online.R
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.ui.RadioUiState
import com.bahiaradio.online.ui.components.LiquidGlassIconButton
import com.bahiaradio.online.ui.components.LiquidGlassPlayButton
import com.bahiaradio.online.ui.components.LiveWaveformBar
import com.bahiaradio.online.ui.theme.BahiaAccentBlue
import com.bahiaradio.online.ui.theme.BahiaDeepOcean
import com.bahiaradio.online.ui.theme.BahiaDivider
import com.bahiaradio.online.ui.theme.BahiaLiveRed
import com.bahiaradio.online.ui.theme.BahiaTextMuted
import com.bahiaradio.online.ui.theme.BahiaTextPrimary
import com.bahiaradio.online.ui.theme.BahiaTextSecondary
import com.kyant.backdrop.Backdrop

@Composable
fun NowPlayingScreen(
    uiState: RadioUiState,
    backdrop: Backdrop,
    onTogglePlayPause: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onReconnect: () -> Unit,
    onAnnounceWhatIsPlaying: () -> Unit,
    onShare: () -> Unit,
    onRequestSong: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val liquidGlass = uiState.preferences.liquidGlassEnabled
    val currentTrack = uiState.metadata.currentTrack
    val nextTrack = uiState.metadata.nextTrack
    val displayTitle = currentTrack?.title ?: StationConfig.STATION_NAME
    val displayArtist = when {
        currentTrack != null && currentTrack.artist.isNotBlank() -> currentTrack.artist
        else -> StationConfig.STATION_SLOGAN
    }
    val liveDjName = uiState.metadata.djName.trim()
    val view = LocalView.current

    // F6: Trigger polite system announcement whenever user taps "¿Qué suena?"
    LaunchedEffect(uiState.announcementSeq) {
        val msg = uiState.whatIsPlayingAnnouncement
        if (uiState.announcementSeq > 0 && !msg.isNullOrBlank()) {
            @Suppress("DEPRECATION")
            view.announceForAccessibility(msg)
        }
    }

    val statusText = when {
        uiState.statusNotice != null -> uiState.statusNotice
        uiState.isBuffering -> "Conectando señal en vivo…"
        liveDjName.isNotBlank() -> "EN CABINA • ${liveDjName.uppercase()}"
        uiState.metadata.isOnline -> "EN EL AIRE"
        else -> "FUERA DEL AIRE"
    }

    val nowPlayingDescription = buildString {
        append(if (uiState.metadata.isOnline) "En el aire. " else "Fuera del aire. ")
        if (liveDjName.isNotBlank()) {
            append("Locutor en cabina en vivo: ")
            append(liveDjName)
            append(". ")
        }
        if (uiState.isBuffering) {
            append("Conectando transmisión en vivo. ")
        } else if (uiState.isPlaying) {
            append("Reproduciendo. ")
        } else {
            append("En pausa. ")
        }
        append("Sonando ahora: ")
        append(displayTitle)
        if (displayArtist.isNotBlank() && displayArtist != displayTitle) {
            append(", de ")
            append(displayArtist)
        }
        if (uiState.statusNotice != null) {
            append(". ")
            append(uiState.statusNotice)
        }
    }

    val scrollState = rememberScrollState()

    // Smooth staggered launch entrance (disabled automatically when visual effects are OFF)
    var hasEntered by rememberSaveable { mutableStateOf(!liquidGlass) }
    LaunchedEffect(Unit) {
        hasEntered = true
    }

    val headerAlpha by animateFloatAsState(
        targetValue = if (hasEntered || !liquidGlass) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "headerAlpha",
    )
    val artworkProgress by animateFloatAsState(
        targetValue = if (hasEntered || !liquidGlass) 1f else 0f,
        animationSpec = tween(durationMillis = 480, delayMillis = 60, easing = FastOutSlowInEasing),
        label = "artworkEntrance",
    )
    val controlsProgress by animateFloatAsState(
        targetValue = if (hasEntered || !liquidGlass) 1f else 0f,
        animationSpec = tween(durationMillis = 480, delayMillis = 130, easing = FastOutSlowInEasing),
        label = "controlsEntrance",
    )

    // Apple Music-inspired alive artwork scale when playing vs paused
    val playingArtworkScale by animateFloatAsState(
        targetValue = if (!liquidGlass || uiState.isPlaying) 1f else 0.945f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "playingArtworkScale",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp)
            .padding(top = 12.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top minimal header bar (perfectly circular 40.dp Liquid Glass buttons with proper text weight)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = headerAlpha
                    translationY = (1f - headerAlpha) * (-10.dp.toPx())
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
                    .semantics(mergeDescendants = true) {
                        heading()
                        contentDescription = "${StationConfig.STATION_NAME}, $statusText, señal ${uiState.activeStream.label}"
                    },
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_bahia_logo),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PulsingLiveDot(isLive = uiState.metadata.isOnline)
                        Text(
                            text = if (uiState.metadata.isOnline) "EN EL AIRE" else "SIN SEÑAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = BahiaTextPrimary,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = "${StationConfig.STATION_NAME} • ${uiState.activeStream.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BahiaTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // F6: On-demand "¿Qué suena?" quick summary button
                LiquidGlassIconButton(
                    onClick = onAnnounceWhatIsPlaying,
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlass,
                    size = 40.dp,
                    contentDescription = "Anunciar qué canción suena ahora",
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = BahiaTextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                LiquidGlassIconButton(
                    onClick = onShare,
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlass,
                    size = 40.dp,
                    contentDescription = "Compartir Bahía Radio Online",
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = BahiaTextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }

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

        // F6: Clean transient summary banner when user taps "¿Qué suena?"
        AnimatedVisibility(
            visible = !uiState.whatIsPlayingAnnouncement.isNullOrBlank(),
            enter = fadeIn(tween(220)) + expandVertically(tween(220)),
            exit = fadeOut(tween(180)) + shrinkVertically(tween(180)),
        ) {
            uiState.whatIsPlayingAnnouncement?.let { announcement ->
                Row(
                    modifier = Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(BahiaAccentBlue.copy(alpha = 0.16f))
                        .border(1.dp, BahiaAccentBlue.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = BahiaAccentBlue,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = announcement,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BahiaTextPrimary,
                    )
                }
            }
        }

        // Prominent Live DJ Banner when a host is live in the booth (`locutor` non-empty)
        AnimatedVisibility(
            visible = liveDjName.isNotBlank(),
            enter = fadeIn(tween(280)) + expandVertically(tween(280)),
            exit = fadeOut(tween(200)) + shrinkVertically(tween(200)),
        ) {
            LiveDjBanner(
                djName = liveDjName,
                modifier = Modifier
                    .padding(top = 14.dp)
                    .fillMaxWidth(),
            )
        }

        Spacer(modifier = Modifier.height(if (liveDjName.isNotBlank()) 18.dp else 28.dp))

        // Hero Artwork / Official SVG Logo emblem
        HeroArtworkFrame(
            artworkUrl = uiState.metadata.artworkUrl,
            accentColor = uiState.dynamicColors.accent,
            isPlaying = uiState.isPlaying,
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .widthIn(max = 296.dp)
                .aspectRatio(1f)
                .graphicsLayer {
                    val entranceScale = 0.93f + 0.07f * artworkProgress
                    val finalScale = entranceScale * playingArtworkScale
                    scaleX = finalScale
                    scaleY = finalScale
                    alpha = artworkProgress
                    translationY = (1f - artworkProgress) * 18.dp.toPx()
                },
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Unified Now Playing Row: Favorite (left) | Title & Artist (center, merged) | Sleep Timer (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = controlsProgress
                    translationY = (1f - controlsProgress) * 14.dp.toPx()
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val isFavorite = uiState.isCurrentTrackFavorite
            val canFavorite = currentTrack != null

            LiquidGlassIconButton(
                onClick = onToggleFavorite,
                backdrop = backdrop,
                liquidGlassEnabled = liquidGlass,
                size = 40.dp,
                enabled = canFavorite,
                tint = if (isFavorite) BahiaLiveRed else Color.Unspecified,
                contentDescription = when {
                    !canFavorite -> "Guardar en favoritas disponible al cargar canción"
                    isFavorite -> "Quitar $displayTitle de canciones favoritas"
                    else -> "Guardar $displayTitle en canciones favoritas"
                },
                stateDescription = if (isFavorite) "En favoritas" else "No guardada",
            ) {
                AnimatedContent(
                    targetState = isFavorite,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.72f, animationSpec = tween(180)))
                            .togetherWith(
                                fadeOut(tween(140)) + scaleOut(targetScale = 0.72f, animationSpec = tween(140)),
                            )
                    },
                    label = "favoriteIconMorph",
                ) { fav ->
                    Icon(
                        imageVector = if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = if (fav) Color(0xFFFF4D6D) else BahiaTextSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = nowPlayingDescription
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedContent(
                    targetState = displayTitle to displayArtist,
                    transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(220)) },
                    label = "trackTextTransition",
                ) { (title, artist) ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = BahiaTextPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = artist,
                            style = MaterialTheme.typography.bodyLarge,
                            color = BahiaTextSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            val timerActive = uiState.sleepTimer.isActive
            LiquidGlassIconButton(
                onClick = onOpenSleepTimer,
                backdrop = backdrop,
                liquidGlassEnabled = liquidGlass,
                size = 40.dp,
                tint = if (timerActive) BahiaAccentBlue else Color.Unspecified,
                contentDescription = if (timerActive) {
                    "Temporizador de apagado activo: ${uiState.sleepTimer.formattedBadge()}"
                } else {
                    "Abrir temporizador de apagado"
                },
                stateDescription = if (timerActive) "Activo" else "Desactivado",
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = null,
                    tint = if (timerActive) Color.White else BahiaTextSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        // C1: Only transient network/status notices use LiveRegionMode.Polite; NEVER the ticking timer!
        if (uiState.statusNotice != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = uiState.statusNotice,
                style = MaterialTheme.typography.labelMedium,
                color = uiState.dynamicColors.accent,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        } else if (uiState.sleepTimer.isActive) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Temporizador activo • ${uiState.sleepTimer.formattedBadge()}",
                style = MaterialTheme.typography.labelMedium,
                color = uiState.dynamicColors.accent,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // C5: Self-contained live waveform bar with isolated 1-second local clock
        LiveWaveformBar(
            baseElapsedSeconds = uiState.metadata.elapsedSeconds,
            durationSeconds = uiState.metadata.durationSeconds,
            fetchedAtElapsedRealtimeMs = uiState.metadata.fetchedAtElapsedRealtimeMs,
            isPlaying = uiState.isPlaying,
            accentColor = uiState.dynamicColors.accent,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(26.dp))

        // Apple iOS-style Liquid Glass Transport Controls Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = controlsProgress
                    translationY = (1f - controlsProgress) * 16.dp.toPx()
                },
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidGlassIconButton(
                onClick = onReconnect,
                backdrop = backdrop,
                liquidGlassEnabled = liquidGlass,
                size = 52.dp,
                contentDescription = "Reconectar transmisión en vivo",
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = BahiaTextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }

            LiquidGlassPlayButton(
                onClick = onTogglePlayPause,
                backdrop = backdrop,
                liquidGlassEnabled = liquidGlass,
                accentColor = if (liquidGlass) uiState.dynamicColors.accent else BahiaAccentBlue,
                size = 80.dp,
                contentDescription = if (uiState.isPlaying || uiState.isBuffering) {
                    "Pausar transmisión en vivo"
                } else {
                    "Reproducir Bahía Radio Online"
                },
                stateDescription = when {
                    uiState.isBuffering -> "Conectando"
                    uiState.isPlaying -> "Reproduciendo en vivo"
                    else -> "En pausa"
                },
            ) {
                val buttonState = when {
                    uiState.isBuffering -> 0
                    uiState.isPlaying -> 1
                    else -> 2
                }
                AnimatedContent(
                    targetState = buttonState,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.78f, animationSpec = tween(180)))
                            .togetherWith(
                                fadeOut(tween(140)) + scaleOut(targetScale = 0.78f, animationSpec = tween(140)),
                            )
                    },
                    label = "playIconMorph",
                ) { state ->
                    when (state) {
                        0 -> CircularProgressIndicator(
                            modifier = Modifier.size(32.dp),
                            color = Color.White,
                            strokeWidth = 3.dp,
                        )
                        1 -> Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(38.dp),
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
            }

            LiquidGlassIconButton(
                onClick = onRequestSong,
                backdrop = backdrop,
                liquidGlassEnabled = liquidGlass,
                size = 52.dp,
                contentDescription = "Pedir una canción en Bahía Radio Online",
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = BahiaTextPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Clean unboxed "A continuación" strip
        if (nextTrack != null) {
            Spacer(modifier = Modifier.height(28.dp))
            HorizontalDivider(
                color = BahiaDivider,
                modifier = Modifier.fillMaxWidth(0.88f),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = "A continuación: ${nextTrack.displayLine}"
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "A CONTINUACIÓN",
                    style = MaterialTheme.typography.labelSmall,
                    color = BahiaTextMuted,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = nextTrack.displayLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BahiaTextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HeroArtworkFrame(
    artworkUrl: String?,
    accentColor: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(34.dp)
    val context = LocalContext.current
    val shadowElevation by animateDpAsState(
        targetValue = if (isPlaying) 32.dp else 16.dp,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "artworkShadow",
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = accentColor.copy(alpha = 0.52f),
                spotColor = accentColor.copy(alpha = 0.68f),
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF152238),
                        BahiaDeepOcean,
                        Color(0xFF0A101C),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.14f),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!artworkUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .crossfade(450)
                    .build(),
                contentDescription = "Carátula de la canción en reproducción",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { StationLogoArtworkFallback() },
                error = { StationLogoArtworkFallback() },
            )
        } else {
            StationLogoArtworkFallback()
        }
    }
}

@Composable
private fun StationLogoArtworkFallback() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_bahia_logo),
            contentDescription = "Logo oficial de Bahía Radio Online",
            modifier = Modifier.size(132.dp),
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "BAHÍA RADIO ONLINE",
            color = BahiaTextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.6.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = StationConfig.STATION_SLOGAN.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = BahiaTextSecondary,
        )
    }
}

@Composable
private fun LiveDjBanner(
    djName: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(BahiaLiveRed.copy(alpha = 0.16f))
            .border(
                width = 1.dp,
                color = BahiaLiveRed.copy(alpha = 0.45f),
                shape = shape,
            )
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "Locutor en cabina en vivo: $djName"
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = null,
            tint = BahiaLiveRed,
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PulsingLiveDot(isLive = true)
                Text(
                    text = "EN CABINA EN VIVO",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFB3BC),
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = djName,
                style = MaterialTheme.typography.titleMedium,
                color = BahiaTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PulsingLiveDot(isLive: Boolean) {
    val alpha = if (isLive) {
        val transition = rememberInfiniteTransition(label = "liveDot")
        val animated by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "liveDotAlpha",
        )
        animated
    } else {
        0.55f
    }

    Box(
        modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(
                if (isLive) BahiaLiveRed.copy(alpha = alpha) else BahiaTextMuted,
            ),
    )
}
