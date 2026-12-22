package com.bahiaradio.online.player

import android.net.Uri
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.bahiaradio.online.data.StationConfig
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Wraps ExoPlayer so live metadata from the public JSON API (title, artist, HD cover art)
 * updates the Android MediaSession notification, lock screen, Android Auto, and Bluetooth displays
 * seamlessly without restarting the live audio stream, while jumping back to the live edge
 * whenever resuming after a pause (including progressive MP3 Icecast streams).
 */
@OptIn(UnstableApi::class)
class LiveMetadataForwardingPlayer(
    player: Player,
    private val onEmptyMediaItemPlayRequested: () -> Unit = {},
    private val onRefreshLiveEdgeRequested: () -> Unit = {},
) : ForwardingPlayer(player) {

    private val registeredListeners = CopyOnWriteArraySet<Player.Listener>()

    @Volatile
    private var apiOverrideMetadata: MediaMetadata? = null

    @Volatile
    private var pausedAtElapsedMs: Long = 0L

    override fun addListener(listener: Player.Listener) {
        registeredListeners.add(listener)
        super.addListener(listener)
    }

    override fun removeListener(listener: Player.Listener) {
        registeredListeners.remove(listener)
        super.removeListener(listener)
    }

    override fun getMediaMetadata(): MediaMetadata {
        return apiOverrideMetadata ?: mergeWithStationDefaults(super.getMediaMetadata())
    }

    override fun pause() {
        pausedAtElapsedMs = SystemClock.elapsedRealtime()
        super.pause()
    }

    override fun play() {
        if (mediaItemCount == 0) {
            onEmptyMediaItemPlayRequested()
            return
        }

        val pausedDurationMs = if (pausedAtElapsedMs > 0L) {
            SystemClock.elapsedRealtime() - pausedAtElapsedMs
        } else {
            0L
        }
        pausedAtElapsedMs = 0L

        when (playbackState) {
            STATE_IDLE, STATE_ENDED -> {
                prepare()
                super.play()
            }
            else -> {
                if (isCurrentMediaItemLive) {
                    seekToDefaultPosition()
                    super.play()
                } else if (pausedDurationMs >= STALE_PAUSE_THRESHOLD_MS) {
                    // Progressive Icecast MP3 streams are not flagged live by ExoPlayer;
                    // refresh the stream so resuming after a pause jumps to the live edge.
                    onRefreshLiveEdgeRequested()
                } else {
                    super.play()
                }
            }
        }
    }

    fun updateApiMetadata(
        title: String?,
        artist: String?,
        artworkUrl: String?,
        djName: String?,
    ) {
        val cleanTitle = title?.trim().orEmpty()
        if (cleanTitle.isBlank()) {
            apiOverrideMetadata = null
            notifyMetadataChanged()
            return
        }

        val cleanArtist = buildDisplayArtist(artist, djName)

        val builder = MediaMetadata.Builder()
            .setTitle(cleanTitle)
            .setDisplayTitle(cleanTitle)
            .setArtist(cleanArtist)
            .setStation(StationConfig.STATION_NAME)
            .setSubtitle(StationConfig.STATION_SLOGAN)
            .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)

        if (!artworkUrl.isNullOrBlank()) {
            builder.setArtworkUri(Uri.parse(artworkUrl))
        }

        val next = builder.build()
        if (next != apiOverrideMetadata) {
            apiOverrideMetadata = next
            notifyMetadataChanged()
        }
    }

    private fun mergeWithStationDefaults(raw: MediaMetadata): MediaMetadata {
        val icyTitle = raw.title?.toString()?.trim()
            ?: raw.displayTitle?.toString()?.trim()
            ?: ""

        return if (icyTitle.isNotBlank()) {
            raw.buildUpon()
                .setStation(StationConfig.STATION_NAME)
                .setSubtitle(StationConfig.STATION_SLOGAN)
                .build()
        } else {
            MediaMetadata.Builder()
                .setDisplayTitle(StationConfig.STATION_NAME)
                .setArtist(StationConfig.STATION_SLOGAN)
                .setStation(StationConfig.STATION_NAME)
                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                .build()
        }
    }

    private fun notifyMetadataChanged() {
        val current = mediaMetadata
        registeredListeners.forEach { listener ->
            listener.onMediaMetadataChanged(current)
        }
    }

    companion object {
        private const val STALE_PAUSE_THRESHOLD_MS = 10_000L

        fun buildDisplayArtist(artist: String?, djName: String?): String {
            val cleanDj = djName?.trim().orEmpty()
            val cleanArtist = artist?.trim().orEmpty()
                .takeUnless { it.equals(StationConfig.STATION_NAME, ignoreCase = true) }
                .orEmpty()

            return when {
                cleanDj.isNotBlank() && cleanArtist.isNotBlank() -> "En vivo: $cleanDj • $cleanArtist"
                cleanDj.isNotBlank() -> "En vivo: $cleanDj"
                cleanArtist.isNotBlank() -> cleanArtist
                else -> StationConfig.STATION_NAME
            }
        }
    }
}
