package com.bahiaradio.online.data

object TrackParser {

    private val channelNoiseRegex = Regex(
        pattern = "(vevo|official|oficial|topic|romanticas|music|channel|tv|lyrics|letra|hd|records|espect[aá]culo)$",
        option = RegexOption.IGNORE_CASE,
    )

    private val parentheticalNoiseRegex = Regex(
        pattern = "\\s*[(\\[](official\\s*(music\\s*)?video|video\\s*(clip\\s*)?oficial[^)\\]]*|audio\\s*oficial|lyric\\s*video|lyrics|letra|hd(\\s*alta\\s*definici[oó]n)?|4k|hq|live|en\\s*vivo|tema\\s*original[^)\\]]*)[)\\]]",
        option = RegexOption.IGNORE_CASE,
    )

    private val trailingNoiseRegex = Regex(
        pattern = "\\s+(letra|lyrics|official\\s*video|video\\s*(clip\\s*)?oficial(\\s+hd(\\s+alta\\s+definici[oó]n)?)?|hd\\s+alta\\s+definici[oó]n)$",
        option = RegexOption.IGNORE_CASE,
    )

    private val slashNoiseSegmentRegex = Regex(
        pattern = "^(video\\s*(clip\\s*)?oficial.*|official\\s*(music\\s*)?video.*|audio\\s*oficial.*|lyric\\s*video.*|hd\\s*alta\\s*definici[oó]n.*)$",
        option = RegexOption.IGNORE_CASE,
    )

    private val multiSpaceRegex = Regex("\\s+")
    private val decimalEntityRegex = Regex("&#(\\d{1,7});")
    private val hexEntityRegex = Regex("&#[xX]([0-9a-fA-F]{1,6});")

    private val namedEntities = mapOf(
        "&quot;" to "\"",
        "&apos;" to "'",
        "&lt;" to "<",
        "&gt;" to ">",
        "&nbsp;" to " ",
        "&mdash;" to "—",
        "&ndash;" to "–",
        "&hellip;" to "…",
        "&iexcl;" to "¡",
        "&iquest;" to "¿",
        "&aacute;" to "á",
        "&eacute;" to "é",
        "&iacute;" to "í",
        "&oacute;" to "ó",
        "&uacute;" to "ú",
        "&ntilde;" to "ñ",
        "&uuml;" to "ü",
        "&Aacute;" to "Á",
        "&Eacute;" to "É",
        "&Iacute;" to "Í",
        "&Oacute;" to "Ó",
        "&Uacute;" to "Ú",
        "&Ntilde;" to "Ñ",
        "&Uuml;" to "Ü",
        "&ccedil;" to "ç",
        "&Ccedil;" to "Ç",
        "&laquo;" to "«",
        "&raquo;" to "»",
        "&bull;" to "•",
        "&middot;" to "·",
    )

    fun parse(rawInput: String): ParsedTrack? {
        val cleanedRaw = unescapeHtml(rawInput).trim()
        if (cleanedRaw.isBlank()) return null

        val dashSegments = cleanedRaw
            .split(Regex("\\s+[-–—]\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val (rawArtist, rawTitle) = when {
            dashSegments.size >= 3 -> {
                var remaining = dashSegments
                while (remaining.size >= 3 && looksLikeChannelPrefix(remaining.first())) {
                    remaining = remaining.drop(1)
                }
                if (remaining.size >= 2) {
                    remaining[0] to remaining.drop(1).joinToString(" - ")
                } else {
                    "" to remaining.first()
                }
            }

            dashSegments.size == 2 -> {
                val left = dashSegments[0]
                val right = dashSegments[1]
                if (looksLikeChannelPrefix(left) && right.contains(" / ")) {
                    parseSlashSeparated(right)
                } else {
                    left to right
                }
            }

            cleanedRaw.contains(" / ") -> parseSlashSeparated(cleanedRaw)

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

    private fun looksLikeChannelPrefix(segment: String): Boolean {
        return channelNoiseRegex.containsMatchIn(segment) ||
            segment.contains("VEVO", ignoreCase = true) ||
            segment.startsWith("jl ", ignoreCase = true)
    }

    private fun parseSlashSeparated(text: String): Pair<String, String> {
        val parts = text.split(Regex("\\s+/\\s+"))
            .map { it.trim() }
            .filter { it.isNotBlank() && !slashNoiseSegmentRegex.matches(it) }
        return when {
            parts.size >= 2 -> parts[0] to parts.drop(1).joinToString(" / ")
            parts.size == 1 -> "" to parts[0]
            else -> "" to text
        }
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
        if (!input.contains('&')) return input
        var result = input
        namedEntities.forEach { (entity, replacement) ->
            if (result.contains(entity)) {
                result = result.replace(entity, replacement)
            }
        }
        result = decimalEntityRegex.replace(result) { match ->
            val codePoint = match.groupValues[1].toIntOrNull()
            if (codePoint != null && Character.isValidCodePoint(codePoint)) {
                String(Character.toChars(codePoint))
            } else {
                match.value
            }
        }
        result = hexEntityRegex.replace(result) { match ->
            val codePoint = match.groupValues[1].toIntOrNull(16)
            if (codePoint != null && Character.isValidCodePoint(codePoint)) {
                String(Character.toChars(codePoint))
            } else {
                match.value
            }
        }
        // Decode &amp; last so double-encoded entities are not partially mangled
        return result.replace("&amp;", "&")
    }
}
