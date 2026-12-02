package com.bahiaradio.online.data

import android.os.SystemClock
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

object RadioRepository {

    private val inMemoryCookieJar = object : CookieJar {
        private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val hostCookies = store.getOrPut(url.host) { mutableListOf() }
            synchronized(hostCookies) {
                cookies.forEach { incoming ->
                    hostCookies.removeAll { it.name == incoming.name }
                    if (incoming.expiresAt > System.currentTimeMillis()) {
                        hostCookies.add(incoming)
                    }
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val hostCookies = store[url.host] ?: return emptyList()
            val now = System.currentTimeMillis()
            synchronized(hostCookies) {
                hostCookies.removeAll { it.expiresAt <= now }
                return hostCookies.toList()
            }
        }
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(inMemoryCookieJar)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val json: Json by lazy {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }
    }

    // Maps normalized searchQuery -> artworkUrl (empty string means checked & not found)
    private val artworkCache = ConcurrentHashMap<String, String>()

    private val historyItemRegex = Regex(
        pattern = "<li>(.*?)<span\\s+class=\"artista\">(.*?)</span>\\s*</li>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val requestListBlockRegex = Regex(
        pattern = "<ul\\s+class=\"resultados\">(.*?)</ul>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val requestListItemRegex = Regex(
        pattern = "<li>(.*?)</li>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val divContentRegex = Regex(
        pattern = "<div>(.*?)</div>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val csrfInputRegex = Regex(
        pattern = "name=\"csrfmiddlewaretoken\"\\s+value=\"([^\"]+)\"",
        option = RegexOption.IGNORE_CASE,
    )

    private val pistaInputRegex = Regex(
        pattern = "name=\"pista\"\\s+value=\"([^\"]+)\"",
        option = RegexOption.IGNORE_CASE,
    )

    private val summaryHeadingRegex = Regex(
        pattern = "<h2[^>]*id=\"resultados-titulo\"[^>]*>(.*?)</h2>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val avisosBlockRegex = Regex(
        pattern = "<ul\\s+class=\"avisos\">(.*?)</ul>",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val htmlTagRegex = Regex("<[^>]+>")

    suspend fun fetchNowPlaying(): LiveMetadata? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(StationConfig.NOW_PLAYING_API_URL)
            .header("Accept", "application/json")
            .header("User-Agent", "BahiaRadioOnline-Android/1.0")
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                json.decodeFromString<NowPlayingApiResponse>(body)
            }
        }.getOrNull()?.let { payload ->
            val current = TrackParser.parse(payload.suena)
            val next = TrackParser.parse(payload.siguiente)
            val artworkUrl = current?.let { resolveArtworkUrl(it) }

            LiveMetadata(
                isOnline = payload.alAire,
                currentTrack = current,
                nextTrack = next,
                djName = payload.locutor.trim(),
                elapsedSeconds = payload.transcurrido.coerceAtLeast(0),
                durationSeconds = payload.duracion.coerceAtLeast(0),
                artworkUrl = artworkUrl,
                fetchedAtElapsedRealtimeMs = SystemClock.elapsedRealtime(),
                origin = MetadataOrigin.API,
            )
        }
    }

    suspend fun resolveArtworkUrl(track: ParsedTrack): String? = withContext(Dispatchers.IO) {
        val query = track.searchQuery.trim()
        if (query.length < 3) return@withContext null

        val cacheKey = query.lowercase()
        artworkCache[cacheKey]?.let { cached ->
            return@withContext cached.ifBlank { null }
        }

        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=1"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()

        val resolved = runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                val parsed = json.decodeFromString<ItunesSearchResponse>(body)
                parsed.results.firstOrNull()?.artworkUrl100
                    ?.replace("100x100bb", "600x600bb")
                    ?.replace("100x100", "600x600")
            }
        }.getOrNull()

        artworkCache[cacheKey] = resolved.orEmpty()
        resolved
    }

    suspend fun fetchRecentHistory(): List<HistoryTrack> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(StationConfig.HISTORY_WIDGET_URL)
            .header("Accept", "text/html")
            .header("User-Agent", "BahiaRadioOnline-Android/1.0")
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val html = response.body?.string().orEmpty()
                if (html.isBlank()) return@use emptyList()

                historyItemRegex.findAll(html).mapIndexedNotNull { idx, match ->
                    val rawTitle = match.groupValues[1].replace(htmlTagRegex, "").trim()
                    val rawArtist = match.groupValues[2].replace(htmlTagRegex, "").trim()
                    val combined = if (rawArtist.isNotBlank()) "$rawArtist - $rawTitle" else rawTitle
                    val parsed = TrackParser.parse(combined) ?: return@mapIndexedNotNull null
                    HistoryTrack(
                        index = idx + 1,
                        title = parsed.title,
                        artist = parsed.artist,
                        raw = combined,
                    )
                }.toList()
            }
        }.getOrDefault(emptyList())
    }

    suspend fun searchRequestCatalog(query: String): SongSearchResult = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            return@withContext SongSearchResult(
                tracks = emptyList(),
                errorMessage = "Escribe al menos 2 letras para buscar en la emisora.",
            )
        }

        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        val url = "${StationConfig.REQUEST_SONG_URL}?busca=$encoded"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "text/html")
            .header("User-Agent", "BahiaRadioOnline-Android/1.0")
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@use SongSearchResult(
                        tracks = emptyList(),
                        errorMessage = "No se pudo consultar el catálogo (${response.code}).",
                    )
                }

                val html = response.body?.string().orEmpty()
                val summary = summaryHeadingRegex.find(html)?.groupValues?.getOrNull(1)
                    ?.replace(htmlTagRegex, "")
                    ?.let { TrackParser.unescapeHtml(it).trim() }

                val listBlock = requestListBlockRegex.find(html)?.groupValues?.getOrNull(1).orEmpty()
                val items = requestListItemRegex.findAll(listBlock).mapNotNull { liMatch ->
                    val liHtml = liMatch.groupValues[1]
                    val trackId = pistaInputRegex.find(liHtml)?.groupValues?.getOrNull(1)?.trim()
                        ?: return@mapNotNull null
                    val csrfToken = csrfInputRegex.find(liHtml)?.groupValues?.getOrNull(1)?.trim()
                        ?: return@mapNotNull null
                    val rawLabel = divContentRegex.find(liHtml)?.groupValues?.getOrNull(1)
                        ?.replace(htmlTagRegex, "")
                        ?.let { TrackParser.unescapeHtml(it).trim() }
                        .orEmpty()
                    if (rawLabel.isBlank()) return@mapNotNull null

                    val (title, artist) = parseRequestItemLabel(rawLabel)
                    RequestableTrack(
                        trackId = trackId,
                        title = title,
                        artist = artist,
                        rawLabel = rawLabel,
                        csrfToken = csrfToken,
                    )
                }.toList()

                SongSearchResult(
                    tracks = items,
                    summaryMessage = summary ?: if (items.isEmpty()) {
                        "No se encontraron canciones para \"$trimmed\"."
                    } else {
                        "Se encontraron ${items.size} canciones."
                    },
                )
            }
        }.getOrElse {
            SongSearchResult(
                tracks = emptyList(),
                errorMessage = "Error de conexión al buscar canciones. Intenta de nuevo.",
            )
        }
    }

    suspend fun submitSongRequest(
        track: RequestableTrack,
        currentQuery: String,
    ): SongRequestSubmissionResult = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(currentQuery.trim(), StandardCharsets.UTF_8.name())
        val targetUrl = if (encoded.isNotBlank()) {
            "${StationConfig.REQUEST_SONG_URL}?busca=$encoded"
        } else {
            StationConfig.REQUEST_SONG_URL
        }

        val formBody = FormBody.Builder()
            .add("csrfmiddlewaretoken", track.csrfToken)
            .add("pista", track.trackId)
            .build()

        val request = Request.Builder()
            .url(targetUrl)
            .post(formBody)
            .header("Accept", "text/html")
            .header("Origin", "https://services.forcelatinradio.com")
            .header("Referer", targetUrl)
            .header("User-Agent", "BahiaRadioOnline-Android/1.0")
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                val html = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@use SongRequestSubmissionResult(
                        success = false,
                        message = "No se pudo enviar el pedido (código ${response.code}). Intenta buscar de nuevo.",
                    )
                }

                val avisosBlock = avisosBlockRegex.find(html)?.groupValues?.getOrNull(1).orEmpty()
                val notices = requestListItemRegex.findAll(avisosBlock)
                    .map { match ->
                        TrackParser.unescapeHtml(match.groupValues[1].replace(htmlTagRegex, "")).trim()
                    }
                    .filter { it.isNotBlank() }
                    .toList()

                val serverMessage = notices.joinToString(" ").ifBlank {
                    "¡Pedido enviado! \"${track.title}\" fue solicitada a Bahía Radio Online."
                }

                val looksLikeLimitOrError = serverMessage.contains("espera", ignoreCase = true) ||
                    serverMessage.contains("límite", ignoreCase = true) ||
                    serverMessage.contains("limite", ignoreCase = true) ||
                    serverMessage.contains("no se pudo", ignoreCase = true) ||
                    serverMessage.contains("ya está", ignoreCase = true) ||
                    serverMessage.contains("ya esta", ignoreCase = true) ||
                    serverMessage.contains("error", ignoreCase = true)

                SongRequestSubmissionResult(
                    success = !looksLikeLimitOrError,
                    message = serverMessage,
                )
            }
        }.getOrElse {
            SongRequestSubmissionResult(
                success = false,
                message = "No se pudo conectar para enviar tu pedido. Revisa tu conexión.",
            )
        }
    }

    private fun parseRequestItemLabel(rawLabel: String): Pair<String, String> {
        val deSeparatorIndex = rawLabel.lastIndexOf(", de ")
        if (deSeparatorIndex > 0) {
            val leftPart = rawLabel.substring(0, deSeparatorIndex).trim()
            val rightArtist = rawLabel.substring(deSeparatorIndex + 5).trim()
            val parsedLeft = TrackParser.parse(leftPart)
            val title = parsedLeft?.title ?: TrackParser.cleanPiece(leftPart)
            val artist = if (parsedLeft != null && parsedLeft.artist != StationConfig.STATION_NAME) {
                parsedLeft.artist
            } else {
                TrackParser.cleanPiece(rightArtist).ifBlank { StationConfig.STATION_NAME }
            }
            return title to artist
        }

        val parsed = TrackParser.parse(rawLabel)
        return if (parsed != null) {
            parsed.title to parsed.artist
        } else {
            rawLabel to StationConfig.STATION_NAME
        }
    }
}
