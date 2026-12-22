package com.bahiaradio.online.data

import android.content.Context
import android.os.SystemClock
import java.io.File
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.LinkedHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

object RadioRepository {

    const val HTTP_CACHE_DIR = "http_cache"
    const val STATION_CACHE_DIR = "station_cache"
    private const val HTTP_CACHE_BYTES = 15L * 1024L * 1024L // 15 MB HTTP disk cache
    private const val ARTWORK_CACHE_MAX_ENTRIES = 250
    private const val ARTWORK_HIT_TTL_MS = 6L * 60L * 60L * 1000L // 6 hours
    private const val ARTWORK_MISS_TTL_MS = 15L * 60L * 1000L // 15 min (only genuine 200 empty results)

    private data class CachedArtworkEntry(
        val url: String?,
        val expiresAtMs: Long,
    )

    @Volatile
    private var appCacheDir: File? = null

    @Volatile
    private var httpCache: Cache? = null

    @Volatile
    private var initializedClient: OkHttpClient? = null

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

    fun init(context: Context) {
        val dir = context.applicationContext.cacheDir
        appCacheDir = dir
        if (initializedClient == null) {
            synchronized(this) {
                if (initializedClient == null) {
                    val cache = Cache(File(dir, HTTP_CACHE_DIR), HTTP_CACHE_BYTES)
                    httpCache = cache
                    initializedClient = OkHttpClient.Builder()
                        .cookieJar(inMemoryCookieJar)
                        .cache(cache)
                        .connectTimeout(8, TimeUnit.SECONDS)
                        .readTimeout(12, TimeUnit.SECONDS)
                        .followRedirects(true)
                        .build()
                }
            }
        }
    }

    val sharedHttpClient: OkHttpClient
        get() = initializedClient ?: synchronized(this) {
            initializedClient ?: OkHttpClient.Builder()
                .cookieJar(inMemoryCookieJar)
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
                .also { initializedClient = it }
        }

    private val json: Json by lazy {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }
    }

    // Bounded thread-safe LRU artwork cache with TTL (never caches transient network failures)
    private val artworkCacheLock = Any()
    private val artworkLru = object : LinkedHashMap<String, CachedArtworkEntry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedArtworkEntry>?): Boolean {
            return size > ARTWORK_CACHE_MAX_ENTRIES
        }
    }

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

    /**
     * Fetches real-time `/sonando` metadata immediately without blocking on iTunes artwork lookup.
     * Uses cached artwork immediately if present in LRU; callers resolve uncached artwork in parallel.
     */
    suspend fun fetchNowPlaying(): LiveMetadata? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(StationConfig.NOW_PLAYING_API_URL)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .header("User-Agent", "BahiaRadioOnline-Android/1.5")
            .build()

        runCatching {
            sharedHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                json.decodeFromString<NowPlayingApiResponse>(body)
            }
        }.getOrNull()?.let { payload ->
            val current = TrackParser.parse(payload.suena)
            val next = TrackParser.parse(payload.siguiente)
            val cachedArt = current?.let { peekCachedArtwork(it) }

            LiveMetadata(
                isOnline = payload.alAire,
                currentTrack = current,
                nextTrack = next,
                djName = payload.locutor.trim(),
                elapsedSeconds = payload.transcurrido.coerceAtLeast(0),
                durationSeconds = payload.duracion.coerceAtLeast(0),
                artworkUrl = cachedArt,
                fetchedAtElapsedRealtimeMs = SystemClock.elapsedRealtime(),
                origin = MetadataOrigin.API,
            )
        }
    }

    fun peekCachedArtwork(track: ParsedTrack): String? {
        val cacheKey = track.searchQuery.trim().lowercase()
        if (cacheKey.length < 3) return null
        val now = System.currentTimeMillis()
        synchronized(artworkCacheLock) {
            val entry = artworkLru[cacheKey] ?: return null
            if (entry.expiresAtMs <= now) {
                artworkLru.remove(cacheKey)
                return null
            }
            return entry.url
        }
    }

    /**
     * Resolves 600x600 HD cover artwork from iTunes Search with bounded LRU + TTL.
     * Transient network or HTTP errors are NOT cached so future retries recover automatically.
     */
    suspend fun resolveArtworkUrl(track: ParsedTrack): String? = withContext(Dispatchers.IO) {
        val query = track.searchQuery.trim()
        if (query.length < 3) return@withContext null

        val cacheKey = query.lowercase()
        val now = System.currentTimeMillis()
        synchronized(artworkCacheLock) {
            val entry = artworkLru[cacheKey]
            if (entry != null && entry.expiresAtMs > now) {
                return@withContext entry.url
            }
        }

        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=3"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()

        var responseOk = false
        val resolved = runCatching {
            sharedHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                responseOk = true
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                val parsed = json.decodeFromString<ItunesSearchResponse>(body)
                val best = parsed.results.firstOrNull { candidate ->
                    !candidate.artworkUrl100.isNullOrBlank() &&
                        (track.artist == StationConfig.STATION_NAME ||
                            candidate.artistName.orEmpty().contains(track.artist.take(6), ignoreCase = true))
                } ?: parsed.results.firstOrNull { !it.artworkUrl100.isNullOrBlank() }

                best?.artworkUrl100
                    ?.replace("100x100bb", "600x600bb")
                    ?.replace("100x100", "600x600")
            }
        }.getOrNull()

        if (responseOk) {
            val ttl = if (resolved != null) ARTWORK_HIT_TTL_MS else ARTWORK_MISS_TTL_MS
            synchronized(artworkCacheLock) {
                artworkLru[cacheKey] = CachedArtworkEntry(
                    url = resolved,
                    expiresAtMs = System.currentTimeMillis() + ttl,
                )
            }
        }
        resolved
    }

    suspend fun loadCachedHistory(): List<HistoryTrack> = withContext(Dispatchers.IO) {
        val file = snapshotFile("history_cache.json") ?: return@withContext emptyList()
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            json.decodeFromString<List<HistoryTrack>>(file.readText())
        }.getOrDefault(emptyList())
    }

    suspend fun fetchRecentHistoryResult(): Result<List<HistoryTrack>> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(StationConfig.HISTORY_WIDGET_URL)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "text/html")
            .header("User-Agent", "BahiaRadioOnline-Android/1.5")
            .build()

        runCatching {
            sharedHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("No se pudo actualizar el historial (código ${response.code}).")
                }
                val html = response.body?.string().orEmpty()
                if (html.isBlank()) return@use emptyList()

                val items = historyItemRegex.findAll(html).mapIndexedNotNull { idx, match ->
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

                if (items.isNotEmpty()) {
                    saveSnapshot("history_cache.json", json.encodeToString(items))
                }
                items
            }
        }
    }

    suspend fun fetchRecentHistory(): List<HistoryTrack> {
        return fetchRecentHistoryResult().getOrDefault(emptyList())
    }

    suspend fun loadCachedSchedule(): WeeklySchedule? = withContext(Dispatchers.IO) {
        val file = snapshotFile("schedule_cache.json") ?: return@withContext null
        if (!file.exists()) return@withContext null
        runCatching {
            json.decodeFromString<WeeklySchedule>(file.readText())
        }.getOrNull()?.takeIf { it.days.isNotEmpty() }
    }

    suspend fun fetchWeeklySchedule(): Result<WeeklySchedule> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(StationConfig.SCHEDULE_URL)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "text/html")
            .header("User-Agent", "BahiaRadioOnline-Android/1.5")
            .build()

        runCatching {
            sharedHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("No se pudo consultar la programación (código ${response.code}).")
                }
                val html = response.body?.string().orEmpty()
                if (html.isBlank()) {
                    error("Respuesta vacía de la programación.")
                }
                val schedule = ScheduleParser.parse(html)
                if (schedule.days.isNotEmpty()) {
                    saveSnapshot("schedule_cache.json", json.encodeToString(schedule))
                }
                schedule
            }
        }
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
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "text/html")
            .header("User-Agent", "BahiaRadioOnline-Android/1.5")
            .build()

        runCatching {
            sharedHttpClient.newCall(request).execute().use { response ->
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
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "text/html")
            .header("Origin", "https://services.forcelatinradio.com")
            .header("Referer", targetUrl)
            .header("User-Agent", "BahiaRadioOnline-Android/1.5")
            .build()

        runCatching {
            sharedHttpClient.newCall(request).execute().use { response ->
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

    fun clearCaches() {
        synchronized(artworkCacheLock) {
            artworkLru.clear()
        }
        runCatching { httpCache?.evictAll() }
        appCacheDir?.let { base ->
            runCatching { File(base, STATION_CACHE_DIR).deleteRecursively() }
        }
    }

    private fun snapshotFile(name: String): File? {
        val base = appCacheDir ?: return null
        val dir = File(base, STATION_CACHE_DIR).apply { mkdirs() }
        return File(dir, name)
    }

    private fun saveSnapshot(name: String, content: String) {
        val target = snapshotFile(name) ?: return
        runCatching {
            val tmp = File(target.parentFile, "$name.tmp")
            tmp.writeText(content)
            if (!tmp.renameTo(target)) {
                target.writeText(content)
                tmp.delete()
            }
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
