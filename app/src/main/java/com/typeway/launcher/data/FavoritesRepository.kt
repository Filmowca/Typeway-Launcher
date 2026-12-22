package com.typeway.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

// Dedicated local-only DataStore file for Favorites & Folders JSON.
private val Context.typewayFavoritesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "typeway_favorites",
)

class FavoritesRepository(context: Context) {

    private val dataStore = context.applicationContext.typewayFavoritesDataStore

    val favorites: Flow<FavoritesConfig> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            FavoritesCodec.decode(preferences[Keys.FAVORITES_JSON])
        }

    /** Atomically reads, transforms, and writes the favorites JSON if it changed. */
    suspend fun update(transform: (FavoritesConfig) -> FavoritesConfig) {
        dataStore.edit { preferences ->
            val current = FavoritesCodec.decode(preferences[Keys.FAVORITES_JSON])
            val updated = transform(current)
            if (updated != current) {
                preferences[Keys.FAVORITES_JSON] = FavoritesCodec.encode(updated)
            }
        }
    }

    private object Keys {
        val FAVORITES_JSON = stringPreferencesKey("favorites_json")
    }
}
