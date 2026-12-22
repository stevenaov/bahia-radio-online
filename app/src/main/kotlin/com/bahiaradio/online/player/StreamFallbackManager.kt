package com.bahiaradio.online.player

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.bahiaradio.online.data.AudioProfile
import com.bahiaradio.online.data.LiveMetadata
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.data.StreamPreference
import com.bahiaradio.online.data.StreamSource
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object RadioServiceCommands {
    const val ACTION_RECONNECT = "com.bahiaradio.online.ACTION_RECONNECT"
    const val ACTION_SET_STREAM_PREF = "com.bahiaradio.online.ACTION_SET_STREAM_PREF"
    const val EXTRA_STREAM_PREF = "extra_stream_pref"

    const val ACTION_SET_AUDIO_PROFILE = "com.bahiaradio.online.ACTION_SET_AUDIO_PROFILE"
    const val EXTRA_AUDIO_PROFILE = "extra_audio_profile"

    const val ACTION_SET_SLEEP_TIMER = "com.bahiaradio.online.ACTION_SET_SLEEP_TIMER"
    const val ACTION_CANCEL_SLEEP_TIMER = "com.bahiaradio.online.ACTION_CANCEL_SLEEP_TIMER"
    const val EXTRA_SLEEP_MINUTES = "extra_sleep_minutes"
    const val SLEEP_END_OF_TRACK = -1

    // Direct service intent actions (Widget, Quick Settings Tile, Radio Alarm)
    const val ACTION_SERVICE_TOGGLE_PLAY = "com.bahiaradio.online.ACTION_SERVICE_TOGGLE_PLAY"
    const val ACTION_SERVICE_PLAY = "com.bahiaradio.online.ACTION_SERVICE_PLAY"
    const val ACTION_SERVICE_PAUSE = "com.bahiaradio.online.ACTION_SERVICE_PAUSE"
    const val ACTION_SERVICE_ALARM_PLAY = "com.bahiaradio.online.ACTION_SERVICE_ALARM_PLAY"
    const val EXTRA_FADE_IN_SECONDS = "extra_fade_in_seconds"
}

enum class SleepTimerMode {
    OFF,
    COUNTDOWN,
    END_OF_TRACK,
}

data class SleepTimerStatus(
    val mode: SleepTimerMode = SleepTimerMode.OFF,
    val remainingSeconds: Int = 0,
    val selectedPresetMinutes: Int? = null,
    val targetTrackRaw: String? = null,
) {
    val isActive: Boolean
        get() = mode != SleepTimerMode.OFF

    fun formattedBadge(): String = when (mode) {
        SleepTimerMode.OFF -> ""
        SleepTimerMode.END_OF_TRACK -> "Fin de pista"
        SleepTimerMode.COUNTDOWN -> {
            val mins = remainingSeconds / 60
            val secs = remainingSeconds % 60
            "%d:%02d".format(Locale.US, mins, secs)
        }
    }
}

data class ServiceTransportStatus(
    val activeStream: StreamSource = StreamSource.DIRECT,
    val streamPreference: StreamPreference = StreamPreference.AUTO,
    val audioProfile: AudioProfile = AudioProfile.NORMAL,
    val audioSessionId: Int = 0,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val statusNotice: String? = null,
    val isReconnecting: Boolean = false,
)

/**
 * In-process bridge shared between [RadioPlaybackService], the UI ViewModel,
 * the Quick Settings Tile, and the Home Screen Widget so all reflect live state.
 */
object RadioServiceBridge {
    private val _transportStatus = MutableStateFlow(ServiceTransportStatus())
    val transportStatus: StateFlow<ServiceTransportStatus> = _transportStatus.asStateFlow()

    private val _liveMetadata = MutableStateFlow(LiveMetadata())
    val liveMetadata: StateFlow<LiveMetadata> = _liveMetadata.asStateFlow()

    private val _sleepTimerStatus = MutableStateFlow(SleepTimerStatus())
    val sleepTimerStatus: StateFlow<SleepTimerStatus> = _sleepTimerStatus.asStateFlow()

    private val _uiVisible = MutableStateFlow(false)
    val uiVisible: StateFlow<Boolean> = _uiVisible.asStateFlow()

    fun updateTransport(transform: (ServiceTransportStatus) -> ServiceTransportStatus) {
        _transportStatus.value = transform(_transportStatus.value)
    }

    fun updateMetadata(metadata: LiveMetadata) {
        _liveMetadata.value = metadata
    }

    fun updateSleepTimer(status: SleepTimerStatus) {
        _sleepTimerStatus.value = status
    }

    fun setUiVisible(visible: Boolean) {
        _uiVisible.value = visible
    }
}

object AutoMediaCatalog {
    const val ROOT_ID = "bahia_root"
    const val LIVE_AUTO_ID = "bahia_live_auto"
    const val LIVE_HLS_ID = "bahia_live_hls"
    const val LIVE_HTTPS_ID = "bahia_live_https"

    fun rootItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(StationConfig.STATION_NAME)
            .setSubtitle(StationConfig.STATION_SLOGAN)
            .setIsBrowsable(true)
            .setIsPlayable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS)
            .build()
        return MediaItem.Builder()
            .setMediaId(ROOT_ID)
            .setMediaMetadata(metadata)
            .build()
    }

    fun catalogChildren(currentMetadata: LiveMetadata): List<MediaItem> {
        val liveSubtitle = currentMetadata.currentTrack?.displayLine
            ?: StationConfig.STATION_SLOGAN
        val artUri = currentMetadata.artworkUrl?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }

        fun browsablePlayable(
            id: String,
            title: String,
            subtitle: String,
            source: StreamSource,
        ): MediaItem {
            val builder = MediaMetadata.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setArtist(StationConfig.STATION_NAME)
                .setStation(StationConfig.STATION_NAME)
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
            if (artUri != null) {
                builder.setArtworkUri(artUri)
            }
            return MediaItem.Builder()
                .setMediaId(id)
                .setUri(source.url)
                .setMimeType(source.mimeType)
                .setMediaMetadata(builder.build())
                .build()
        }

        return listOf(
            browsablePlayable(
                id = LIVE_AUTO_ID,
                title = "${StationConfig.STATION_NAME} — En vivo",
                subtitle = liveSubtitle,
                source = StreamSource.DIRECT,
            ),
            browsablePlayable(
                id = LIVE_HLS_ID,
                title = "Señal HLS Adaptativo",
                subtitle = "Ideal en carretera y red móvil variable",
                source = StreamSource.HLS,
            ),
            browsablePlayable(
                id = LIVE_HTTPS_ID,
                title = "Señal HTTPS MP3",
                subtitle = "Respaldo universal por puerto 443",
                source = StreamSource.HTTPS_MP3,
            ),
        )
    }

    fun resolveSourceForMediaId(mediaId: String?): StreamSource? = when (mediaId) {
        LIVE_AUTO_ID -> StreamSource.DIRECT
        LIVE_HLS_ID -> StreamSource.HLS
        LIVE_HTTPS_ID -> StreamSource.HTTPS_MP3
        else -> null
    }
}

class StreamFallbackManager(
    initialPreference: StreamPreference = StreamPreference.AUTO,
) {
    private var preference: StreamPreference = initialPreference
    private var orderedSources: List<StreamSource> = sourcesFor(initialPreference)
    private var currentIndex: Int = 0

    val currentSource: StreamSource
        get() = orderedSources[currentIndex]

    fun setPreference(newPreference: StreamPreference): StreamSource {
        preference = newPreference
        orderedSources = sourcesFor(newPreference)
        currentIndex = 0
        return currentSource
    }

    fun resetToPrimary(): StreamSource {
        currentIndex = 0
        return currentSource
    }

    /**
     * Advances to the next fallback stream (e.g. :9532/live -> HLS .m3u8 -> HTTPS MP3).
     * Returns null if all sources in the current pass have been exhausted.
     */
    fun advanceFallback(): StreamSource? {
        return if (currentIndex + 1 < orderedSources.size) {
            currentIndex++
            currentSource
        } else {
            null
        }
    }

    fun buildMediaItem(source: StreamSource = currentSource): MediaItem {
        // IMPORTANT: Do NOT set a static .setTitle() here so ExoPlayer ICY metadata
        // delivered via onMediaMetadataChanged is never masked.
        val stationOnlyMetadata = MediaMetadata.Builder()
            .setStation(StationConfig.STATION_NAME)
            .setSubtitle(StationConfig.STATION_SLOGAN)
            .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
            .build()

        return MediaItem.Builder()
            .setMediaId("bahia_radio_${source.name.lowercase()}")
            .setUri(source.url)
            .setMimeType(source.mimeType)
            .setMediaMetadata(stationOnlyMetadata)
            .build()
    }

    private fun sourcesFor(pref: StreamPreference): List<StreamSource> = when (pref) {
        StreamPreference.AUTO -> listOf(
            StreamSource.DIRECT,
            StreamSource.HLS,
            StreamSource.HTTPS_MP3,
        )
        StreamPreference.HLS_ONLY -> listOf(
            StreamSource.HLS,
            StreamSource.HTTPS_MP3,
        )
        StreamPreference.HTTPS_MP3_ONLY -> listOf(
            StreamSource.HTTPS_MP3,
            StreamSource.HLS,
        )
    }
}
