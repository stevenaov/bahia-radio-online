package com.bahiaradio.online.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bahiaradio.online.R
import com.bahiaradio.online.alarm.RadioAlarmScheduler
import com.bahiaradio.online.data.FavoriteSong
import com.bahiaradio.online.data.HistoryTrack
import com.bahiaradio.online.data.ScheduleDay
import com.bahiaradio.online.data.ScheduleSlot
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.ui.RadioUiState
import com.bahiaradio.online.ui.components.LiquidGlassIconButton
import com.bahiaradio.online.ui.components.LiquidGlassPillButton
import com.bahiaradio.online.ui.theme.BahiaAccentBlue
import com.bahiaradio.online.ui.theme.BahiaDeepOcean
import com.bahiaradio.online.ui.theme.BahiaDivider
import com.bahiaradio.online.ui.theme.BahiaLiveRed
import com.bahiaradio.online.ui.theme.BahiaSurfaceElevated
import com.bahiaradio.online.ui.theme.BahiaTextMuted
import com.bahiaradio.online.ui.theme.BahiaTextPrimary
import com.bahiaradio.online.ui.theme.BahiaTextSecondary
import com.kyant.backdrop.Backdrop
import java.util.Calendar
import java.util.Locale

private enum class StationListMode {
    RECENT,
    FAVORITES,
    SCHEDULE,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationHistoryScreen(
    uiState: RadioUiState,
    backdrop: Backdrop,
    onTogglePlayPause: () -> Unit,
    onShare: () -> Unit,
    onShareSong: (String) -> Unit,
    onRequestSong: (String?) -> Unit,
    onToggleFavoriteTrack: (title: String, artist: String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onToggleProgramReminder: (ScheduleSlot) -> Unit,
    onOpenRadioAlarm: () -> Unit,
    onRefreshStation: () -> Unit,
    onRetryHistory: () -> Unit,
    onRetrySchedule: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val liquidGlass = uiState.preferences.liquidGlassEnabled
    val currentTitleNormalized = uiState.metadata.currentTrack?.title?.lowercase().orEmpty()
    val favoriteKeys = uiState.favorites.mapTo(HashSet()) { it.key }
    val reminderIds = uiState.programReminders.mapTo(HashSet()) { it.slotId }
    var listMode by rememberSaveable { mutableStateOf(StationListMode.RECENT) }
    var favoritesFilter by rememberSaveable { mutableStateOf("") }

    val filteredFavorites = remember(uiState.favorites, favoritesFilter) {
        val q = favoritesFilter.trim().lowercase()
        if (q.isBlank()) {
            uiState.favorites
        } else {
            uiState.favorites.filter {
                it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
            }
        }
    }

    val todayIsoDay = remember {
        RadioAlarmScheduler.calendarDayToIso(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    }

    PullToRefreshBox(
        isRefreshing = uiState.catalog.isRefreshing,
        onRefresh = onRefreshStation,
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 24.dp,
                end = 24.dp,
                top = 12.dp,
                bottom = 188.dp,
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

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidGlassIconButton(
                            onClick = onOpenRadioAlarm,
                            backdrop = backdrop,
                            liquidGlassEnabled = liquidGlass,
                            size = 40.dp,
                            tint = if (uiState.radioAlarm.enabled) BahiaAccentBlue else Color.Unspecified,
                            contentDescription = if (uiState.radioAlarm.enabled) {
                                "Despertador activo a las ${uiState.radioAlarm.formattedTime()}"
                            } else {
                                "Configurar despertador con la radio"
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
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
            }

            // Station Hero Header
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
                        if (uiState.metadata.djName.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = BahiaLiveRed,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "En cabina: ${uiState.metadata.djName.trim()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFFFB3BC),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Dual Primary Liquid Glass Action Buttons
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

            // Secondary Liquid Glass Community Buttons (Saludo WhatsApp, Pedir canción, Facebook)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassPillButton(
                        onClick = {
                            val greetingUrl = StationConfig.buildWhatsAppGreetingUrl(
                                uiState.metadata.currentTrack?.displayLine,
                            )
                            onOpenUrl(greetingUrl)
                        },
                        backdrop = backdrop,
                        liquidGlassEnabled = liquidGlass,
                        modifier = Modifier.weight(1f),
                        horizontalPadding = 12.dp,
                        minHeight = 48.dp,
                        contentDescription = "Enviar saludo a cabina de Bahía Radio Online por WhatsApp",
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_whatsapp),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Saludo",
                            style = MaterialTheme.typography.labelMedium,
                            color = BahiaTextPrimary,
                            maxLines = 1,
                        )
                    }

                    LiquidGlassPillButton(
                        onClick = { onRequestSong(null) },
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

            // 3-Way Segmented Switcher: Lo último | Favoritas | Programación (F3 + F7)
            item {
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = BahiaDivider)
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(BahiaSurfaceElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SegmentTab(
                        label = "Lo último",
                        isSelected = listMode == StationListMode.RECENT,
                        onClick = { listMode = StationListMode.RECENT },
                        modifier = Modifier.weight(1f),
                    )
                    SegmentTab(
                        label = if (uiState.favorites.isEmpty()) {
                            "Favoritas"
                        } else {
                            "Fav. (${uiState.favorites.size})"
                        },
                        isSelected = listMode == StationListMode.FAVORITES,
                        onClick = { listMode = StationListMode.FAVORITES },
                        modifier = Modifier.weight(1f),
                    )
                    SegmentTab(
                        label = "Programación",
                        isSelected = listMode == StationListMode.SCHEDULE,
                        onClick = { listMode = StationListMode.SCHEDULE },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            when (listMode) {
                StationListMode.RECENT -> {
                    val history = uiState.catalog.history
                    if (history.isEmpty() && uiState.catalog.historyError != null) {
                        item {
                            RetryStateCard(
                                message = uiState.catalog.historyError,
                                buttonLabel = "Reintentar",
                                onRetry = onRetryHistory,
                            )
                        }
                    } else if (history.isEmpty()) {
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
                            items = history,
                            key = { idx, track -> "hist_${idx}_${track.raw}" },
                        ) { idx, track ->
                            val isCurrentTrack = idx == 0 && currentTitleNormalized.isNotBlank() &&
                                track.title.lowercase().contains(currentTitleNormalized.take(14))
                            val isFav = FavoriteSong.keyFor(track.title, track.artist) in favoriteKeys
                            val displayLine = if (track.artist.isNotBlank() && track.artist != StationConfig.STATION_NAME) {
                                "${track.title} — ${track.artist}"
                            } else {
                                track.title
                            }

                            HistoryTrackRow(
                                number = idx + 1,
                                track = track,
                                isCurrentlyPlaying = isCurrentTrack,
                                isAudioPlaying = uiState.isPlaying,
                                isFavorite = isFav,
                                accentColor = uiState.dynamicColors.accent,
                                onToggleFavorite = { onToggleFavoriteTrack(track.title, track.artist) },
                                onRequestSong = { onRequestSong(track.title) },
                                onShareSong = { onShareSong(displayLine) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }

                StationListMode.FAVORITES -> {
                    if (uiState.favorites.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FavoriteBorder,
                                    contentDescription = null,
                                    tint = BahiaTextMuted,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    text = "Aún no tienes canciones favoritas",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BahiaTextPrimary,
                                )
                                Text(
                                    text = "Toca el corazón en el reproductor o en el historial para guardar tus canciones preferidas.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BahiaTextSecondary,
                                )
                            }
                        }
                    } else {
                        // F7: Search/filter bar inside Favorites when user has 4+ saved tracks
                        if (uiState.favorites.size >= 4) {
                            item(key = "fav_filter_bar") {
                                OutlinedTextField(
                                    value = favoritesFilter,
                                    onValueChange = { favoritesFilter = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    placeholder = {
                                        Text(
                                            text = "Filtrar favoritas por título o artista…",
                                            color = BahiaTextMuted,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = BahiaTextSecondary,
                                        )
                                    },
                                    trailingIcon = {
                                        if (favoritesFilter.isNotEmpty()) {
                                            IconButton(onClick = { favoritesFilter = "" }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Limpiar filtro de favoritas",
                                                    tint = BahiaTextSecondary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(22.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = BahiaTextPrimary,
                                        unfocusedTextColor = BahiaTextPrimary,
                                        focusedContainerColor = BahiaSurfaceElevated,
                                        unfocusedContainerColor = BahiaSurfaceElevated,
                                        focusedBorderColor = BahiaAccentBlue,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
                                        cursorColor = BahiaAccentBlue,
                                    ),
                                )
                            }
                        }

                        if (filteredFavorites.isEmpty()) {
                            item {
                                Text(
                                    text = "Ninguna favorita coincide con \"$favoritesFilter\".",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BahiaTextMuted,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        } else {
                            items(
                                items = filteredFavorites,
                                key = { fav -> "fav_${fav.key}" },
                            ) { favorite ->
                                FavoriteTrackRow(
                                    favorite = favorite,
                                    onRequestThisSong = { onRequestSong(favorite.title) },
                                    onRemove = { onRemoveFavorite(favorite.key) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }

                StationListMode.SCHEDULE -> {
                    val schedule = uiState.catalog.schedule
                    if (schedule.days.isEmpty() && uiState.catalog.scheduleError != null) {
                        item {
                            RetryStateCard(
                                message = uiState.catalog.scheduleError,
                                buttonLabel = "Reintentar",
                                onRetry = onRetrySchedule,
                            )
                        }
                    } else if (schedule.days.isEmpty()) {
                        item {
                            Text(
                                text = "Cargando programación semanal…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BahiaTextMuted,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    } else {
                        if (schedule.stationNote.isNotBlank()) {
                            item(key = "schedule_note") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = uiState.dynamicColors.accent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = schedule.stationNote,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BahiaTextSecondary,
                                    )
                                }
                            }
                        }

                        // Put today's schedule first for instant relevance, followed by the rest of the week
                        val orderedDays = schedule.days.sortedBy { day ->
                            val diff = day.dayOfWeek - todayIsoDay
                            if (diff >= 0) diff else diff + 7
                        }

                        items(
                            items = orderedDays,
                            key = { day -> "day_${day.dayOfWeek}" },
                        ) { day ->
                            ScheduleDayCard(
                                day = day,
                                isToday = day.dayOfWeek == todayIsoDay,
                                reminderIds = reminderIds,
                                accentColor = uiState.dynamicColors.accent,
                                onToggleReminder = onToggleProgramReminder,
                            )
                        }

                        item(key = "schedule_alarm_cta") {
                            LiquidGlassPillButton(
                                onClick = onOpenRadioAlarm,
                                backdrop = backdrop,
                                liquidGlassEnabled = liquidGlass,
                                tint = if (uiState.radioAlarm.enabled) BahiaAccentBlue else Color.Unspecified,
                                modifier = Modifier.fillMaxWidth(),
                                contentDescription = "Configurar despertador diario con Bahía Radio Online",
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Alarm,
                                    contentDescription = null,
                                    tint = BahiaTextPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (uiState.radioAlarm.enabled) {
                                        "Despertador activo (${uiState.radioAlarm.formattedTime()})"
                                    } else {
                                        "Configurar despertador con la radio"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BahiaTextPrimary,
                                )
                            }
                        }
                    }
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
                Spacer(modifier = Modifier.height(14.dp))
                LiquidGlassPillButton(
                    onClick = onOpenAbout,
                    backdrop = backdrop,
                    liquidGlassEnabled = liquidGlass,
                    modifier = Modifier.fillMaxWidth(),
                    contentDescription = "Abrir Acerca de la aplicación y enlaces oficiales",
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = BahiaTextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Acerca de y enlaces oficiales",
                        style = MaterialTheme.typography.labelLarge,
                        color = BahiaTextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun RetryStateCard(
    message: String,
    buttonLabel: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = BahiaTextSecondary,
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(BahiaAccentBlue)
                .clickable(onClick = onRetry)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = buttonLabel,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun ScheduleDayCard(
    day: ScheduleDay,
    isToday: Boolean,
    reminderIds: Set<String>,
    accentColor: Color,
    onToggleReminder: (ScheduleSlot) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (isToday) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.04f),
            )
            .border(
                width = 1.dp,
                color = if (isToday) accentColor.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(20.dp),
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = day.dayName,
                style = MaterialTheme.typography.titleMedium,
                color = BahiaTextPrimary,
                modifier = Modifier.semantics { heading() },
            )
            if (isToday) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accentColor.copy(alpha = 0.24f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "HOY",
                        style = MaterialTheme.typography.labelSmall,
                        color = BahiaTextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        if (day.slots.isEmpty()) {
            Text(
                text = day.fallbackSummary.ifBlank { "Todo el día: Música continua." },
                style = MaterialTheme.typography.bodyMedium,
                color = BahiaTextSecondary,
            )
        } else {
            day.slots.forEachIndexed { index, slot ->
                if (index > 0) {
                    HorizontalDivider(color = BahiaDivider)
                }
                val hasReminder = slot.id in reminderIds
                val canRemind = slot.startHour != null && slot.startMinute != null
                val timeRange = if (slot.endTime.isNotBlank()) {
                    "${slot.startTime} – ${slot.endTime}"
                } else {
                    slot.startTime
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "${day.dayName}, $timeRange: ${slot.title}"
                            },
                    ) {
                        if (timeRange.isNotBlank()) {
                            Text(
                                text = timeRange,
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                            )
                        }
                        Text(
                            text = slot.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = BahiaTextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (slot.description.isNotBlank()) {
                            Text(
                                text = slot.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = BahiaTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (canRemind) {
                        IconButton(onClick = { onToggleReminder(slot) }) {
                            Icon(
                                imageVector = if (hasReminder) {
                                    Icons.Rounded.NotificationsActive
                                } else {
                                    Icons.Rounded.NotificationsNone
                                },
                                contentDescription = if (hasReminder) {
                                    "Quitar recordatorio de ${slot.title}"
                                } else {
                                    "Activar recordatorio 10 minutos antes de ${slot.title}"
                                },
                                tint = if (hasReminder) accentColor else BahiaTextMuted,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentTab(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (isSelected) Color.White.copy(alpha = 0.14f) else Color.Transparent,
        label = "segmentBg",
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) BahiaTextPrimary else BahiaTextMuted,
        label = "segmentText",
    )

    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                selected = isSelected
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HistoryTrackRow(
    number: Int,
    track: HistoryTrack,
    isCurrentlyPlaying: Boolean,
    isAudioPlaying: Boolean,
    isFavorite: Boolean,
    accentColor: Color,
    onToggleFavorite: () -> Unit,
    onRequestSong: () -> Unit,
    onShareSong: () -> Unit,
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
            .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {
                    contentDescription = if (isCurrentlyPlaying) {
                        "Sonando ahora: ${track.title} de ${track.artist}"
                    } else {
                        "Canción $number: ${track.title} de ${track.artist}"
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.width(30.dp),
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
                        text = "%02d".format(Locale.US, number),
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

        // F7: Quick actions directly from History (Request, Share, Favorite)
        IconButton(
            onClick = onRequestSong,
            modifier = Modifier.size(38.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = "Pedir ${track.title} en la emisora",
                tint = BahiaTextMuted,
                modifier = Modifier.size(18.dp),
            )
        }

        IconButton(
            onClick = onShareSong,
            modifier = Modifier.size(38.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = "Compartir ${track.title}",
                tint = BahiaTextMuted,
                modifier = Modifier.size(17.dp),
            )
        }

        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isFavorite) {
                    "Quitar ${track.title} de favoritas"
                } else {
                    "Guardar ${track.title} en favoritas"
                },
                tint = if (isFavorite) Color(0xFFFF4D6D) else BahiaTextMuted,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun FavoriteTrackRow(
    favorite: FavoriteSong,
    onRequestThisSong: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Favorita: ${favorite.title}, de ${favorite.artist}"
                },
        ) {
            Text(
                text = favorite.title,
                style = MaterialTheme.typography.titleMedium,
                color = BahiaTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = favorite.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = BahiaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Clean high-contrast pill inside LazyColumn (keeps scrolling fast and obeys Liquid Glass rules)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(BahiaAccentBlue)
                .semantics {
                    role = Role.Button
                    contentDescription = "Buscar y pedir ${favorite.title} en la emisora"
                }
                .clickable(onClick = onRequestThisSong)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Pedir",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
            )
        }

        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Quitar ${favorite.title} de favoritas",
                tint = BahiaTextMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
