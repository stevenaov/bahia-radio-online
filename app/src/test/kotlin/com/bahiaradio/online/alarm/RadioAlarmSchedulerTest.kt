package com.bahiaradio.online.alarm

import com.bahiaradio.online.data.ProgramReminder
import com.bahiaradio.online.data.RadioAlarmConfig
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioAlarmSchedulerTest {

    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun oneShotAlarmSchedulesLaterSameDayWhenFuture() {
        // Monday 2026-12-21 06:30 UTC
        val now = calendarMillis(2026, Calendar.DECEMBER, 21, 6, 30)
        val config = RadioAlarmConfig(enabled = true, hour = 7, minute = 0, repeatDays = emptySet())

        val trigger = RadioAlarmScheduler.computeNextAlarmTriggerMillis(config, now, utc)
        val expected = calendarMillis(2026, Calendar.DECEMBER, 21, 7, 0)
        assertEquals(expected, trigger)
    }

    @Test
    fun oneShotAlarmRollsToNextDayWhenTimePassed() {
        // Monday 2026-12-21 08:15 UTC
        val now = calendarMillis(2026, Calendar.DECEMBER, 21, 8, 15)
        val config = RadioAlarmConfig(enabled = true, hour = 7, minute = 0, repeatDays = emptySet())

        val trigger = RadioAlarmScheduler.computeNextAlarmTriggerMillis(config, now, utc)
        val expected = calendarMillis(2026, Calendar.DECEMBER, 22, 7, 0)
        assertEquals(expected, trigger)
    }

    @Test
    fun repeatingAlarmSkipsUnselectedWeekdays() {
        // Monday 2026-12-21 09:00 UTC; alarm set for Wednesday (3) at 07:30
        val now = calendarMillis(2026, Calendar.DECEMBER, 21, 9, 0)
        val config = RadioAlarmConfig(enabled = true, hour = 7, minute = 30, repeatDays = setOf(3))

        val trigger = RadioAlarmScheduler.computeNextAlarmTriggerMillis(config, now, utc)
        val expected = calendarMillis(2026, Calendar.DECEMBER, 23, 7, 30)
        assertEquals(expected, trigger)
    }

    @Test
    fun programReminderFiresTenMinutesBeforeShow() {
        // Monday 2026-12-21 07:00 UTC; show is Monday (1) 08:00, lead 10 min -> 07:50
        val now = calendarMillis(2026, Calendar.DECEMBER, 21, 7, 0)
        val reminder = ProgramReminder(
            slotId = "d1_08:00_show",
            dayOfWeek = 1,
            startHour = 8,
            startMinute = 0,
            leadMinutes = 10,
            title = "Mañanas en la Bahía",
        )

        val trigger = RadioAlarmScheduler.computeNextProgramReminderMillis(reminder, now, utc)
        val expected = calendarMillis(2026, Calendar.DECEMBER, 21, 7, 50)
        assertEquals(expected, trigger)
        assertTrue(trigger > now)
    }

    private fun calendarMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(utc).apply {
            set(year, month, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
