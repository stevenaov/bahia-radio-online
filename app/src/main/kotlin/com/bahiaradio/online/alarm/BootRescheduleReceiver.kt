package com.bahiaradio.online.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bahiaradio.online.data.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefsRepo = UserPreferencesRepository(appContext)
                val alarmConfig = prefsRepo.radioAlarmFlow.first()
                if (alarmConfig.enabled) {
                    RadioAlarmScheduler.scheduleRadioAlarm(appContext, alarmConfig)
                }
                val reminders = prefsRepo.programRemindersFlow.first()
                reminders.forEach { reminder ->
                    RadioAlarmScheduler.scheduleProgramReminder(appContext, reminder)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
