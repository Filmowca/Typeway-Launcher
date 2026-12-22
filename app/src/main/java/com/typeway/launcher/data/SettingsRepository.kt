package com.typeway.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.weather.WeatherPlace
import com.typeway.launcher.weather.WeatherSnapshot
import com.typeway.launcher.widget.WidgetHeight
import com.typeway.launcher.widget.WidgetSlot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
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
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val settings: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                // A corrupt/unreadable file should fall back to defaults instead of crashing.
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences -> preferences.toUserSettings() }

    /** Last fetched weather snapshot with its timestamp; cached locally in DataStore. */
    val weatherCache: Flow<WeatherSnapshot?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[Keys.WEATHER_CACHE_JSON]?.let { raw ->
                runCatching { json.decodeFromString(WeatherSnapshot.serializer(), raw) }.getOrNull()
            }
        }

    // --- Keyboard & search -----------------------------------------------------------------

    suspend fun setAllowHidingKeyboard(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.ALLOW_HIDING_KEYBOARD] = enabled }
    }

    suspend fun setAutoLaunchSingleMatch(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.AUTO_LAUNCH_SINGLE_MATCH] = enabled }
    }

    // --- Home screen & favorites -----------------------------------------------------------

    suspend fun setShowAtAGlance(show: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.SHOW_AT_A_GLANCE] = show }
    }

    suspend fun setFavoritesDisplayMode(mode: FavoritesDisplayMode) {
        dataStore.edit { preferences -> preferences[Keys.FAVORITES_DISPLAY_MODE] = mode.name }
    }

    // --- Widgets ---------------------------------------------------------------------------

    suspend fun addWidgetSlot(appWidgetId: Int, height: WidgetHeight = WidgetHeight.MEDIUM) {
        dataStore.edit { preferences ->
            val current = preferences.decodeWidgets()
            if (current.none { it.appWidgetId == appWidgetId }) {
                preferences[Keys.WIDGETS_JSON] = json.encodeToString(
                    ListSerializer(WidgetSlot.serializer()),
                    current + WidgetSlot(appWidgetId = appWidgetId, height = height),
                )
            }
        }
    }

    suspend fun removeWidgetSlots(appWidgetIds: Set<Int>) {
        if (appWidgetIds.isEmpty()) return
        dataStore.edit { preferences ->
            val current = preferences.decodeWidgets()
            val remaining = current.filterNot { it.appWidgetId in appWidgetIds }
            if (remaining.size != current.size) {
                preferences[Keys.WIDGETS_JSON] = json.encodeToString(
                    ListSerializer(WidgetSlot.serializer()),
                    remaining,
                )
            }
        }
    }

    suspend fun updateWidgetHeight(appWidgetId: Int, height: WidgetHeight) {
        dataStore.edit { preferences ->
            val current = preferences.decodeWidgets()
            val updated = current.map { slot ->
                if (slot.appWidgetId == appWidgetId) slot.copy(height = height) else slot
            }
            if (updated != current) {
                preferences[Keys.WIDGETS_JSON] = json.encodeToString(
                    ListSerializer(WidgetSlot.serializer()),
                    updated,
                )
            }
        }
    }

    // --- Calendar (opt-in) -----------------------------------------------------------------

    suspend fun setCalendarEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.CALENDAR_ENABLED] = enabled }
    }

    suspend fun setCalendarSelection(ids: Set<Long>, initialized: Boolean = true) {
        dataStore.edit { preferences ->
            preferences[Keys.CALENDAR_IDS] = ids.map { it.toString() }.toSet()
            preferences[Keys.CALENDAR_SELECTION_INITIALIZED] = initialized
        }
    }

    suspend fun setCalendarAppPackage(packageName: String?) {
        dataStore.edit { preferences -> preferences.setOrRemove(Keys.CALENDAR_APP_PACKAGE, packageName) }
    }

    // --- Weather ---------------------------------------------------------------------------

    suspend fun setWeatherMode(mode: WeatherMode) {
        dataStore.edit { preferences -> preferences[Keys.WEATHER_MODE] = mode.name }
    }

    suspend fun setWeatherUseCoarseLocation(useLocation: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.WEATHER_USE_COARSE_LOCATION] = useLocation }
    }

    /** Selecting a manual city switches weather location mode to manual (coarse location off). */
    suspend fun setWeatherCity(city: WeatherPlace?) {
        dataStore.edit { preferences ->
            if (city == null) {
                preferences.remove(Keys.WEATHER_CITY_JSON)
            } else {
                preferences[Keys.WEATHER_CITY_JSON] = json.encodeToString(WeatherPlace.serializer(), city)
                preferences[Keys.WEATHER_USE_COARSE_LOCATION] = false
            }
        }
    }

    suspend fun setWeatherAppPackage(packageName: String?) {
        dataStore.edit { preferences -> preferences.setOrRemove(Keys.WEATHER_APP_PACKAGE, packageName) }
    }

    suspend fun saveWeatherCache(snapshot: WeatherSnapshot) {
        dataStore.edit { preferences ->
            preferences[Keys.WEATHER_CACHE_JSON] = json.encodeToString(WeatherSnapshot.serializer(), snapshot)
        }
    }

    suspend fun clearWeatherCache() {
        dataStore.edit { preferences -> preferences.remove(Keys.WEATHER_CACHE_JSON) }
    }

    // --- Clock -----------------------------------------------------------------------------

    suspend fun setClockAppPackage(packageName: String?) {
        dataStore.edit { preferences -> preferences.setOrRemove(Keys.CLOCK_APP_PACKAGE, packageName) }
    }

    // --- Mapping ---------------------------------------------------------------------------

    private fun Preferences.toUserSettings(): UserSettings = UserSettings(
        allowHidingKeyboard = this[Keys.ALLOW_HIDING_KEYBOARD] ?: true,
        autoLaunchSingleMatch = this[Keys.AUTO_LAUNCH_SINGLE_MATCH] ?: false,
        showAtAGlance = this[Keys.SHOW_AT_A_GLANCE] ?: true,
        favoritesDisplayMode = enumOrDefault(
            this[Keys.FAVORITES_DISPLAY_MODE],
            FavoritesDisplayMode.ICONS_WITH_LABELS,
        ),
        widgets = decodeWidgets(),
        calendarEnabled = this[Keys.CALENDAR_ENABLED] ?: false,
        calendarSelectionInitialized = this[Keys.CALENDAR_SELECTION_INITIALIZED] ?: false,
        selectedCalendarIds = this[Keys.CALENDAR_IDS]
            ?.mapNotNull { value -> value.toLongOrNull() }
            ?.toSet()
            .orEmpty(),
        calendarAppPackage = this[Keys.CALENDAR_APP_PACKAGE]?.takeIf { it.isNotBlank() },
        weatherMode = enumOrDefault(this[Keys.WEATHER_MODE], WeatherMode.OFF),
        weatherUseCoarseLocation = this[Keys.WEATHER_USE_COARSE_LOCATION] ?: false,
        weatherCity = this[Keys.WEATHER_CITY_JSON]?.let { raw ->
            runCatching { json.decodeFromString(WeatherPlace.serializer(), raw) }.getOrNull()
        },
        weatherAppPackage = this[Keys.WEATHER_APP_PACKAGE]?.takeIf { it.isNotBlank() },
        clockAppPackage = this[Keys.CLOCK_APP_PACKAGE]?.takeIf { it.isNotBlank() },
    )

    private fun Preferences.decodeWidgets(): List<WidgetSlot> {
        val raw = this[Keys.WIDGETS_JSON] ?: return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(WidgetSlot.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.setOrRemove(
        key: Preferences.Key<String>,
        value: String?,
    ) {
        if (value.isNullOrBlank()) remove(key) else this[key] = value
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
        name?.let { raw -> enumValues<T>().firstOrNull { it.name == raw } } ?: default

    private object Keys {
        val ALLOW_HIDING_KEYBOARD = booleanPreferencesKey("allow_hiding_keyboard")
        val AUTO_LAUNCH_SINGLE_MATCH = booleanPreferencesKey("auto_launch_single_match")
        val SHOW_AT_A_GLANCE = booleanPreferencesKey("show_at_a_glance")
        val FAVORITES_DISPLAY_MODE = stringPreferencesKey("favorites_display_mode")
        val WIDGETS_JSON = stringPreferencesKey("widgets_json")
        val CALENDAR_ENABLED = booleanPreferencesKey("calendar_enabled")
        val CALENDAR_SELECTION_INITIALIZED = booleanPreferencesKey("calendar_selection_initialized")
        val CALENDAR_IDS = stringSetPreferencesKey("calendar_ids")
        val CALENDAR_APP_PACKAGE = stringPreferencesKey("calendar_app_package")
        val WEATHER_MODE = stringPreferencesKey("weather_mode")
        val WEATHER_USE_COARSE_LOCATION = booleanPreferencesKey("weather_use_coarse_location")
        val WEATHER_CITY_JSON = stringPreferencesKey("weather_city_json")
        val WEATHER_APP_PACKAGE = stringPreferencesKey("weather_app_package")
        val WEATHER_CACHE_JSON = stringPreferencesKey("weather_cache_json")
        val CLOCK_APP_PACKAGE = stringPreferencesKey("clock_app_package")
    }
}
