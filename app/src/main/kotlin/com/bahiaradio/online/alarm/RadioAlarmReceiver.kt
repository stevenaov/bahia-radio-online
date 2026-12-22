package com.bahiaradio.online.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.bahiaradio.online.data.UserPreferencesRepository
import com.bahiaradio.online.player.LiveDjNotifier
import com.bahiaradio.online.player.RadioPlaybackService
import com.bahiaradio.online.player.RadioServiceCommands
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class RadioAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext

        when (action) {
            RadioAlarmScheduler.ACTION_RADIO_ALARM -> {
                val timeLabel = intent.getStringExtra(RadioAlarmScheduler.EXTRA_ALARM_TIME_LABEL).orEmpty()
                val fadeInSec = intent.getIntExtra(RadioAlarmScheduler.EXTRA_FADE_IN_SECONDS, 10)

                val playIntent = Intent(appContext, RadioPlaybackService::class.java).apply {
                    this.action = RadioServiceCommands.ACTION_SERVICE_ALARM_PLAY
                    putExtra(RadioServiceCommands.EXTRA_FADE_IN_SECONDS, fadeInSec)
                }
                runCatching {
                    ContextCompat.startForegroundService(appContext, playIntent)
                }

                LiveDjNotifier.notifyRadioAlarmStarted(
                    context = appContext,
                    timeLabel = timeLabel.ifBlank { "ahora" },
                )

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val prefsRepo = UserPreferencesRepository(appContext)
                        val config = prefsRepo.radioAlarmFlow.first()
                        if (config.enabled) {
                            if (config.repeatDays.isEmpty()) {
                                // One-shot alarm fired -> disable it cleanly
                                prefsRepo.saveRadioAlarm(config.copy(enabled = false))
                            } else {
                                RadioAlarmScheduler.scheduleRadioAlarm(appContext, config)
                            }
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            RadioAlarmScheduler.ACTION_PROGRAM_REMINDER -> {
                val slotId = intent.getStringExtra(RadioAlarmScheduler.EXTRA_SLOT_ID).orEmpty()
                val title = intent.getStringExtra(RadioAlarmScheduler.EXTRA_PROGRAM_TITLE).orEmpty()
                val startTime = intent.getStringExtra(RadioAlarmScheduler.EXTRA_START_TIME_LABEL).orEmpty()
                if (title.isNotBlank()) {
                    LiveDjNotifier.notifyProgramReminder(
                        context = appContext,
                        slotId = slotId,
                        programTitle = title,
                        startTimeLabel = startTime.ifBlank { "pronto" },
                    )
                }

                if (slotId.isNotBlank()) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val prefsRepo = UserPreferencesRepository(appContext)
                            val reminder = prefsRepo.programRemindersFlow.first()
                                .firstOrNull { it.slotId == slotId }
                            if (reminder != null) {
                                RadioAlarmScheduler.scheduleProgramReminder(appContext, reminder)
                            }
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }
}
