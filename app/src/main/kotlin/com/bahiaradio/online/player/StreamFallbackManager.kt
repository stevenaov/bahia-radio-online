package com.bahiaradio.online.player

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.bahiaradio.online.data.LiveMetadata
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.data.StreamPreference
import com.bahiaradio.online.data.StreamSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object RadioServiceCommands {
    const val ACTION_RECONNECT = "com.bahiaradio.online.ACTION_RECONNECT"
    const val ACTION_SET_STREAM_PREF = "com.bahiaradio.online.ACTION_SET_STREAM_PREF"
    const val EXTRA_STREAM_PREF = "extra_stream_pref"

    const val ACTION_SET_SLEEP_TIMER = "com.bahiaradio.online.ACTION_SET_SLEEP_TIMER"
    const val ACTION_CANCEL_SLEEP_TIMER = "com.bahiaradio.online.ACTION_CANCEL_SLEEP_TIMER"
    const val EXTRA_SLEEP_MINUTES = "extra_sleep_minutes"
    const val SLEEP_END_OF_TRACK = -1
}

enum class SleepTimerMode {
    OFF,
    COUNTDOWN,
    END_OF_TRACK,
}

data class SleepTimerStatus(
    val mode: SleepTimerMode = SleepTimerMode.OFF,
    val remainingSeconds: Int = 0,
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
            "%d:%02d".format(mins, secs)
        }
    }
}

data class ServiceTransportStatus(
    val activeStream: StreamSource = StreamSource.DIRECT,
    val streamPreference: StreamPreference = StreamPreference.AUTO,
    val statusNotice: String? = null,
    val isReconnecting: Boolean = false,
)

/**
 * In-process bridge shared between [RadioPlaybackService] and the UI ViewModel
 * so both reflect the exact same stream source, fallback status, sleep timer, and live metadata.
 */
object RadioServiceBridge {
    private val _transportStatus = MutableStateFlow(ServiceTransportStatus())
    val transportStatus: StateFlow<ServiceTransportStatus> = _transportStatus.asStateFlow()

    private val _liveMetadata = MutableStateFlow(LiveMetadata())
    val liveMetadata: StateFlow<LiveMetadata> = _liveMetadata.asStateFlow()

    private val _sleepTimerStatus = MutableStateFlow(SleepTimerStatus())
    val sleepTimerStatus: StateFlow<SleepTimerStatus> = _sleepTimerStatus.asStateFlow()

    fun updateTransport(transform: (ServiceTransportStatus) -> ServiceTransportStatus) {
        _transportStatus.value = transform(_transportStatus.value)
    }

    fun updateMetadata(metadata: LiveMetadata) {
        _liveMetadata.value = metadata
    }

    fun updateSleepTimer(status: SleepTimerStatus) {
        _sleepTimerStatus.value = status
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
