package com.typeway.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.typeway.launcher.search.FilesSearchMode
import com.typeway.launcher.search.WebSearchEngine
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

    suspend fun setClearSearchOnAppLaunch(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.CLEAR_SEARCH_ON_APP_LAUNCH] = enabled }
    }

    suspend fun setHomeButtonAction(action: HomeButtonAction) {
        dataStore.edit { preferences -> preferences[Keys.HOME_BUTTON_ACTION] = action.name }
    }

    suspend fun setWebSearchEngine(engine: WebSearchEngine) {
        dataStore.edit { preferences -> preferences[Keys.WEB_SEARCH_ENGINE] = engine.name }
    }

    suspend fun setContactsSearchEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.CONTACTS_SEARCH_ENABLED] = enabled }
    }

    suspend fun setFilesSearchMode(mode: FilesSearchMode) {
        dataStore.edit { preferences -> preferences[Keys.FILES_SEARCH_MODE] = mode.name }
    }

    suspend fun setFileFolderUris(uris: Set<String>) {
        dataStore.edit { preferences -> preferences[Keys.FILES_FOLDER_URIS] = uris }
    }

    suspend fun addFileFolderUri(uri: String) {
        if (uri.isBlank()) return
        dataStore.edit { preferences ->
            val current = preferences[Keys.FILES_FOLDER_URIS].orEmpty()
            preferences[Keys.FILES_FOLDER_URIS] = current + uri
        }
    }

    suspend fun removeFileFolderUri(uri: String) {
        dataStore.edit { preferences ->
            val current = preferences[Keys.FILES_FOLDER_URIS].orEmpty()
            if (uri in current) preferences[Keys.FILES_FOLDER_URIS] = current - uri
        }
    }

    // --- Onboarding, support card & home screen -------------------------------------------

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setSupportCardCollapsed(collapsed: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.SUPPORT_CARD_COLLAPSED] = collapsed }
    }

    suspend fun setNowPlayingEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.NOW_PLAYING_ENABLED] = enabled }
    }

    suspend fun setIconPackPackage(packageName: String?) {
        dataStore.edit { preferences -> preferences.setOrRemove(Keys.ICON_PACK_PACKAGE, packageName) }
    }

    suspend fun setShowAtAGlance(show: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.SHOW_AT_A_GLANCE] = show }
    }

    suspend fun setWallpaperScrimAlpha(alpha: Float) {
        val clamped = alpha.coerceIn(
            UserSettings.MIN_WALLPAPER_SCRIM_ALPHA,
            UserSettings.MAX_WALLPAPER_SCRIM_ALPHA,
        )
        dataStore.edit { preferences -> preferences[Keys.WALLPAPER_SCRIM_ALPHA] = clamped }
    }

    suspend fun setFavoritesDisplayMode(mode: FavoritesDisplayMode) {
        dataStore.edit { preferences -> preferences[Keys.FAVORITES_DISPLAY_MODE] = mode.name }
    }

    suspend fun setFavoriteIconSizeDp(sizeDp: Int) {
        val clamped = sizeDp.coerceIn(
            UserSettings.MIN_FAVORITE_ICON_SIZE_DP,
            UserSettings.MAX_FAVORITE_ICON_SIZE_DP,
        )
        dataStore.edit { preferences -> preferences[Keys.FAVORITE_ICON_SIZE_DP] = clamped }
    }

    suspend fun setFavoriteColumns(columns: Int) {
        val clamped = columns.coerceIn(
            UserSettings.MIN_FAVORITE_COLUMNS,
            UserSettings.MAX_FAVORITE_COLUMNS,
        )
        dataStore.edit { preferences -> preferences[Keys.FAVORITE_COLUMNS] = clamped }
    }

    suspend fun setShowFavoriteLabels(show: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.SHOW_FAVORITE_LABELS] = show }
    }

    suspend fun setThemedIconsEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.THEMED_ICONS_ENABLED] = enabled }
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

    /** Atomically applies all backup-controlled settings, keeping widgets and weather cache intact. */
    suspend fun applyBackupSettings(settings: UserSettings) {
        dataStore.edit { preferences ->
            preferences[Keys.ALLOW_HIDING_KEYBOARD] = settings.allowHidingKeyboard
            preferences[Keys.AUTO_LAUNCH_SINGLE_MATCH] = settings.autoLaunchSingleMatch
            preferences[Keys.CLEAR_SEARCH_ON_APP_LAUNCH] = settings.clearSearchOnAppLaunch
            preferences[Keys.HOME_BUTTON_ACTION] = settings.homeButtonAction.name
            preferences[Keys.ONBOARDING_COMPLETED] = settings.onboardingCompleted
            preferences[Keys.SUPPORT_CARD_COLLAPSED] = settings.supportCardCollapsed
            preferences[Keys.WEB_SEARCH_ENGINE] = settings.webSearchEngine.name
            preferences[Keys.CONTACTS_SEARCH_ENABLED] = settings.contactsSearchEnabled
            preferences[Keys.FILES_SEARCH_MODE] = settings.filesSearchMode.name
            preferences[Keys.FILES_FOLDER_URIS] = settings.filesFolderUris
            preferences[Keys.SHOW_AT_A_GLANCE] = settings.showAtAGlance
            preferences[Keys.NOW_PLAYING_ENABLED] = settings.nowPlayingEnabled
            preferences[Keys.WALLPAPER_SCRIM_ALPHA] = settings.wallpaperScrimAlpha.coerceIn(
                UserSettings.MIN_WALLPAPER_SCRIM_ALPHA,
                UserSettings.MAX_WALLPAPER_SCRIM_ALPHA,
            )
            preferences[Keys.FAVORITES_DISPLAY_MODE] = settings.favoritesDisplayMode.name
            preferences[Keys.FAVORITE_ICON_SIZE_DP] = settings.favoriteIconSizeDp.coerceIn(
                UserSettings.MIN_FAVORITE_ICON_SIZE_DP,
                UserSettings.MAX_FAVORITE_ICON_SIZE_DP,
            )
            preferences[Keys.FAVORITE_COLUMNS] = settings.favoriteColumns.takeIf {
                it in UserSettings.MIN_FAVORITE_COLUMNS..UserSettings.MAX_FAVORITE_COLUMNS
            } ?: UserSettings.DEFAULT_FAVORITE_COLUMNS
            preferences[Keys.SHOW_FAVORITE_LABELS] = settings.showFavoriteLabels
            preferences[Keys.THEMED_ICONS_ENABLED] = settings.themedIconsEnabled
            preferences.setOrRemove(Keys.ICON_PACK_PACKAGE, settings.iconPackPackage)
            preferences[Keys.CALENDAR_ENABLED] = settings.calendarEnabled
            preferences[Keys.CALENDAR_SELECTION_INITIALIZED] = settings.calendarSelectionInitialized
            preferences[Keys.CALENDAR_IDS] = settings.selectedCalendarIds.map { it.toString() }.toSet()
            preferences.setOrRemove(Keys.CALENDAR_APP_PACKAGE, settings.calendarAppPackage)
            preferences[Keys.WEATHER_MODE] = settings.weatherMode.name
            preferences[Keys.WEATHER_USE_COARSE_LOCATION] = settings.weatherUseCoarseLocation
            preferences.setWeatherCity(settings.weatherCity)
            preferences.setOrRemove(Keys.WEATHER_APP_PACKAGE, settings.weatherAppPackage)
            preferences.setOrRemove(Keys.CLOCK_APP_PACKAGE, settings.clockAppPackage)
        }
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.setWeatherCity(city: WeatherPlace?) {
        if (city == null) {
            remove(Keys.WEATHER_CITY_JSON)
        } else {
            this[Keys.WEATHER_CITY_JSON] = json.encodeToString(WeatherPlace.serializer(), city)
        }
    }

    // --- Mapping ---------------------------------------------------------------------------

    private fun Preferences.toUserSettings(): UserSettings = UserSettings(
        allowHidingKeyboard = this[Keys.ALLOW_HIDING_KEYBOARD] ?: true,
        autoLaunchSingleMatch = this[Keys.AUTO_LAUNCH_SINGLE_MATCH] ?: false,
        clearSearchOnAppLaunch = this[Keys.CLEAR_SEARCH_ON_APP_LAUNCH] ?: true,
        homeButtonAction = enumOrDefault(this[Keys.HOME_BUTTON_ACTION], HomeButtonAction.TOGGLE_KEYBOARD),
        webSearchEngine = enumOrDefault(this[Keys.WEB_SEARCH_ENGINE], WebSearchEngine.DUCKDUCKGO),
        contactsSearchEnabled = this[Keys.CONTACTS_SEARCH_ENABLED] ?: false,
        filesSearchMode = enumOrDefault(this[Keys.FILES_SEARCH_MODE], FilesSearchMode.OFF),
        filesFolderUris = this[Keys.FILES_FOLDER_URIS].orEmpty(),
        onboardingCompleted = this[Keys.ONBOARDING_COMPLETED] ?: false,
        supportCardCollapsed = this[Keys.SUPPORT_CARD_COLLAPSED] ?: false,
        showAtAGlance = this[Keys.SHOW_AT_A_GLANCE] ?: true,
        nowPlayingEnabled = this[Keys.NOW_PLAYING_ENABLED] ?: false,
        wallpaperScrimAlpha = (this[Keys.WALLPAPER_SCRIM_ALPHA] ?: UserSettings.DEFAULT_WALLPAPER_SCRIM_ALPHA)
            .coerceIn(
                UserSettings.MIN_WALLPAPER_SCRIM_ALPHA,
                UserSettings.MAX_WALLPAPER_SCRIM_ALPHA,
            ),
        favoritesDisplayMode = enumOrDefault(
            this[Keys.FAVORITES_DISPLAY_MODE],
            FavoritesDisplayMode.ICONS_WITH_LABELS,
        ),
        favoriteIconSizeDp = (this[Keys.FAVORITE_ICON_SIZE_DP] ?: UserSettings.DEFAULT_FAVORITE_ICON_SIZE_DP)
            .coerceIn(
                UserSettings.MIN_FAVORITE_ICON_SIZE_DP,
                UserSettings.MAX_FAVORITE_ICON_SIZE_DP,
            ),
        favoriteColumns = (this[Keys.FAVORITE_COLUMNS] ?: UserSettings.DEFAULT_FAVORITE_COLUMNS)
            .takeIf { it in UserSettings.MIN_FAVORITE_COLUMNS..UserSettings.MAX_FAVORITE_COLUMNS }
            ?: UserSettings.DEFAULT_FAVORITE_COLUMNS,
        showFavoriteLabels = this[Keys.SHOW_FAVORITE_LABELS] ?: true,
        themedIconsEnabled = this[Keys.THEMED_ICONS_ENABLED] ?: false,
        iconPackPackage = this[Keys.ICON_PACK_PACKAGE]?.takeIf { it.isNotBlank() },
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
        val CLEAR_SEARCH_ON_APP_LAUNCH = booleanPreferencesKey("clear_search_on_app_launch")
        val HOME_BUTTON_ACTION = stringPreferencesKey("home_button_action")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SUPPORT_CARD_COLLAPSED = booleanPreferencesKey("support_card_collapsed")
        val NOW_PLAYING_ENABLED = booleanPreferencesKey("now_playing_enabled")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val WEB_SEARCH_ENGINE = stringPreferencesKey("web_search_engine")
        val CONTACTS_SEARCH_ENABLED = booleanPreferencesKey("contacts_search_enabled")
        val FILES_SEARCH_MODE = stringPreferencesKey("files_search_mode")
        val FILES_FOLDER_URIS = stringSetPreferencesKey("files_folder_uris")
        val SHOW_AT_A_GLANCE = booleanPreferencesKey("show_at_a_glance")
        val WALLPAPER_SCRIM_ALPHA = floatPreferencesKey("wallpaper_scrim_alpha")
        val FAVORITES_DISPLAY_MODE = stringPreferencesKey("favorites_display_mode")
        val FAVORITE_ICON_SIZE_DP = intPreferencesKey("favorite_icon_size_dp")
        val FAVORITE_COLUMNS = intPreferencesKey("favorite_columns")
        val SHOW_FAVORITE_LABELS = booleanPreferencesKey("show_favorite_labels")
        val THEMED_ICONS_ENABLED = booleanPreferencesKey("themed_icons_enabled")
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
