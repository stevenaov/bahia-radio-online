package com.bahiaradio.online.data

object TrackParser {

    private val channelNoiseRegex = Regex(
        pattern = "(vevo|official|oficial|topic|romanticas|music|channel|tv|lyrics|letra|hd|records)$",
        option = RegexOption.IGNORE_CASE,
    )

    private val parentheticalNoiseRegex = Regex(
        pattern = "\\s*[(\\[](official\\s*(music\\s*)?video|video\\s*oficial|audio\\s*oficial|lyric\\s*video|lyrics|letra|hd|4k|hq|live|en\\s*vivo|tema\\s*original[^)\\]]*)[)\\]]",
        option = RegexOption.IGNORE_CASE,
    )

    private val trailingNoiseRegex = Regex(
        pattern = "\\s+(letra|lyrics|official\\s*video|video\\s*oficial)$",
        option = RegexOption.IGNORE_CASE,
    )

    private val multiSpaceRegex = Regex("\\s+")

    fun parse(rawInput: String): ParsedTrack? {
        val cleanedRaw = unescapeHtml(rawInput).trim()
        if (cleanedRaw.isBlank()) return null

        val segments = cleanedRaw
            .split(Regex("\\s+[-–—]\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val (rawArtist, rawTitle) = when {
            segments.size >= 3 -> {
                val firstLooksLikeChannel = channelNoiseRegex.containsMatchIn(segments[0]) ||
                    segments[0].contains("VEVO", ignoreCase = true) ||
                    segments[0].startsWith("jl ", ignoreCase = true)
                if (firstLooksLikeChannel) {
                    segments[1] to segments.drop(2).joinToString(" - ")
                } else {
                    segments[0] to segments.drop(1).joinToString(" - ")
                }
            }

            segments.size == 2 -> segments[0] to segments[1]
            else -> "" to cleanedRaw
        }

        val cleanTitle = cleanPiece(rawTitle).ifBlank { cleanedRaw }
        val cleanArtist = cleanPiece(rawArtist)
            .takeUnless { it.isBlank() }
            ?: StationConfig.STATION_NAME

        val query = buildString {
            if (cleanArtist != StationConfig.STATION_NAME) {
                append(cleanArtist)
                append(' ')
            }
            append(cleanTitle)
        }.trim()

        return ParsedTrack(
            raw = cleanedRaw,
            title = cleanTitle,
            artist = cleanArtist,
            searchQuery = query,
        )
    }

    fun cleanPiece(text: String): String {
        return unescapeHtml(text)
            .replace(parentheticalNoiseRegex, "")
            .replace(trailingNoiseRegex, "")
            .replace(multiSpaceRegex, " ")
            .trim()
            .trim('-', '–', '—')
            .trim()
    }

    fun unescapeHtml(input: String): String {
        return input
            .replace("&quot;", "\"")
            .replace("&#34;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
    }
}
