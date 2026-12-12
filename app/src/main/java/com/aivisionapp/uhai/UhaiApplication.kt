package com.aivisionapp.uhai

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.aivisionapp.uhai.data.AppContainer
import com.aivisionapp.uhai.data.DefaultAppContainer
import com.aivisionapp.uhai.data.local.SettingsDataStore




private const val PREFERENCE_NAME = "settings"		//  the name of the Preferences Datastore
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = PREFERENCE_NAME)

class UhaiApplication : Application()
{
    lateinit var container: AppContainer
    lateinit var settingsDataStore: SettingsDataStore

    override fun onCreate() {
        super.onCreate()

        container = DefaultAppContainer()
        settingsDataStore = SettingsDataStore(dataStore)
    }
}