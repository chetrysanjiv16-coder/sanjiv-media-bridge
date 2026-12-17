package com.sanjiv.mediabridge.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.sanjiv.mediabridge.data.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "app_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val WIFI_ONLY = booleanPreferencesKey("wifi_only")
        val INCLUDE_LOCATION = booleanPreferencesKey("include_location_metadata")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            wifiOnly = prefs[Keys.WIFI_ONLY] ?: true,
            includeLocationMetadata = prefs[Keys.INCLUDE_LOCATION] ?: false
        )
    }

    suspend fun setWifiOnly(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.WIFI_ONLY] = enabled
        }
    }

    suspend fun setIncludeLocationMetadata(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.INCLUDE_LOCATION] = enabled
        }
    }
}
