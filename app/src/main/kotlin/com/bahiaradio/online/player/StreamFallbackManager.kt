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
}

data class ServiceTransportStatus(
    val activeStream: StreamSource = StreamSource.DIRECT,
    val streamPreference: StreamPreference = StreamPreference.AUTO,
    val statusNotice: String? = null,
    val isReconnecting: Boolean = false,
)

/**
 * In-process bridge shared between [RadioPlaybackService] and the UI ViewModel
 * so both reflect the exact same stream source, fallback status, and live metadata.
 */
object RadioServiceBridge {
    private val _transportStatus = MutableStateFlow(ServiceTransportStatus())
    val transportStatus: StateFlow<ServiceTransportStatus> = _transportStatus.asStateFlow()

    private val _liveMetadata = MutableStateFlow(LiveMetadata())
    val liveMetadata: StateFlow<LiveMetadata> = _liveMetadata.asStateFlow()

    fun updateTransport(transform: (ServiceTransportStatus) -> ServiceTransportStatus) {
        _transportStatus.value = transform(_transportStatus.value)
    }

    fun updateMetadata(metadata: LiveMetadata) {
        _liveMetadata.value = metadata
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
