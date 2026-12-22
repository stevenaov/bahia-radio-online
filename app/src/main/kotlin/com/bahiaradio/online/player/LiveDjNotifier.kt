package com.bahiaradio.online.player

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bahiaradio.online.MainActivity
import com.bahiaradio.online.R
import com.bahiaradio.online.data.StationConfig

object LiveDjNotifier {

    const val EXTRA_AUTO_PLAY = "com.bahiaradio.online.EXTRA_AUTO_PLAY"

    private const val CHANNEL_LIVE_DJ = "bahia_live_dj"
    private const val CHANNEL_REMINDERS = "bahia_program_reminders"
    private const val CHANNEL_ALARM = "bahia_radio_alarm"

    private const val NOTIFICATION_LIVE_DJ_ID = 2040
    private const val NOTIFICATION_ALARM_ID = 2042
    private const val NOTIFICATION_REMINDER_BASE_ID = 2100

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        if (manager.getNotificationChannel(CHANNEL_LIVE_DJ) == null) {
            val djChannel = NotificationChannel(
                CHANNEL_LIVE_DJ,
                "Locutor en cabina en vivo",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Avisos cuando un locutor entra a cabina en vivo en Bahía Radio Online."
            }
            manager.createNotificationChannel(djChannel)
        }

        if (manager.getNotificationChannel(CHANNEL_REMINDERS) == null) {
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Recordatorios de programación",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Avisos antes de que comience un programa guardado en Bahía Radio Online."
            }
            manager.createNotificationChannel(reminderChannel)
        }

        if (manager.getNotificationChannel(CHANNEL_ALARM) == null) {
            val alarmChannel = NotificationChannel(
                CHANNEL_ALARM,
                "Despertador con la radio",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Aviso cuando el despertador inicia Bahía Radio Online."
            }
            manager.createNotificationChannel(alarmChannel)
        }
    }

    fun ensureChannel(context: Context) = ensureChannels(context)

    fun notifyLiveDj(context: Context, djName: String) {
        val cleanDj = djName.trim()
        if (cleanDj.isBlank()) return
        if (!canPostNotifications(context)) return

        ensureChannels(context)
        val contentIntent = buildOpenAndPlayPendingIntent(context, requestCode = 2041)

        val notification = NotificationCompat.Builder(context, CHANNEL_LIVE_DJ)
            .setSmallIcon(R.drawable.ic_notification_radio)
            .setContentTitle("En cabina en vivo • $cleanDj")
            .setContentText("${StationConfig.STATION_NAME} tiene locución en vivo ahora mismo. Toca para escuchar.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_LIVE_DJ_ID, notification)
        }
    }

    fun notifyProgramReminder(
        context: Context,
        slotId: String,
        programTitle: String,
        startTimeLabel: String,
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val contentIntent = buildOpenAndPlayPendingIntent(
            context,
            requestCode = 2100 + (slotId.hashCode() and 0x3FF),
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_radio)
            .setContentTitle("En breve • $programTitle")
            .setContentText("Comienza a las $startTimeLabel en ${StationConfig.STATION_NAME}. Toca para escuchar.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val notifId = NOTIFICATION_REMINDER_BASE_ID + (slotId.hashCode() and 0x3FF)
        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }

    fun notifyRadioAlarmStarted(context: Context, timeLabel: String) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val contentIntent = buildOpenAndPlayPendingIntent(context, requestCode = 2043)
        val pauseIntent = Intent(context, RadioPlaybackService::class.java).apply {
            action = RadioServiceCommands.ACTION_SERVICE_PAUSE
        }
        val pausePendingIntent = PendingIntent.getService(
            context,
            2044,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_notification_radio)
            .setContentTitle("Despertador • ${StationConfig.STATION_NAME}")
            .setContentText("Alarma de las $timeLabel activada con subida gradual de volumen.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .addAction(0, "Pausar radio", pausePendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ALARM_ID, notification)
        }
    }

    private fun buildOpenAndPlayPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_AUTO_PLAY, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}
