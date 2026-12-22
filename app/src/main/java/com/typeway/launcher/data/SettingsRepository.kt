package com.typeway.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// One DataStore instance per process; declared as a top-level delegate to guarantee uniqueness.
private val Context.typewaySettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "typeway_settings",
)

/**
 * Local-only settings persistence backed by Jetpack Preferences DataStore.
 * No cloud sync, no telemetry.
 */
class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.typewaySettingsDataStore

    val settings: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                // A corrupt/unreadable file should fall back to defaults instead of crashing.
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            UserSettings(
                allowHidingKeyboard = preferences[Keys.ALLOW_HIDING_KEYBOARD] ?: true,
                autoLaunchSingleMatch = preferences[Keys.AUTO_LAUNCH_SINGLE_MATCH] ?: false,
            )
        }

    suspend fun setAllowHidingKeyboard(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.ALLOW_HIDING_KEYBOARD] = enabled
        }
    }

    suspend fun setAutoLaunchSingleMatch(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[Keys.AUTO_LAUNCH_SINGLE_MATCH] = enabled
        }
    }

    private object Keys {
        val ALLOW_HIDING_KEYBOARD = booleanPreferencesKey("allow_hiding_keyboard")
        val AUTO_LAUNCH_SINGLE_MATCH = booleanPreferencesKey("auto_launch_single_match")
    }
}
