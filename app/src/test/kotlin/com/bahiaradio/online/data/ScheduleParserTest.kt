package com.bahiaradio.online.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleParserTest {

    @Test
    fun parsesContinuousMusicFallbackDays() {
        val html = """
            <main>
              <header>
                <h1>Programación de bahía radio online</h1>
                <p class="desc">Fuera de las franjas de abajo suena Música, a toda hora.</p>
              </header>
              <article class="tarjeta" aria-labelledby="dia-1">
                <h2 id="dia-1">Lunes</h2>
                <p class="desc" style="margin:0">Todo el día: Música.</p>
              </article>
              <article class="tarjeta" aria-labelledby="dia-7">
                <h2 id="dia-7">Domingo</h2>
                <p class="desc" style="margin:0">Todo el día: Música.</p>
              </article>
            </main>
        """.trimIndent()

        val schedule = ScheduleParser.parse(html, fetchedAtEpochMs = 1234L)
        assertEquals("Fuera de las franjas de abajo suena Música, a toda hora.", schedule.stationNote)
        assertEquals(2, schedule.days.size)
        assertEquals(1, schedule.days[0].dayOfWeek)
        assertEquals("Lunes", schedule.days[0].dayName)
        assertTrue(schedule.days[0].slots.isEmpty())
        assertEquals("Todo el día: Música.", schedule.days[0].fallbackSummary)
        assertEquals(7, schedule.days[1].dayOfWeek)
    }

    @Test
    fun parsesPopulatedShowSlotsWithTimesAndDescriptions() {
        val html = """
            <main>
              <header>
                <h1>Programación</h1>
                <p class="desc">Música continua fuera de franjas.</p>
              </header>
              <article class="tarjeta" aria-labelledby="dia-5">
                <h2 id="dia-5">Viernes</h2>
                <ul class="franjas">
                  <li><span class="horas">08:00 - 10:30</span> Mañanas en la Bahía — Con DJ Carlos</li>
                  <li><span class="horas">20:00 - 22:00</span> Clásicos de Oro</li>
                </ul>
              </article>
            </main>
        """.trimIndent()

        val schedule = ScheduleParser.parse(html, fetchedAtEpochMs = 5678L)
        assertEquals(1, schedule.days.size)
        val friday = schedule.days[0]
        assertEquals(5, friday.dayOfWeek)
        assertEquals(2, friday.slots.size)

        val first = friday.slots[0]
        assertEquals("08:00", first.startTime)
        assertEquals("10:30", first.endTime)
        assertEquals(8, first.startHour)
        assertEquals(0, first.startMinute)
        assertEquals("Mañanas en la Bahía", first.title)
        assertEquals("Con DJ Carlos", first.description)

        val second = friday.slots[1]
        assertEquals(20, second.startHour)
        assertEquals(0, second.startMinute)
        assertEquals("Clásicos de Oro", second.title)
    }
}
