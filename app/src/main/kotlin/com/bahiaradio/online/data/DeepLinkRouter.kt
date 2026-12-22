package com.bahiaradio.online.data

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

sealed interface DeepLinkAction {
    data object OpenAndPlayLive : DeepLinkAction
    data class OpenSongRequest(val prefillQuery: String? = null) : DeepLinkAction
    data object OpenStationTab : DeepLinkAction
    data object None : DeepLinkAction
}

/**
 * Pure Kotlin router for verified Android App Links (`https://stevenaov.github.io/bahia-radio-online/...`)
 * and fallback custom scheme links (`bahiaradio://...`).
 */
object DeepLinkRouter {

    private const val VERIFIED_HOST = "stevenaov.github.io"
    private const val REPO_PATH_PREFIX = "/bahia-radio-online"

    fun parse(rawUrl: String?): DeepLinkAction {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isBlank()) return DeepLinkAction.None

        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return DeepLinkAction.None
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()
        val rawPath = uri.path.orEmpty()
        val queryMap = parseQuery(uri.rawQuery)

        if (scheme == "bahiaradio") {
            val target = host.ifBlank { rawPath.trim('/') }.lowercase()
            return routeSegment(target, queryMap)
        }

        if (scheme == "https" && host == VERIFIED_HOST) {
            val normalizedPath = rawPath.trimEnd('/')
            if (!normalizedPath.equals(REPO_PATH_PREFIX, ignoreCase = true) &&
                !normalizedPath.startsWith("$REPO_PATH_PREFIX/", ignoreCase = true)
            ) {
                return DeepLinkAction.None
            }

            val subPath = normalizedPath
                .drop(REPO_PATH_PREFIX.length)
                .trim('/')
                .lowercase()
            return routeSegment(subPath, queryMap)
        }

        return DeepLinkAction.None
    }

    private fun routeSegment(
        segment: String,
        queryMap: Map<String, String>,
    ): DeepLinkAction {
        val firstSegment = segment.substringBefore('/')
        return when (firstSegment) {
            "pedir", "request" -> {
                val query = (queryMap["q"] ?: queryMap["busca"])?.trim()?.takeIf { it.isNotBlank() }
                DeepLinkAction.OpenSongRequest(prefillQuery = query)
            }

            "emisora", "programacion", "historial" -> DeepLinkAction.OpenStationTab

            "", "envivo", "live", "escuchar", "index.html" -> DeepLinkAction.OpenAndPlayLive

            else -> DeepLinkAction.OpenAndPlayLive
        }
    }

    private fun parseQuery(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        return rawQuery.split('&').mapNotNull { pair ->
            val eqIdx = pair.indexOf('=')
            if (eqIdx <= 0) return@mapNotNull null
            val key = decodePart(pair.substring(0, eqIdx)).lowercase()
            val value = decodePart(pair.substring(eqIdx + 1))
            if (key.isBlank()) null else key to value
        }.toMap()
    }

    private fun decodePart(part: String): String {
        return runCatching {
            URLDecoder.decode(part, StandardCharsets.UTF_8.name())
        }.getOrDefault(part)
    }
}
