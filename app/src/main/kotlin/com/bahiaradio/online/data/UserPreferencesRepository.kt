package com.bahiaradio.online.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.radioPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bahia_radio_preferences",
)

class UserPreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private object Keys {
        val LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")
        val AUTO_PLAY_ON_START = booleanPreferencesKey("auto_play_on_start")
        val LIVE_DJ_ALERTS_ENABLED = booleanPreferencesKey("live_dj_alerts_enabled")
        val STREAM_PREFERENCE = stringPreferencesKey("stream_preference")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val FAVORITE_SONGS_JSON = stringPreferencesKey("favorite_songs_json")
    }

    val preferencesFlow: Flow<UserPreferences> = context.radioPreferencesDataStore.data.map { prefs ->
        val streamPrefName = prefs[Keys.STREAM_PREFERENCE] ?: StreamPreference.AUTO.name
        val streamPref = runCatching { StreamPreference.valueOf(streamPrefName) }
            .getOrDefault(StreamPreference.AUTO)

        UserPreferences(
            liquidGlassEnabled = prefs[Keys.LIQUID_GLASS_ENABLED] ?: true,
            autoPlayOnStart = prefs[Keys.AUTO_PLAY_ON_START] ?: false,
            liveDjAlertsEnabled = prefs[Keys.LIVE_DJ_ALERTS_ENABLED] ?: true,
            streamPreference = streamPref,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        )
    }

    val favoritesFlow: Flow<List<FavoriteSong>> = context.radioPreferencesDataStore.data.map { prefs ->
        val raw = prefs[Keys.FAVORITE_SONGS_JSON].orEmpty()
        if (raw.isBlank()) {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<FavoriteSong>>(raw) }
                .getOrDefault(emptyList())
        }
    }

    suspend fun setLiquidGlassEnabled(enabled: Boolean) {
        context.radioPreferencesDataStore.edit { prefs ->
            prefs[Keys.LIQUID_GLASS_ENABLED] = enabled
        }
    }

    suspend fun setAutoPlayOnStart(enabled: Boolean) {
        context.radioPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTO_PLAY_ON_START] = enabled
        }
    }

    suspend fun setLiveDjAlertsEnabled(enabled: Boolean) {
        context.radioPreferencesDataStore.edit { prefs ->
            prefs[Keys.LIVE_DJ_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun setStreamPreference(preference: StreamPreference) {
        context.radioPreferencesDataStore.edit { prefs ->
            prefs[Keys.STREAM_PREFERENCE] = preference.name
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.radioPreferencesDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun toggleFavorite(title: String, artist: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || cleanTitle.equals(StationConfig.STATION_NAME, ignoreCase = true)) return
        val cleanArtist = artist.trim().ifBlank { StationConfig.STATION_NAME }
        val key = FavoriteSong.keyFor(cleanTitle, cleanArtist)

        context.radioPreferencesDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_SONGS_JSON]
                ?.takeIf { it.isNotBlank() }
                ?.let { runCatching { json.decodeFromString<List<FavoriteSong>>(it) }.getOrNull() }
                .orEmpty()

            val updated = if (current.any { it.key == key }) {
                current.filterNot { it.key == key }
            } else {
                listOf(
                    FavoriteSong(
                        key = key,
                        title = cleanTitle,
                        artist = cleanArtist,
                        savedAtMs = System.currentTimeMillis(),
                    ),
                ) + current.take(99)
            }

            prefs[Keys.FAVORITE_SONGS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun removeFavorite(key: String) {
        context.radioPreferencesDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_SONGS_JSON]
                ?.takeIf { it.isNotBlank() }
                ?.let { runCatching { json.decodeFromString<List<FavoriteSong>>(it) }.getOrNull() }
                .orEmpty()
            val updated = current.filterNot { it.key == key }
            prefs[Keys.FAVORITE_SONGS_JSON] = json.encodeToString(updated)
        }
    }
}
