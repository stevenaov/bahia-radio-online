package com.bahiaradio.online.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.bahiaradio.online.MainActivity
import com.bahiaradio.online.R
import com.bahiaradio.online.data.StationConfig
import com.bahiaradio.online.player.RadioPlaybackService
import com.bahiaradio.online.player.RadioServiceBridge
import com.bahiaradio.online.player.RadioServiceCommands
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Lightweight, HyperOS-safe Home Screen Widget (F2) displaying current song,
 * live booth host badge, album artwork, and a direct Play/Pause control.
 */
class BahiaRadioWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgetsAsync(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_TOGGLE_PLAY -> {
                val transport = RadioServiceBridge.transportStatus.value
                val isActive = transport.isPlaying || transport.isBuffering
                val serviceIntent = Intent(context.applicationContext, RadioPlaybackService::class.java).apply {
                    action = RadioServiceCommands.ACTION_SERVICE_TOGGLE_PLAY
                }
                runCatching {
                    if (isActive) {
                        context.applicationContext.startService(serviceIntent)
                    } else {
                        ContextCompat.startForegroundService(context.applicationContext, serviceIntent)
                    }
                }
            }

            ACTION_WIDGET_REFRESH -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, BahiaRadioWidgetProvider::class.java),
                )
                if (ids.isNotEmpty()) {
                    updateWidgetsAsync(context, manager, ids)
                }
            }
        }
    }

    private fun updateWidgetsAsync(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val appContext = context.applicationContext
        // Paint immediately with current bridge state & fallback logo
        val initialViews = buildRemoteViews(appContext, artworkBitmap = null)
        appWidgetIds.forEach { id ->
            runCatching { appWidgetManager.updateAppWidget(id, initialViews) }
        }

        val artworkUrl = RadioServiceBridge.liveMetadata.value.artworkUrl
        if (artworkUrl.isNullOrBlank()) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val request = ImageRequest.Builder(appContext)
                    .data(artworkUrl)
                    .allowHardware(false)
                    .size(160)
                    .build()
                val bitmap = runCatching {
                    val res = appContext.imageLoader.execute(request)
                    ((res as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                }.getOrNull()

                if (bitmap != null && !bitmap.isRecycled) {
                    val updatedViews = buildRemoteViews(appContext, artworkBitmap = bitmap)
                    appWidgetIds.forEach { id ->
                        runCatching { appWidgetManager.updateAppWidget(id, updatedViews) }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun buildRemoteViews(context: Context, artworkBitmap: Bitmap?): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_bahia_radio)
        val transport = RadioServiceBridge.transportStatus.value
        val metadata = RadioServiceBridge.liveMetadata.value

        val isPlaying = transport.isPlaying
        val isBuffering = transport.isBuffering
        val title = metadata.currentTrack?.title ?: StationConfig.STATION_NAME
        val artist = metadata.currentTrack?.artist ?: StationConfig.STATION_SLOGAN
        val statusBadge = when {
            isBuffering -> "CONECTANDO…"
            metadata.djName.isNotBlank() -> "EN CABINA • ${metadata.djName.uppercase()}"
            isPlaying -> "EN EL AIRE • ${transport.activeStream.label.uppercase()}"
            else -> "BAHÍA RADIO ONLINE"
        }

        views.setTextViewText(R.id.widget_status, statusBadge)
        views.setTextViewText(R.id.widget_title, title)
        views.setTextViewText(R.id.widget_artist, artist)

        if (artworkBitmap != null) {
            views.setImageViewBitmap(R.id.widget_artwork, artworkBitmap)
        } else {
            views.setImageViewResource(R.id.widget_artwork, R.drawable.ic_bahia_logo)
        }

        val playIconRes = if (isPlaying || isBuffering) {
            R.drawable.ic_widget_pause
        } else {
            R.drawable.ic_widget_play
        }
        views.setImageViewResource(R.id.widget_play_button, playIconRes)
        views.setContentDescription(
            R.id.widget_play_button,
            if (isPlaying || isBuffering) {
                "Pausar transmisión en vivo"
            } else {
                "Reproducir Bahía Radio Online"
            },
        )
        views.setContentDescription(
            R.id.widget_info_container,
            "$statusBadge. $title, $artist. Toca para abrir Bahía Radio Online",
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            6101,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_info_container, openPending)
        views.setOnClickPendingIntent(R.id.widget_artwork, openPending)

        val toggleIntent = Intent(context, BahiaRadioWidgetProvider::class.java).apply {
            action = ACTION_WIDGET_TOGGLE_PLAY
        }
        val togglePending = PendingIntent.getBroadcast(
            context,
            6102,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_play_button, togglePending)

        return views
    }

    companion object {
        const val ACTION_WIDGET_TOGGLE_PLAY = "com.bahiaradio.online.ACTION_WIDGET_TOGGLE_PLAY"
        const val ACTION_WIDGET_REFRESH = "com.bahiaradio.online.ACTION_WIDGET_REFRESH"

        fun requestUpdate(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, BahiaRadioWidgetProvider::class.java),
            )
            if (ids.isEmpty()) return

            val intent = Intent(appContext, BahiaRadioWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            appContext.sendBroadcast(intent)
        }
    }
}
