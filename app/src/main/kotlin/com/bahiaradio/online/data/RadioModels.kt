package com.bahiaradio.online.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NowPlayingApiResponse(
    @SerialName("suena") val suena: String = "",
    @SerialName("siguiente") val siguiente: String = "",
    @SerialName("al_aire") val alAire: Boolean = true,
    @SerialName("locutor") val locutor: String = "",
    @SerialName("transcurrido") val transcurrido: Int = 0,
    @SerialName("duracion") val duracion: Int = 0,
)

@Serializable
data class ItunesSearchResponse(
    @SerialName("results") val results: List<ItunesTrackResult> = emptyList(),
)

@Serializable
data class ItunesTrackResult(
    @SerialName("artworkUrl100") val artworkUrl100: String? = null,
    @SerialName("trackName") val trackName: String? = null,
    @SerialName("artistName") val artistName: String? = null,
)

data class ParsedTrack(
    val raw: String,
    val title: String,
    val artist: String,
    val searchQuery: String,
) {
    val displayLine: String
        get() = if (artist.isNotBlank() && artist != StationConfig.STATION_NAME) {
            "$title — $artist"
        } else {
            title
        }
}

enum class MetadataOrigin {
    API,
    ICY,
    DEFAULT,
}

data class LiveMetadata(
    val isOnline: Boolean = true,
    val currentTrack: ParsedTrack? = null,
    val nextTrack: ParsedTrack? = null,
    val djName: String = "",
    val elapsedSeconds: Int = 0,
    val durationSeconds: Int = 0,
    val artworkUrl: String? = null,
    val fetchedAtElapsedRealtimeMs: Long = 0L,
    val origin: MetadataOrigin = MetadataOrigin.DEFAULT,
)

data class HistoryTrack(
    val index: Int,
    val title: String,
    val artist: String,
    val raw: String,
)

data class RequestableTrack(
    val trackId: String,
    val title: String,
    val artist: String,
    val rawLabel: String,
    val csrfToken: String,
)

data class SongSearchResult(
    val tracks: List<RequestableTrack>,
    val summaryMessage: String? = null,
    val errorMessage: String? = null,
)

data class SongRequestSubmissionResult(
    val success: Boolean,
    val message: String,
)

enum class StreamPreference(val label: String, val description: String) {
    AUTO("Automático (Recomendado)", "Directo :9532 con respaldo HLS automático"),
    HLS_ONLY("HLS Adaptativo", "Ideal para redes móviles con señal variable"),
    HTTPS_MP3_ONLY("MP3 por puerto 443", "Compatible con redes Wi-Fi corporativas"),
}

@Serializable
data class FavoriteSong(
    val key: String,
    val title: String,
    val artist: String,
    val savedAtMs: Long = 0L,
) {
    val searchQuery: String
        get() = if (artist.isNotBlank() && artist != StationConfig.STATION_NAME) {
            "$artist $title"
        } else {
            title
        }

    companion object {
        fun keyFor(title: String, artist: String): String {
            return "${title.trim().lowercase()}|${artist.trim().lowercase()}"
        }
    }
}

data class UserPreferences(
    val liquidGlassEnabled: Boolean = true,
    val autoPlayOnStart: Boolean = false,
    val liveDjAlertsEnabled: Boolean = true,
    val streamPreference: StreamPreference = StreamPreference.AUTO,
    val onboardingCompleted: Boolean = false,
)
