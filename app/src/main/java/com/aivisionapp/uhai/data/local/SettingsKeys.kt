package com.aivisionapp.uhai.data.local

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey



object SettingsKeys
{
    val GEMINI_API_KEY: Preferences.Key<String> = stringPreferencesKey("gemini_api_key")
}

