package com.bahiaradio.online.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.bahiaradio.online.data.StationConfig
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Wraps ExoPlayer so live metadata from the public JSON API (title, artist, HD cover art)
 * updates the Android MediaSession notification, lock screen, and Bluetooth displays
 * seamlessly without restarting the live audio stream, while falling back to ICY metadata
 * whenever JSON metadata is unavailable.
 */
@OptIn(UnstableApi::class)
class LiveMetadataForwardingPlayer(
    player: Player,
) : ForwardingPlayer(player) {

    private val registeredListeners = CopyOnWriteArraySet<Player.Listener>()

    @Volatile
    private var apiOverrideMetadata: MediaMetadata? = null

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

    override fun play() {
        when (playbackState) {
            STATE_IDLE, STATE_ENDED -> {
                prepare()
                super.play()
            }
            else -> {
                if (isCurrentMediaItemLive) {
                    seekToDefaultPosition()
                }
                super.play()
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

        val cleanArtist = when {
            !djName.isNullOrBlank() -> "En vivo: $djName"
            !artist.isNullOrBlank() && artist != StationConfig.STATION_NAME -> artist.trim()
            else -> StationConfig.STATION_NAME
        }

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
}
