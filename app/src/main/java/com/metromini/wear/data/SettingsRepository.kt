package com.metromini.wear.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.metromini.wear.model.MetronomeConfig
import com.metromini.wear.model.MetronomePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.metroDataStore: DataStore<Preferences> by preferencesDataStore(name = "metromini_prefs")

class SettingsRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val CONFIG = stringPreferencesKey("config_json")
        val PRESETS = stringPreferencesKey("presets_json")
    }

    val configFlow: Flow<MetronomeConfig> = context.metroDataStore.data.map { prefs ->
        prefs[Keys.CONFIG]?.let { raw ->
            runCatching { json.decodeFromString<MetronomeConfig>(raw) }.getOrNull()
        } ?: MetronomeConfig()
    }

    val presetsFlow: Flow<List<MetronomePreset>> = context.metroDataStore.data.map { prefs ->
        prefs[Keys.PRESETS]?.let { raw ->
            runCatching { json.decodeFromString<List<MetronomePreset>>(raw) }.getOrNull()
        } ?: MetronomePreset.DEFAULTS
    }

    suspend fun readConfigOnce(): MetronomeConfig = configFlow.first()
    suspend fun readPresetsOnce(): List<MetronomePreset> = presetsFlow.first()

    suspend fun saveConfig(config: MetronomeConfig) {
        context.metroDataStore.edit { prefs ->
            prefs[Keys.CONFIG] = json.encodeToString(config)
        }
    }

    suspend fun savePresets(presets: List<MetronomePreset>) {
        context.metroDataStore.edit { prefs ->
            prefs[Keys.PRESETS] = json.encodeToString(presets)
        }
    }
}
