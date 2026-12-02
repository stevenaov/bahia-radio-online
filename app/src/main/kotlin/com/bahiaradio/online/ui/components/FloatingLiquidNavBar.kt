package com.bahiaradio.online.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.bahiaradio.online.R
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.ui.RadioTab
import com.bahiaradio.online.ui.theme.BahiaTextMuted
import com.bahiaradio.online.ui.theme.BahiaTextPrimary
import com.bahiaradio.online.ui.theme.BahiaTextSecondary
import com.kyant.backdrop.Backdrop

/**
 * Floating Apple iOS-style Liquid Glass pill tab bar.
 */
@Composable
fun FloatingLiquidNavBar(
    selectedTab: RadioTab,
    onSelectTab: (RadioTab) -> Unit,
    backdrop: Backdrop,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    LiquidGlassBarContainer(
        backdrop = backdrop,
        liquidGlassEnabled = liquidGlassEnabled,
        modifier = modifier,
        shape = RoundedCornerShape(50),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavPillItem(
                label = RadioTab.LIVE.label,
                icon = Icons.Rounded.GraphicEq,
                isSelected = selectedTab == RadioTab.LIVE,
                onClick = { onSelectTab(RadioTab.LIVE) },
            )
            NavPillItem(
                label = RadioTab.STATION.label,
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                isSelected = selectedTab == RadioTab.STATION,
                onClick = { onSelectTab(RadioTab.STATION) },
            )
        }
    }
}

@Composable
private fun NavPillItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) Color.White.copy(alpha = 0.18f) else Color.Transparent,
        label = "navPillBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) BahiaTextPrimary else BahiaTextMuted,
        label = "navPillContent",
    )

    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                selected = isSelected
                contentDescription = "Pestaña $label"
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
        )
    }
}

/**
 * Floating Liquid Glass mini-player docked above the bottom nav bar on the Station screen,
 * mirroring the dark pill mini-player in the reference layout.
 */
@Composable
fun FloatingLiquidMiniPlayer(
    title: String,
    artist: String,
    artworkUrl: String?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    backdrop: Backdrop,
    liquidGlassEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    LiquidGlassBarContainer(
        backdrop = backdrop,
        liquidGlassEnabled = liquidGlassEnabled,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClickLabel = "Abrir reproductor en vivo",
                    onClick = onOpenNowPlaying,
                )
                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF131B2A)),
                contentAlignment = Alignment.Center,
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(46.dp),
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.ic_bahia_logo),
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Sonando ahora: $title de $artist. Toca para abrir el reproductor"
                    },
            ) {
                Text(
                    text = title.ifBlank { StationConfig.STATION_NAME },
                    style = MaterialTheme.typography.titleMedium,
                    color = BahiaTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = artist.ifBlank { StationConfig.STATION_SLOGAN },
                    style = MaterialTheme.typography.bodyMedium,
                    color = BahiaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            LiquidGlassIconButton(
                onClick = onTogglePlayPause,
                backdrop = backdrop,
                liquidGlassEnabled = liquidGlassEnabled,
                size = 48.dp,
                contentDescription = if (isPlaying) {
                    "Pausar transmisión en vivo"
                } else {
                    "Reproducir Bahía Radio Online"
                },
                stateDescription = when {
                    isBuffering -> "Conectando"
                    isPlaying -> "Reproduciendo"
                    else -> "En pausa"
                },
            ) {
                if (isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = BahiaTextPrimary,
                        strokeWidth = 2.2.dp,
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = BahiaTextPrimary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
