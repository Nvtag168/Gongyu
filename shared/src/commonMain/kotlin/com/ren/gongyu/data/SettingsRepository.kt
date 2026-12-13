package com.ren.gongyu.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

class SettingsRepository(
    private val dataStore: DataStore<Preferences>
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val key = stringPreferencesKey("settings_json")

    val settings: Flow<SettingsData> = dataStore.data.map { prefs ->
        decode(prefs[key])
    }

    suspend fun get(): SettingsData = settings.first()

    suspend fun update(transform: (SettingsData) -> SettingsData) {
        dataStore.edit { prefs ->
            val current = decode(prefs[key])
            prefs[key] = json.encodeToString(SettingsData.serializer(), transform(current))
        }
    }

    private fun decode(raw: String?): SettingsData {
        if (raw.isNullOrBlank()) return SettingsData()
        return try {
            json.decodeFromString(SettingsData.serializer(), raw)
        } catch (_: Exception) {
            SettingsData()
        }
    }
}
