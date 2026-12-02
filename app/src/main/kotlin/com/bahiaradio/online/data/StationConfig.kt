package com.bahiaradio.online.data

import androidx.media3.common.MimeTypes

object StationConfig {
    const val STATION_NAME = "Bahía Radio Online"
    const val STATION_SLOGAN = "Siempre contigo"
    const val STATION_BIO =
        "El corazón musical y cultural de nuestra comunidad de oyentes que te acompaña en cada momento del día."

    const val PUBLIC_PAGE_URL = "https://services.forcelatinradio.com/radio/bahia-radio-online"
    const val REQUEST_SONG_URL = "https://services.forcelatinradio.com/pedir/bahia-radio-online/"
    const val SCHEDULE_URL = "https://services.forcelatinradio.com/radio/bahia-radio-online/programacion"
    const val WHATSAPP_URL = "https://wa.me/593998849339"
    const val FACEBOOK_URL = "https://www.facebook.com/share/1CArSK2yKb/"

    const val NOW_PLAYING_API_URL =
        "https://services.forcelatinradio.com/api/radios/bahia-radio-online/sonando"
    const val HISTORY_WIDGET_URL =
        "https://services.forcelatinradio.com/radio/bahia-radio-online/widget/historial"
    const val STATION_LOGO_URL =
        "https://services.forcelatinradio.com/radio/bahia-radio-online/imagen/logo"

    const val METADATA_POLL_INTERVAL_MS = 10_000L
    const val HISTORY_POLL_INTERVAL_MS = 35_000L

    // Official GitHub Releases repository for in-app updates
    const val GITHUB_OWNER = "stevenaov"
    const val GITHUB_REPO = "bahia-radio-online"
    const val GITHUB_LATEST_RELEASE_API =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val GITHUB_RELEASES_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
}

enum class StreamSource(
    val url: String,
    val label: String,
    val mimeType: String,
) {
    DIRECT(
        url = "https://services.forcelatinradio.com:9532/live",
        label = "Directo HD",
        mimeType = MimeTypes.AUDIO_MPEG,
    ),
    HLS(
        url = "https://services.forcelatinradio.com/hls/bahia-radio-online/live.m3u8",
        label = "HLS Adaptativo",
        mimeType = MimeTypes.APPLICATION_M3U8,
    ),
    HTTPS_MP3(
        url = "https://services.forcelatinradio.com/escuchar/bahia-radio-online/live",
        label = "HTTPS MP3",
        mimeType = MimeTypes.AUDIO_MPEG,
    );

    fun nextFallback(): StreamSource? = when (this) {
        DIRECT -> HLS
        HLS -> HTTPS_MP3
        HTTPS_MP3 -> null
    }
}
