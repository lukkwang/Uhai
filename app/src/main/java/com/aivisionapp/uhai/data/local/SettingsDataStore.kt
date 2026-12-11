package com.aivisionapp.uhai.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class SettingsDataStore(private val dataStore: DataStore<Preferences>)
{
    val settingsFlow: Flow<AppSettingsUiState> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            //Log.d("DataStore", prefs[SettingsKeys.GEMINI_API_KEY]!!)
            AppSettingsUiState(
                geminiApiKey = prefs[SettingsKeys.GEMINI_API_KEY] ?: "",
            )
        }

    suspend fun <T> saveSetting(key: Preferences.Key<T>, value: T) {
        dataStore.edit { preferences ->
            preferences[key] = value
        }
    }
}