package com.bahiaradio.online.data

object ScheduleParser {

    private val headerBlockRegex = Regex(
        pattern = "<header[^>]*>(.*?)</header>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val descParagraphRegex = Regex(
        pattern = "<p[^>]*class=\"[^\"]*desc[^\"]*\"[^>]*>(.*?)</p>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val articleRegex = Regex(
        pattern = "<article[^>]*class=\"[^\"]*tarjeta[^\"]*\"[^>]*>(.*?)</article>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val dayHeadingRegex = Regex(
        pattern = "<h2[^>]*(?:id=\"dia-(\\d+)\")?[^>]*>(.*?)</h2>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val franjasListRegex = Regex(
        pattern = "<ul[^>]*class=\"[^\"]*franjas[^\"]*\"[^>]*>(.*?)</ul>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val listItemRegex = Regex(
        pattern = "<li[^>]*>(.*?)</li>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val horasSpanRegex = Regex(
        pattern = "<span[^>]*class=\"[^\"]*horas[^\"]*\"[^>]*>(.*?)</span>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val timeRangeRegex = Regex("(\\d{1,2}):(\\d{2})(?:\\s*[-–—a]\\s*(\\d{1,2}):(\\d{2}))?")
    private val htmlTagRegex = Regex("<[^>]+>")
    private val multiSpaceRegex = Regex("\\s+")

    private val spanishDayMap = mapOf(
        "lunes" to 1,
        "martes" to 2,
        "miércoles" to 3,
        "miercoles" to 3,
        "jueves" to 4,
        "viernes" to 5,
        "sábado" to 6,
        "sabado" to 6,
        "domingo" to 7,
    )

    fun parse(html: String, fetchedAtEpochMs: Long = System.currentTimeMillis()): WeeklySchedule {
        if (html.isBlank()) {
            return WeeklySchedule(fetchedAtEpochMs = fetchedAtEpochMs)
        }

        val headerHtml = headerBlockRegex.find(html)?.groupValues?.getOrNull(1).orEmpty()
        val stationNote = descParagraphRegex.find(headerHtml)?.groupValues?.getOrNull(1)
            ?.let(::stripHtml)
            .orEmpty()

        val days = articleRegex.findAll(html).mapIndexedNotNull { idx, articleMatch ->
            val articleHtml = articleMatch.groupValues[1]
            val headingMatch = dayHeadingRegex.find(articleHtml) ?: return@mapIndexedNotNull null
            val idNumber = headingMatch.groupValues[1].toIntOrNull()
            val dayName = stripHtml(headingMatch.groupValues[2])
            if (dayName.isBlank()) return@mapIndexedNotNull null

            val dayOfWeek = idNumber?.takeIf { it in 1..7 }
                ?: spanishDayMap[dayName.lowercase()]
                ?: ((idx % 7) + 1)

            val franjasHtml = franjasListRegex.find(articleHtml)?.groupValues?.getOrNull(1)
            val slots = if (franjasHtml != null) {
                parseSlots(dayOfWeek, franjasHtml)
            } else {
                emptyList()
            }

            val fallbackSummary = descParagraphRegex.find(articleHtml)?.groupValues?.getOrNull(1)
                ?.let(::stripHtml)
                ?.takeIf { it.isNotBlank() }
                ?: if (slots.isEmpty()) "Todo el día: Música." else ""

            ScheduleDay(
                dayOfWeek = dayOfWeek,
                dayName = dayName,
                slots = slots,
                fallbackSummary = fallbackSummary,
            )
        }.sortedBy { it.dayOfWeek }.toList()

        return WeeklySchedule(
            stationNote = stationNote,
            days = days,
            fetchedAtEpochMs = fetchedAtEpochMs,
        )
    }

    private fun parseSlots(dayOfWeek: Int, franjasHtml: String): List<ScheduleSlot> {
        return listItemRegex.findAll(franjasHtml).mapIndexedNotNull { index, liMatch ->
            val liHtml = liMatch.groupValues[1]
            val horasMatch = horasSpanRegex.find(liHtml)
            val horasText = horasMatch?.groupValues?.getOrNull(1)?.let(::stripHtml).orEmpty()
            val remainderHtml = if (horasMatch != null) {
                liHtml.replaceRange(horasMatch.range, " ")
            } else {
                liHtml
            }

            val descInsideLi = descParagraphRegex.find(remainderHtml)?.groupValues?.getOrNull(1)
                ?.let(::stripHtml)
                .orEmpty()
            val cleanRemainder = stripHtml(
                if (descInsideLi.isNotBlank()) {
                    descParagraphRegex.replace(remainderHtml, " ")
                } else {
                    remainderHtml
                },
            )

            val timeMatch = timeRangeRegex.find(horasText.ifBlank { cleanRemainder })
            val startHour = timeMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 0..23 }
            val startMinute = timeMatch?.groupValues?.getOrNull(2)?.toIntOrNull()?.takeIf { it in 0..59 }
            val startTime = if (startHour != null && startMinute != null) {
                "%02d:%02d".format(java.util.Locale.US, startHour, startMinute)
            } else {
                horasText
            }
            val endHour = timeMatch?.groupValues?.getOrNull(3)?.toIntOrNull()?.takeIf { it in 0..23 }
            val endMinute = timeMatch?.groupValues?.getOrNull(4)?.toIntOrNull()?.takeIf { it in 0..59 }
            val endTime = if (endHour != null && endMinute != null) {
                "%02d:%02d".format(java.util.Locale.US, endHour, endMinute)
            } else {
                ""
            }

            val titleAndDesc = cleanRemainder
                .let { text ->
                    if (horasText.isBlank() && timeMatch != null) {
                        text.removeRange(timeMatch.range).trim(' ', '-', '–', '—', '·', ':')
                    } else {
                        text
                    }
                }
                .trim()

            if (titleAndDesc.isBlank()) return@mapIndexedNotNull null

            val splitDash = titleAndDesc.split(Regex("\\s+[—–-]\\s+"), limit = 2)
            val title = splitDash[0].trim()
            val extraDesc = descInsideLi.ifBlank { splitDash.getOrNull(1)?.trim().orEmpty() }
            val stableId = "d${dayOfWeek}_${startTime.ifBlank { "s$index" }}_${title.lowercase().take(24)}"

            ScheduleSlot(
                id = stableId,
                dayOfWeek = dayOfWeek,
                startTime = startTime,
                endTime = endTime,
                startHour = startHour,
                startMinute = startMinute,
                title = title,
                description = extraDesc,
            )
        }.toList()
    }

    private fun stripHtml(raw: String): String {
        return TrackParser.unescapeHtml(raw.replace(htmlTagRegex, " "))
            .replace(multiSpaceRegex, " ")
            .trim()
    }
}
