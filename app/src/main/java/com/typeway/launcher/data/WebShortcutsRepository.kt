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

private val Context.typewayWebShortcutsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "typeway_web_shortcuts",
)

/**
 * Local-only DataStore persistence for custom browser URL shortcuts and pinned-shortcut labels.
 */
class WebShortcutsRepository(context: Context) {

    private val dataStore = context.applicationContext.typewayWebShortcutsDataStore

    val shortcutsData: Flow<WebShortcutsData> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences -> WebShortcutsCodec.decode(preferences[Keys.SHORTCUTS_JSON]) }

    suspend fun upsertWebShortcut(shortcut: CustomWebShortcut) {
        dataStore.edit { preferences ->
            val current = WebShortcutsCodec.decode(preferences[Keys.SHORTCUTS_JSON])
            val existingIndex = current.webShortcuts.indexOfFirst { it.id == shortcut.id }
            val updatedList = if (existingIndex >= 0) {
                current.webShortcuts.toMutableList().apply { set(existingIndex, shortcut) }
            } else {
                current.webShortcuts + shortcut
            }
            preferences[Keys.SHORTCUTS_JSON] = WebShortcutsCodec.encode(
                current.copy(webShortcuts = updatedList),
            )
        }
    }

    suspend fun removeWebShortcut(shortcutId: String) {
        dataStore.edit { preferences ->
            val current = WebShortcutsCodec.decode(preferences[Keys.SHORTCUTS_JSON])
            val filtered = current.webShortcuts.filterNot { it.id == shortcutId }
            if (filtered.size != current.webShortcuts.size) {
                preferences[Keys.SHORTCUTS_JSON] = WebShortcutsCodec.encode(
                    current.copy(webShortcuts = filtered),
                )
            }
        }
    }

    suspend fun upsertPinnedShortcutRecord(record: PinnedShortcutRecord) {
        dataStore.edit { preferences ->
            val current = WebShortcutsCodec.decode(preferences[Keys.SHORTCUTS_JSON])
            val filtered = current.pinnedShortcuts.filterNot {
                it.packageName == record.packageName &&
                    it.shortcutId == record.shortcutId &&
                    it.userSerialNumber == record.userSerialNumber
            }
            preferences[Keys.SHORTCUTS_JSON] = WebShortcutsCodec.encode(
                current.copy(pinnedShortcuts = filtered + record),
            )
        }
    }

    suspend fun removePinnedShortcutRecord(
        packageName: String,
        shortcutId: String,
        userSerialNumber: Long,
    ) {
        dataStore.edit { preferences ->
            val current = WebShortcutsCodec.decode(preferences[Keys.SHORTCUTS_JSON])
            val filtered = current.pinnedShortcuts.filterNot {
                it.packageName == packageName &&
                    it.shortcutId == shortcutId &&
                    it.userSerialNumber == userSerialNumber
            }
            if (filtered.size != current.pinnedShortcuts.size) {
                preferences[Keys.SHORTCUTS_JSON] = WebShortcutsCodec.encode(
                    current.copy(pinnedShortcuts = filtered),
                )
            }
        }
    }

    suspend fun replaceWebShortcuts(webShortcuts: List<CustomWebShortcut>) {
        dataStore.edit { preferences ->
            val current = WebShortcutsCodec.decode(preferences[Keys.SHORTCUTS_JSON])
            val sanitized = webShortcuts.mapNotNull { item ->
                val cleanUrl = WebShortcutUrlUtils.normalizeUrl(item.url) ?: return@mapNotNull null
                val cleanId = item.id.trim().takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                item.copy(
                    id = cleanId,
                    label = WebShortcutUrlUtils.suggestLabel(item.label, cleanUrl),
                    url = cleanUrl,
                    browserPackage = item.browserPackage?.trim()?.takeIf { it.isNotEmpty() },
                )
            }.distinctBy { it.id }
            preferences[Keys.SHORTCUTS_JSON] = WebShortcutsCodec.encode(
                current.copy(webShortcuts = sanitized),
            )
        }
    }

    private object Keys {
        val SHORTCUTS_JSON = stringPreferencesKey("web_shortcuts_json")
    }
}
