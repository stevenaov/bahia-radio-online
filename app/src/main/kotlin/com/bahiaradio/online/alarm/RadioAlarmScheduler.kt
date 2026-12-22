package com.bahiaradio.online.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.bahiaradio.online.MainActivity
import com.bahiaradio.online.data.ProgramReminder
import com.bahiaradio.online.data.RadioAlarmConfig
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object RadioAlarmScheduler {

    const val ACTION_RADIO_ALARM = "com.bahiaradio.online.ACTION_RADIO_ALARM"
    const val ACTION_PROGRAM_REMINDER = "com.bahiaradio.online.ACTION_PROGRAM_REMINDER"

    const val EXTRA_ALARM_TIME_LABEL = "extra_alarm_time_label"
    const val EXTRA_FADE_IN_SECONDS = "extra_fade_in_seconds"
    const val EXTRA_SLOT_ID = "extra_slot_id"
    const val EXTRA_PROGRAM_TITLE = "extra_program_title"
    const val EXTRA_START_TIME_LABEL = "extra_start_time_label"

    private const val RADIO_ALARM_REQUEST_CODE = 5100
    private const val REMINDER_REQUEST_CODE_BASE = 5200

    /**
     * Pure JVM-testable calculation of the next Radio Alarm trigger epoch millis.
     * `repeatDays` uses ISO/Spanish weekday numbering: 1 = Lunes .. 7 = Domingo.
     * An empty `repeatDays` set means a one-shot alarm at the next occurrence of [hour]:[minute].
     */
    fun computeNextAlarmTriggerMillis(
        config: RadioAlarmConfig,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val base = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
        }

        val candidate = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, config.hour.coerceIn(0, 23))
            set(Calendar.MINUTE, config.minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val validDays = config.repeatDays.filter { it in 1..7 }.toSet()
        if (validDays.isEmpty()) {
            if (candidate.timeInMillis <= base.timeInMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (offset in 0..7) {
            val test = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val isoDay = calendarDayToIso(test.get(Calendar.DAY_OF_WEEK))
            if (isoDay in validDays && test.timeInMillis > base.timeInMillis) {
                return test.timeInMillis
            }
        }

        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    /**
     * Pure JVM-testable calculation of the next weekly Program Reminder trigger epoch millis,
     * firing [ProgramReminder.leadMinutes] before the show start time.
     */
    fun computeNextProgramReminderMillis(
        reminder: ProgramReminder,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val targetIsoDay = reminder.dayOfWeek.coerceIn(1, 7)
        val base = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
        }

        for (offset in 0..7) {
            val showStart = Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, offset)
                set(Calendar.HOUR_OF_DAY, reminder.startHour.coerceIn(0, 23))
                set(Calendar.MINUTE, reminder.startMinute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val isoDay = calendarDayToIso(showStart.get(Calendar.DAY_OF_WEEK))
            if (isoDay == targetIsoDay) {
                val triggerAt = showStart.timeInMillis - reminder.leadMinutes.coerceAtLeast(0) * 60_000L
                if (triggerAt > base.timeInMillis) {
                    return triggerAt
                }
            }
        }

        // Fallback: same weekday next week
        val nextWeek = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 7)
            set(Calendar.HOUR_OF_DAY, reminder.startHour.coerceIn(0, 23))
            set(Calendar.MINUTE, reminder.startMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return nextWeek.timeInMillis - reminder.leadMinutes.coerceAtLeast(0) * 60_000L
    }

    fun calendarDayToIso(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
    }

    fun scheduleRadioAlarm(context: Context, config: RadioAlarmConfig) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = radioAlarmPendingIntent(context, config)
        if (!config.enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val triggerAtMillis = computeNextAlarmTriggerMillis(config)
        val showIntent = PendingIntent.getActivity(
            context,
            RADIO_ALARM_REQUEST_CODE + 1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        runCatching {
            val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
            alarmManager.setAlarmClock(clockInfo, pendingIntent)
        }.onFailure {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun cancelRadioAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(radioAlarmPendingIntent(context, RadioAlarmConfig()))
    }

    fun scheduleProgramReminder(context: Context, reminder: ProgramReminder) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = computeNextProgramReminderMillis(reminder)
        val pendingIntent = programReminderPendingIntent(context, reminder)

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            }
        }
    }

    fun cancelProgramReminder(context: Context, slotId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val dummy = ProgramReminder(
            slotId = slotId,
            dayOfWeek = 1,
            startHour = 0,
            startMinute = 0,
            title = "",
        )
        alarmManager.cancel(programReminderPendingIntent(context, dummy))
    }

    private fun radioAlarmPendingIntent(context: Context, config: RadioAlarmConfig): PendingIntent {
        val intent = Intent(context, RadioAlarmReceiver::class.java).apply {
            action = ACTION_RADIO_ALARM
            putExtra(EXTRA_ALARM_TIME_LABEL, config.formattedTime())
            putExtra(EXTRA_FADE_IN_SECONDS, config.fadeInSeconds)
        }
        return PendingIntent.getBroadcast(
            context,
            RADIO_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun programReminderPendingIntent(context: Context, reminder: ProgramReminder): PendingIntent {
        val startLabel = "%02d:%02d".format(Locale.US, reminder.startHour, reminder.startMinute)
        val intent = Intent(context, RadioAlarmReceiver::class.java).apply {
            action = ACTION_PROGRAM_REMINDER
            putExtra(EXTRA_SLOT_ID, reminder.slotId)
            putExtra(EXTRA_PROGRAM_TITLE, reminder.title)
            putExtra(EXTRA_START_TIME_LABEL, startLabel)
        }
        val requestCode = REMINDER_REQUEST_CODE_BASE + (reminder.slotId.hashCode() and 0x3FF)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
