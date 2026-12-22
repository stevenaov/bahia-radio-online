package com.bahiaradio.online.tile

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.player.RadioPlaybackService
import com.bahiaradio.online.player.RadioServiceBridge
import com.bahiaradio.online.player.RadioServiceCommands

/**
 * Android Quick Settings Tile (F1) to play or pause Bahía Radio Online
 * in a single tap from the notification shade on any screen.
 */
class RadioQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val transport = RadioServiceBridge.transportStatus.value
        val currentlyActive = transport.isPlaying || transport.isBuffering

        val serviceIntent = Intent(applicationContext, RadioPlaybackService::class.java).apply {
            action = RadioServiceCommands.ACTION_SERVICE_TOGGLE_PLAY
        }

        runCatching {
            if (currentlyActive) {
                applicationContext.startService(serviceIntent)
            } else {
                ContextCompat.startForegroundService(applicationContext, serviceIntent)
            }
        }

        // Optimistically flip tile state for immediate tactile & screen-reader feedback
        qsTile?.let { tile ->
            tile.state = if (currentlyActive) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = if (currentlyActive) "En pausa" else "Conectando…"
            }
            tile.updateTile()
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val transport = RadioServiceBridge.transportStatus.value
        val metadata = RadioServiceBridge.liveMetadata.value
        val isActive = transport.isPlaying || transport.isBuffering

        tile.state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Bahía Radio"

        val subtitleText = when {
            transport.isBuffering -> "Conectando…"
            metadata.djName.isNotBlank() && transport.isPlaying -> "En cabina: ${metadata.djName}"
            transport.isPlaying -> metadata.currentTrack?.title ?: "En vivo"
            else -> "En pausa"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subtitleText
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tile.stateDescription = subtitleText
        }
        tile.contentDescription = if (isActive) {
            "${StationConfig.STATION_NAME}, $subtitleText. Toca para pausar"
        } else {
            "${StationConfig.STATION_NAME}, en pausa. Toca para reproducir en vivo"
        }

        tile.updateTile()
    }

    companion object {
        fun requestUpdate(context: Context) {
            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, RadioQuickTileService::class.java),
                )
            }
        }
    }
}
