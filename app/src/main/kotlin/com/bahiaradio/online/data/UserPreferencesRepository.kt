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

private val Context.radioPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bahia_radio_preferences",
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")
        val AUTO_PLAY_ON_START = booleanPreferencesKey("auto_play_on_start")
        val STREAM_PREFERENCE = stringPreferencesKey("stream_preference")
    }

    val preferencesFlow: Flow<UserPreferences> = context.radioPreferencesDataStore.data.map { prefs ->
        val streamPrefName = prefs[Keys.STREAM_PREFERENCE] ?: StreamPreference.AUTO.name
        val streamPref = runCatching { StreamPreference.valueOf(streamPrefName) }
            .getOrDefault(StreamPreference.AUTO)

        UserPreferences(
            liquidGlassEnabled = prefs[Keys.LIQUID_GLASS_ENABLED] ?: true,
            autoPlayOnStart = prefs[Keys.AUTO_PLAY_ON_START] ?: false,
            streamPreference = streamPref,
        )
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

    suspend fun setStreamPreference(preference: StreamPreference) {
        context.radioPreferencesDataStore.edit { prefs ->
            prefs[Keys.STREAM_PREFERENCE] = preference.name
        }
    }
}
