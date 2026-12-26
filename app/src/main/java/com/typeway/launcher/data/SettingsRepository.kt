package com.typeway.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.typeway.launcher.search.FilesSearchMode
import com.typeway.launcher.search.WebSearchEngine
import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.weather.WeatherPlace
import com.typeway.launcher.weather.WeatherSnapshot
import com.typeway.launcher.widget.WidgetHeight
import com.typeway.launcher.widget.clampWidgetHeightDp
import com.typeway.launcher.widget.WidgetSlot
import com.typeway.launcher.widget.WidgetStackHeight
import com.typeway.launcher.widget.WidgetStackPlacement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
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

    suspend fun setHideKeyboardOnAllApps(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.HIDE_KEYBOARD_ON_ALL_APPS] = enabled }
    }

    suspend fun setSwipeDownNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.SWIPE_DOWN_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setSwipeUpDrawerEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.SWIPE_UP_DRAWER_ENABLED] = enabled }
    }

    suspend fun setDoubleTapLockEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.DOUBLE_TAP_LOCK_ENABLED] = enabled }
    }

    suspend fun setHideKeyboardOnScroll(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.HIDE_KEYBOARD_ON_SCROLL] = enabled }
    }

    suspend fun setEnterLaunchesTopResult(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.ENTER_LAUNCHES_TOP_RESULT] = enabled }
    }

    suspend fun setQuickActionsEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.QUICK_ACTIONS_ENABLED] = enabled }
    }

    /** Empty string explicitly disables secret-phrase quick access. */
    suspend fun setHiddenAppsSecretPhrase(phrase: String) {
        val clean = phrase.trimStart()
        dataStore.edit { preferences -> preferences[Keys.HIDDEN_APPS_SECRET_PHRASE] = clean }
    }

    suspend fun setHiddenAppsBiometricEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.HIDDEN_APPS_BIOMETRIC_ENABLED] = enabled }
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

    // --- Appearance & theme ----------------------------------------------------------------

    suspend fun setAppThemeMode(mode: AppThemeMode) {
        dataStore.edit { preferences -> preferences[Keys.APP_THEME_MODE] = mode.name }
    }

    suspend fun setColorPalette(palette: ColorPaletteOption) {
        dataStore.edit { preferences -> preferences[Keys.COLOR_PALETTE] = palette.name }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.AMOLED_BLACK] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.HAPTICS_ENABLED] = enabled }
    }

    // --- Onboarding, support card & home screen -------------------------------------------

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setSupportCardCollapsed(collapsed: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.SUPPORT_CARD_COLLAPSED] = collapsed }
    }

    /** Initializes the first-use timestamp exactly once; never overwrites a stored value. */
    suspend fun ensureFirstUseTimestamp(nowMs: Long = System.currentTimeMillis()) {
        dataStore.edit { preferences ->
            val existing = preferences[Keys.FIRST_INSTALL_OR_USE_TS] ?: 0L
            if (existing <= 0L) {
                preferences[Keys.FIRST_INSTALL_OR_USE_TS] = nowMs.coerceAtLeast(1L)
            }
        }
    }

    /** Persists the outcome of a shown voluntary support reminder (stage, timestamp, opt-out). */
    suspend fun recordSupportReminderShown(
        targetStage: Int,
        shownAtMs: Long = System.currentTimeMillis(),
        neverShowAgain: Boolean = false,
    ) {
        dataStore.edit { preferences ->
            val existingStage = preferences[Keys.SUPPORT_REMINDER_STAGE] ?: 0
            preferences[Keys.SUPPORT_REMINDER_STAGE] = maxOf(existingStage, targetStage.coerceIn(0, 2))
            preferences[Keys.LAST_SUPPORT_REMINDER_SHOWN_TS] = shownAtMs
            if (neverShowAgain) preferences[Keys.SUPPORT_REMINDER_NEVER_SHOW_AGAIN] = true
        }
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

    suspend fun setHomeTextColor(color: HomeTextColor) {
        dataStore.edit { preferences -> preferences[Keys.HOME_TEXT_COLOR] = color.name }
    }

    suspend fun setAtAGlanceAlignment(alignment: AtAGlanceAlignment) {
        dataStore.edit { preferences -> preferences[Keys.AT_A_GLANCE_ALIGNMENT] = alignment.name }
    }

    suspend fun setClockFontWeight(weight: ClockFontWeightOption) {
        dataStore.edit { preferences -> preferences[Keys.CLOCK_FONT_WEIGHT] = weight.name }
    }

    suspend fun setAToZTopStripMode(mode: AToZTopStripMode) {
        dataStore.edit { preferences -> preferences[Keys.AT_OZ_TOP_STRIP_MODE] = mode.name }
    }

    suspend fun setAToZRailSize(size: AToZRailSize) {
        dataStore.edit { preferences -> preferences[Keys.AT_OZ_RAIL_SIZE] = size.name }
    }

    suspend fun setAToZRailSide(side: AToZRailSide) {
        dataStore.edit { preferences -> preferences[Keys.AT_OZ_RAIL_SIDE] = side.name }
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

    suspend fun setFavoritesRowCount(rows: Int) {
        val clamped = rows.coerceIn(
            UserSettings.MIN_FAVORITE_ROWS,
            UserSettings.MAX_FAVORITE_ROWS,
        )
        dataStore.edit { preferences -> preferences[Keys.FAVORITES_ROW_COUNT] = clamped }
    }

    suspend fun setShowFavoriteLabels(show: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.SHOW_FAVORITE_LABELS] = show }
    }

    suspend fun setThemedIconsEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.THEMED_ICONS_ENABLED] = enabled }
    }

    // --- Widgets ---------------------------------------------------------------------------

    suspend fun addWidgetSlot(
        appWidgetId: Int,
        height: WidgetHeight = WidgetHeight.MEDIUM,
        heightDp: Int? = null,
    ) {
        dataStore.edit { preferences ->
            val current = preferences.decodeWidgets()
            if (current.none { it.appWidgetId == appWidgetId }) {
                preferences[Keys.WIDGETS_JSON] = json.encodeToString(
                    ListSerializer(WidgetSlot.serializer()),
                    current + WidgetSlot(
                        appWidgetId = appWidgetId,
                        height = height,
                        heightDp = heightDp?.let(::clampWidgetHeightDp),
                    ),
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

    /** Persists an individual height (dp, clamped 76..260) for one widget slot. */
    suspend fun updateWidgetHeightDp(appWidgetId: Int, heightDp: Int) {
        val clamped = clampWidgetHeightDp(heightDp)
        dataStore.edit { preferences ->
            val current = preferences.decodeWidgets()
            val updated = current.map { slot ->
                if (slot.appWidgetId == appWidgetId) slot.copy(heightDp = clamped) else slot
            }
            if (updated != current) {
                preferences[Keys.WIDGETS_JSON] = json.encodeToString(
                    ListSerializer(WidgetSlot.serializer()),
                    updated,
                )
            }
        }
    }

    /** Reorders a widget slot inside the swipeable Home stack (delta -1 = earlier, +1 = later). */
    suspend fun moveWidgetSlot(appWidgetId: Int, delta: Int) {
        dataStore.edit { preferences ->
            val current = preferences.decodeWidgets()
            val index = current.indexOfFirst { it.appWidgetId == appWidgetId }
            if (index < 0) return@edit
            val target = (index + delta).coerceIn(0, current.lastIndex)
            if (target == index) return@edit
            val updated = current.toMutableList()
            val moved = updated.removeAt(index)
            updated.add(target, moved)
            preferences[Keys.WIDGETS_JSON] = json.encodeToString(
                ListSerializer(WidgetSlot.serializer()),
                updated,
            )
        }
    }

    suspend fun setWidgetStackHeight(height: WidgetStackHeight) {
        dataStore.edit { preferences -> preferences[Keys.WIDGET_STACK_HEIGHT] = height.name }
    }

    suspend fun setWidgetStackPlacement(placement: WidgetStackPlacement) {
        dataStore.edit { preferences -> preferences[Keys.WIDGET_STACK_PLACEMENT] = placement.name }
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

    // --- App usage time reminders (5 / 15 / 30 / 60 min) -----------------------------------

    suspend fun setUsageRemindersEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[Keys.USAGE_REMINDERS_ENABLED] = enabled }
    }

    suspend fun setUsageReminderPackages(packages: Set<String>) {
        val clean = packages.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        dataStore.edit { preferences -> preferences[Keys.USAGE_REMINDER_PACKAGES] = clean }
    }

    suspend fun toggleUsageReminderPackage(packageName: String) {
        val clean = packageName.trim()
        if (clean.isEmpty()) return
        dataStore.edit { preferences ->
            val current = preferences[Keys.USAGE_REMINDER_PACKAGES].orEmpty()
            preferences[Keys.USAGE_REMINDER_PACKAGES] = if (clean in current) {
                current - clean
            } else {
                current + clean
            }
        }
    }

    // --- Universal search upgrades (A1–A6) -------------------------------------------------

    suspend fun setSearchAppShortcutsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SEARCH_APP_SHORTCUTS_ENABLED] = enabled }
    }

    suspend fun setSearchBangsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SEARCH_BANGS_ENABLED] = enabled }
    }

    suspend fun setSearchCalendarEventsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SEARCH_CALENDAR_EVENTS_ENABLED] = enabled }
    }

    suspend fun setCurrencyConversionEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CURRENCY_CONVERSION_ENABLED] = enabled }
    }

    suspend fun setDirectPhoneAndTimerEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DIRECT_PHONE_AND_TIMER_ENABLED] = enabled }
    }

    suspend fun setQuickNotesEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.QUICK_NOTES_ENABLED] = enabled }
    }

    suspend fun setQuickNotesCardInPanel(enabled: Boolean) {
        dataStore.edit { it[Keys.QUICK_NOTES_CARD_IN_PANEL] = enabled }
    }

    // --- Notification badges & mindful launch delay (B7–B8) --------------------------------

    suspend fun setNotificationBadgesEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFICATION_BADGES_ENABLED] = enabled }
    }

    suspend fun setNotificationBadgeStyle(style: NotificationBadgeStyle) {
        dataStore.edit { it[Keys.NOTIFICATION_BADGE_STYLE] = style.name }
    }

    suspend fun setMindfulDelayEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.MINDFUL_DELAY_ENABLED] = enabled }
    }

    suspend fun setMindfulDelaySeconds(seconds: Int) {
        val clean = if (seconds in UserSettings.MINDFUL_DELAY_OPTIONS) {
            seconds
        } else {
            UserSettings.DEFAULT_MINDFUL_DELAY_SECONDS
        }
        dataStore.edit { it[Keys.MINDFUL_DELAY_SECONDS] = clean }
    }

    suspend fun setMindfulDelayPackages(packages: Set<String>) {
        val clean = packages.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        dataStore.edit { it[Keys.MINDFUL_DELAY_PACKAGES] = clean }
    }

    suspend fun toggleMindfulDelayPackage(packageName: String) {
        val clean = packageName.trim()
        if (clean.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs[Keys.MINDFUL_DELAY_PACKAGES].orEmpty()
            prefs[Keys.MINDFUL_DELAY_PACKAGES] = if (clean in current) current - clean else current + clean
        }
    }

    // --- Icon styling, glassmorphism & status badges (C10, C12, D17) -----------------------

    suspend fun setIconShape(shape: IconShapeOption) {
        dataStore.edit { it[Keys.ICON_SHAPE] = shape.name }
    }

    suspend fun setTextOnlyMode(enabled: Boolean) {
        dataStore.edit { it[Keys.TEXT_ONLY_MODE] = enabled }
    }

    suspend fun setFrostedGlassEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.FROSTED_GLASS_ENABLED] = enabled }
    }

    suspend fun setShowAppStatusBadgesEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_APP_STATUS_BADGES_ENABLED] = enabled }
    }

    // --- Gestures, A–Z categories, adaptive layout & Home rotation lock (D14–D16, D18) -----

    suspend fun setFavoriteIconSwipeEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.FAVORITE_ICON_SWIPE_ENABLED] = enabled }
    }

    suspend fun setFavoriteSwipeAction(favoriteItemId: String, targetComponentKey: String?) {
        if (favoriteItemId.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs.decodeStringMap(Keys.FAVORITE_SWIPE_ACTIONS_JSON).toMutableMap()
            val clean = targetComponentKey?.trim()?.takeIf { it.isNotEmpty() }
            if (clean == null) current.remove(favoriteItemId) else current[favoriteItemId] = clean
            prefs[Keys.FAVORITE_SWIPE_ACTIONS_JSON] = encodeStringMap(current)
        }
    }

    suspend fun setSwipeLeftAction(action: HomeSwipeAction) {
        dataStore.edit { it[Keys.SWIPE_LEFT_ACTION] = action.name }
    }

    suspend fun setSwipeLeftAppPackage(packageName: String?) {
        dataStore.edit { it.setOrRemove(Keys.SWIPE_LEFT_APP_PACKAGE, packageName) }
    }

    suspend fun setSwipeRightAction(action: HomeSwipeAction) {
        dataStore.edit { it[Keys.SWIPE_RIGHT_ACTION] = action.name }
    }

    suspend fun setSwipeRightAppPackage(packageName: String?) {
        dataStore.edit { it.setOrRemove(Keys.SWIPE_RIGHT_APP_PACKAGE, packageName) }
    }

    suspend fun setAToZCategoryBarEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.A_TO_Z_CATEGORY_BAR_ENABLED] = enabled }
    }

    suspend fun setAdaptiveLayoutEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.ADAPTIVE_LAYOUT_ENABLED] = enabled }
    }

    suspend fun setLockHomeRotation(locked: Boolean) {
        dataStore.edit { it[Keys.LOCK_HOME_ROTATION] = locked }
    }

    /** Atomically applies all backup-controlled settings, keeping widgets and weather cache intact. */
    suspend fun applyBackupSettings(settings: UserSettings) {
        dataStore.edit { preferences ->
            preferences[Keys.ALLOW_HIDING_KEYBOARD] = settings.allowHidingKeyboard
            preferences[Keys.AUTO_LAUNCH_SINGLE_MATCH] = settings.autoLaunchSingleMatch
            preferences[Keys.CLEAR_SEARCH_ON_APP_LAUNCH] = settings.clearSearchOnAppLaunch
            preferences[Keys.HOME_BUTTON_ACTION] = settings.homeButtonAction.name
            preferences[Keys.HIDE_KEYBOARD_ON_ALL_APPS] = settings.hideKeyboardOnAllApps
            preferences[Keys.HIDE_KEYBOARD_ON_SCROLL] = settings.hideKeyboardOnScroll
            preferences[Keys.SWIPE_DOWN_NOTIFICATIONS_ENABLED] = settings.swipeDownNotificationsEnabled
            preferences[Keys.SWIPE_UP_DRAWER_ENABLED] = settings.swipeUpDrawerEnabled
            preferences[Keys.DOUBLE_TAP_LOCK_ENABLED] = settings.doubleTapLockEnabled
            preferences[Keys.ENTER_LAUNCHES_TOP_RESULT] = settings.enterLaunchesTopResult
            preferences[Keys.QUICK_ACTIONS_ENABLED] = settings.quickActionsEnabled
            preferences[Keys.HIDDEN_APPS_SECRET_PHRASE] = settings.hiddenAppsSecretPhrase
            preferences[Keys.HIDDEN_APPS_BIOMETRIC_ENABLED] = settings.hiddenAppsBiometricEnabled
            preferences[Keys.APP_THEME_MODE] = settings.appThemeMode.name
            preferences[Keys.COLOR_PALETTE] = settings.colorPalette.name
            preferences[Keys.AMOLED_BLACK] = settings.amoledBlack
            preferences[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
            preferences[Keys.ONBOARDING_COMPLETED] = settings.onboardingCompleted
            preferences[Keys.SUPPORT_CARD_COLLAPSED] = settings.supportCardCollapsed
            val existingFirstUse = preferences[Keys.FIRST_INSTALL_OR_USE_TS] ?: 0L
            val importedFirstUse = settings.firstInstallOrUseTimestampMs
            preferences[Keys.FIRST_INSTALL_OR_USE_TS] = when {
                importedFirstUse > 0L -> importedFirstUse
                existingFirstUse > 0L -> existingFirstUse
                else -> System.currentTimeMillis()
            }
            // Backups created before Milestone 8 have no support-reminder section and decode all
            // defaults; keep the current schedule/opt-out instead of resetting the user's choice.
            val importedReminderUntouched = importedFirstUse <= 0L &&
                settings.supportReminderStage == 0 &&
                settings.lastSupportReminderShownMs <= 0L &&
                !settings.supportReminderNeverShowAgain
            if (!importedReminderUntouched) {
                preferences[Keys.SUPPORT_REMINDER_STAGE] = settings.supportReminderStage.coerceIn(0, 2)
                preferences[Keys.LAST_SUPPORT_REMINDER_SHOWN_TS] =
                    settings.lastSupportReminderShownMs.coerceAtLeast(0L)
                preferences[Keys.SUPPORT_REMINDER_NEVER_SHOW_AGAIN] = settings.supportReminderNeverShowAgain
            }
            preferences[Keys.WEB_SEARCH_ENGINE] = settings.webSearchEngine.name
            preferences[Keys.CONTACTS_SEARCH_ENABLED] = settings.contactsSearchEnabled
            preferences[Keys.FILES_SEARCH_MODE] = settings.filesSearchMode.name
            preferences[Keys.FILES_FOLDER_URIS] = settings.filesFolderUris
            preferences[Keys.SHOW_AT_A_GLANCE] = settings.showAtAGlance
            preferences[Keys.NOW_PLAYING_ENABLED] = settings.nowPlayingEnabled
            preferences[Keys.HOME_TEXT_COLOR] = settings.homeTextColor.name
            preferences[Keys.AT_A_GLANCE_ALIGNMENT] = settings.atAGlanceAlignment.name
            preferences[Keys.CLOCK_FONT_WEIGHT] = settings.clockFontWeight.name
            preferences[Keys.AT_OZ_TOP_STRIP_MODE] = settings.aToZTopStripMode.name
            preferences[Keys.AT_OZ_RAIL_SIZE] = settings.aToZRailSize.name
            preferences[Keys.AT_OZ_RAIL_SIDE] = settings.aToZRailSide.name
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
            preferences[Keys.FAVORITES_ROW_COUNT] = settings.favoritesRowCount.coerceIn(
                UserSettings.MIN_FAVORITE_ROWS,
                UserSettings.MAX_FAVORITE_ROWS,
            )
            preferences[Keys.WIDGET_STACK_HEIGHT] = settings.widgetStackHeight.name
            preferences[Keys.WIDGET_STACK_PLACEMENT] = settings.widgetStackPlacement.name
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
            preferences[Keys.USAGE_REMINDERS_ENABLED] = settings.usageRemindersEnabled
            preferences[Keys.USAGE_REMINDER_PACKAGES] = settings.usageReminderPackages
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            preferences[Keys.SEARCH_APP_SHORTCUTS_ENABLED] = settings.searchAppShortcutsEnabled
            preferences[Keys.SEARCH_BANGS_ENABLED] = settings.searchBangsEnabled
            preferences[Keys.SEARCH_CALENDAR_EVENTS_ENABLED] = settings.searchCalendarEventsEnabled
            preferences[Keys.CURRENCY_CONVERSION_ENABLED] = settings.currencyConversionEnabled
            preferences[Keys.DIRECT_PHONE_AND_TIMER_ENABLED] = settings.directPhoneAndTimerEnabled
            preferences[Keys.QUICK_NOTES_ENABLED] = settings.quickNotesEnabled
            preferences[Keys.QUICK_NOTES_CARD_IN_PANEL] = settings.quickNotesCardInPanel
            preferences[Keys.NOTIFICATION_BADGES_ENABLED] = settings.notificationBadgesEnabled
            preferences[Keys.NOTIFICATION_BADGE_STYLE] = settings.notificationBadgeStyle.name
            preferences[Keys.MINDFUL_DELAY_ENABLED] = settings.mindfulDelayEnabled
            preferences[Keys.MINDFUL_DELAY_SECONDS] =
                if (settings.mindfulDelaySeconds in UserSettings.MINDFUL_DELAY_OPTIONS) {
                    settings.mindfulDelaySeconds
                } else {
                    UserSettings.DEFAULT_MINDFUL_DELAY_SECONDS
                }
            preferences[Keys.MINDFUL_DELAY_PACKAGES] = settings.mindfulDelayPackages
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
            preferences[Keys.ICON_SHAPE] = settings.iconShape.name
            preferences[Keys.TEXT_ONLY_MODE] = settings.textOnlyMode
            preferences[Keys.FROSTED_GLASS_ENABLED] = settings.frostedGlassEnabled
            preferences[Keys.SHOW_APP_STATUS_BADGES_ENABLED] = settings.showAppStatusBadgesEnabled
            preferences[Keys.FAVORITE_ICON_SWIPE_ENABLED] = settings.favoriteIconSwipeEnabled
            preferences[Keys.FAVORITE_SWIPE_ACTIONS_JSON] = encodeStringMap(settings.favoriteSwipeActions)
            preferences[Keys.SWIPE_LEFT_ACTION] = settings.swipeLeftAction.name
            preferences.setOrRemove(Keys.SWIPE_LEFT_APP_PACKAGE, settings.swipeLeftAppPackage)
            preferences[Keys.SWIPE_RIGHT_ACTION] = settings.swipeRightAction.name
            preferences.setOrRemove(Keys.SWIPE_RIGHT_APP_PACKAGE, settings.swipeRightAppPackage)
            preferences[Keys.A_TO_Z_CATEGORY_BAR_ENABLED] = settings.aToZCategoryBarEnabled
            preferences[Keys.ADAPTIVE_LAYOUT_ENABLED] = settings.adaptiveLayoutEnabled
            preferences[Keys.LOCK_HOME_ROTATION] = settings.lockHomeRotation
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
        homeButtonAction = enumOrDefault(
            this[Keys.HOME_BUTTON_ACTION],
            HomeButtonAction.RESET_AND_SHOW_KEYBOARD,
        ),
        hideKeyboardOnAllApps = this[Keys.HIDE_KEYBOARD_ON_ALL_APPS] ?: true,
        hideKeyboardOnScroll = this[Keys.HIDE_KEYBOARD_ON_SCROLL] ?: true,
        swipeDownNotificationsEnabled = this[Keys.SWIPE_DOWN_NOTIFICATIONS_ENABLED] ?: true,
        swipeUpDrawerEnabled = this[Keys.SWIPE_UP_DRAWER_ENABLED] ?: true,
        doubleTapLockEnabled = this[Keys.DOUBLE_TAP_LOCK_ENABLED] ?: false,
        enterLaunchesTopResult = this[Keys.ENTER_LAUNCHES_TOP_RESULT] ?: true,
        quickActionsEnabled = this[Keys.QUICK_ACTIONS_ENABLED] ?: true,
        hiddenAppsSecretPhrase = this[Keys.HIDDEN_APPS_SECRET_PHRASE]
            ?: UserSettings.DEFAULT_HIDDEN_APPS_SECRET_PHRASE,
        hiddenAppsBiometricEnabled = this[Keys.HIDDEN_APPS_BIOMETRIC_ENABLED] ?: false,
        webSearchEngine = enumOrDefault(this[Keys.WEB_SEARCH_ENGINE], WebSearchEngine.DUCKDUCKGO),
        contactsSearchEnabled = this[Keys.CONTACTS_SEARCH_ENABLED] ?: false,
        filesSearchMode = enumOrDefault(this[Keys.FILES_SEARCH_MODE], FilesSearchMode.OFF),
        filesFolderUris = this[Keys.FILES_FOLDER_URIS].orEmpty(),
        onboardingCompleted = this[Keys.ONBOARDING_COMPLETED] ?: false,
        supportCardCollapsed = this[Keys.SUPPORT_CARD_COLLAPSED] ?: false,
        firstInstallOrUseTimestampMs = this[Keys.FIRST_INSTALL_OR_USE_TS] ?: 0L,
        supportReminderStage = (this[Keys.SUPPORT_REMINDER_STAGE] ?: 0).coerceIn(0, 2),
        lastSupportReminderShownMs = this[Keys.LAST_SUPPORT_REMINDER_SHOWN_TS] ?: 0L,
        supportReminderNeverShowAgain = this[Keys.SUPPORT_REMINDER_NEVER_SHOW_AGAIN] ?: false,
        appThemeMode = enumOrDefault(this[Keys.APP_THEME_MODE], AppThemeMode.SYSTEM),
        colorPalette = enumOrDefault(this[Keys.COLOR_PALETTE], ColorPaletteOption.MATERIAL_YOU),
        amoledBlack = this[Keys.AMOLED_BLACK] ?: false,
        hapticsEnabled = this[Keys.HAPTICS_ENABLED] ?: true,
        showAtAGlance = this[Keys.SHOW_AT_A_GLANCE] ?: true,
        nowPlayingEnabled = this[Keys.NOW_PLAYING_ENABLED] ?: false,
        homeTextColor = enumOrDefault(this[Keys.HOME_TEXT_COLOR], HomeTextColor.AUTO),
        atAGlanceAlignment = enumOrDefault(this[Keys.AT_A_GLANCE_ALIGNMENT], AtAGlanceAlignment.START),
        clockFontWeight = enumOrDefault(this[Keys.CLOCK_FONT_WEIGHT], ClockFontWeightOption.REGULAR),
        aToZTopStripMode = enumOrDefault(this[Keys.AT_OZ_TOP_STRIP_MODE], AToZTopStripMode.RECENTLY_INSTALLED),
        aToZRailSize = enumOrDefault(this[Keys.AT_OZ_RAIL_SIZE], AToZRailSize.STANDARD),
        aToZRailSide = enumOrDefault(this[Keys.AT_OZ_RAIL_SIDE], AToZRailSide.RIGHT),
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
        favoritesRowCount = (this[Keys.FAVORITES_ROW_COUNT] ?: UserSettings.DEFAULT_FAVORITE_ROWS)
            .coerceIn(UserSettings.MIN_FAVORITE_ROWS, UserSettings.MAX_FAVORITE_ROWS),
        showFavoriteLabels = this[Keys.SHOW_FAVORITE_LABELS] ?: true,
        themedIconsEnabled = this[Keys.THEMED_ICONS_ENABLED] ?: false,
        iconPackPackage = this[Keys.ICON_PACK_PACKAGE]?.takeIf { it.isNotBlank() },
        widgets = decodeWidgets(),
        widgetStackHeight = enumOrDefault(this[Keys.WIDGET_STACK_HEIGHT], WidgetStackHeight.COMPACT),
        widgetStackPlacement = enumOrDefault(
            this[Keys.WIDGET_STACK_PLACEMENT],
            WidgetStackPlacement.BELOW_FAVORITES,
        ),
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
        usageRemindersEnabled = this[Keys.USAGE_REMINDERS_ENABLED] ?: true,
        usageReminderPackages = this[Keys.USAGE_REMINDER_PACKAGES]
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            .orEmpty(),
        searchAppShortcutsEnabled = this[Keys.SEARCH_APP_SHORTCUTS_ENABLED] ?: true,
        searchBangsEnabled = this[Keys.SEARCH_BANGS_ENABLED] ?: true,
        searchCalendarEventsEnabled = this[Keys.SEARCH_CALENDAR_EVENTS_ENABLED] ?: true,
        currencyConversionEnabled = this[Keys.CURRENCY_CONVERSION_ENABLED] ?: false,
        directPhoneAndTimerEnabled = this[Keys.DIRECT_PHONE_AND_TIMER_ENABLED] ?: true,
        quickNotesEnabled = this[Keys.QUICK_NOTES_ENABLED] ?: true,
        quickNotesCardInPanel = this[Keys.QUICK_NOTES_CARD_IN_PANEL] ?: true,
        notificationBadgesEnabled = this[Keys.NOTIFICATION_BADGES_ENABLED] ?: false,
        notificationBadgeStyle = enumOrDefault(
            this[Keys.NOTIFICATION_BADGE_STYLE],
            NotificationBadgeStyle.DOT,
        ),
        mindfulDelayEnabled = this[Keys.MINDFUL_DELAY_ENABLED] ?: true,
        mindfulDelaySeconds = (this[Keys.MINDFUL_DELAY_SECONDS] ?: UserSettings.DEFAULT_MINDFUL_DELAY_SECONDS)
            .takeIf { it in UserSettings.MINDFUL_DELAY_OPTIONS }
            ?: UserSettings.DEFAULT_MINDFUL_DELAY_SECONDS,
        mindfulDelayPackages = this[Keys.MINDFUL_DELAY_PACKAGES]
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            .orEmpty(),
        iconShape = enumOrDefault(this[Keys.ICON_SHAPE], IconShapeOption.SQUIRCLE),
        textOnlyMode = this[Keys.TEXT_ONLY_MODE] ?: false,
        frostedGlassEnabled = this[Keys.FROSTED_GLASS_ENABLED] ?: false,
        showAppStatusBadgesEnabled = this[Keys.SHOW_APP_STATUS_BADGES_ENABLED] ?: true,
        favoriteIconSwipeEnabled = this[Keys.FAVORITE_ICON_SWIPE_ENABLED] ?: true,
        favoriteSwipeActions = decodeStringMap(Keys.FAVORITE_SWIPE_ACTIONS_JSON),
        swipeLeftAction = enumOrDefault(this[Keys.SWIPE_LEFT_ACTION], HomeSwipeAction.NONE),
        swipeLeftAppPackage = this[Keys.SWIPE_LEFT_APP_PACKAGE]?.takeIf { it.isNotBlank() },
        swipeRightAction = enumOrDefault(this[Keys.SWIPE_RIGHT_ACTION], HomeSwipeAction.NONE),
        swipeRightAppPackage = this[Keys.SWIPE_RIGHT_APP_PACKAGE]?.takeIf { it.isNotBlank() },
        aToZCategoryBarEnabled = this[Keys.A_TO_Z_CATEGORY_BAR_ENABLED] ?: true,
        adaptiveLayoutEnabled = this[Keys.ADAPTIVE_LAYOUT_ENABLED] ?: true,
        lockHomeRotation = this[Keys.LOCK_HOME_ROTATION] ?: false,
    )

    private fun Preferences.decodeStringMap(key: Preferences.Key<String>): Map<String, String> {
        val raw = this[key] ?: return emptyMap()
        return runCatching {
            json.decodeFromString(MapSerializer(String.serializer(), String.serializer()), raw)
        }.getOrDefault(emptyMap())
    }

    private fun encodeStringMap(map: Map<String, String>): String =
        json.encodeToString(MapSerializer(String.serializer(), String.serializer()), map)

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
        val HIDE_KEYBOARD_ON_ALL_APPS = booleanPreferencesKey("hide_keyboard_on_all_apps")
        val HIDE_KEYBOARD_ON_SCROLL = booleanPreferencesKey("hide_keyboard_on_scroll")
        val SWIPE_DOWN_NOTIFICATIONS_ENABLED = booleanPreferencesKey("swipe_down_notifications_enabled")
        val SWIPE_UP_DRAWER_ENABLED = booleanPreferencesKey("swipe_up_drawer_enabled")
        val DOUBLE_TAP_LOCK_ENABLED = booleanPreferencesKey("double_tap_lock_enabled")
        val ENTER_LAUNCHES_TOP_RESULT = booleanPreferencesKey("enter_launches_top_result")
        val QUICK_ACTIONS_ENABLED = booleanPreferencesKey("quick_actions_enabled")
        val HIDDEN_APPS_SECRET_PHRASE = stringPreferencesKey("hidden_apps_secret_phrase")
        val HIDDEN_APPS_BIOMETRIC_ENABLED = booleanPreferencesKey("hidden_apps_biometric_enabled")
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SUPPORT_CARD_COLLAPSED = booleanPreferencesKey("support_card_collapsed")
        val FIRST_INSTALL_OR_USE_TS = longPreferencesKey("first_install_or_use_timestamp_ms")
        val SUPPORT_REMINDER_STAGE = intPreferencesKey("support_reminder_stage")
        val LAST_SUPPORT_REMINDER_SHOWN_TS = longPreferencesKey("last_support_reminder_shown_ms")
        val SUPPORT_REMINDER_NEVER_SHOW_AGAIN = booleanPreferencesKey("support_reminder_never_show_again")
        val NOW_PLAYING_ENABLED = booleanPreferencesKey("now_playing_enabled")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val WEB_SEARCH_ENGINE = stringPreferencesKey("web_search_engine")
        val CONTACTS_SEARCH_ENABLED = booleanPreferencesKey("contacts_search_enabled")
        val FILES_SEARCH_MODE = stringPreferencesKey("files_search_mode")
        val FILES_FOLDER_URIS = stringSetPreferencesKey("files_folder_uris")
        val SHOW_AT_A_GLANCE = booleanPreferencesKey("show_at_a_glance")
        val HOME_TEXT_COLOR = stringPreferencesKey("home_text_color")
        val AT_A_GLANCE_ALIGNMENT = stringPreferencesKey("at_a_glance_alignment")
        val CLOCK_FONT_WEIGHT = stringPreferencesKey("clock_font_weight")
        val AT_OZ_TOP_STRIP_MODE = stringPreferencesKey("a_to_z_top_strip_mode")
        val AT_OZ_RAIL_SIZE = stringPreferencesKey("a_to_z_rail_size")
        val AT_OZ_RAIL_SIDE = stringPreferencesKey("a_to_z_rail_side")
        val WALLPAPER_SCRIM_ALPHA = floatPreferencesKey("wallpaper_scrim_alpha")
        val FAVORITES_DISPLAY_MODE = stringPreferencesKey("favorites_display_mode")
        val FAVORITE_ICON_SIZE_DP = intPreferencesKey("favorite_icon_size_dp")
        val FAVORITE_COLUMNS = intPreferencesKey("favorite_columns")
        val FAVORITES_ROW_COUNT = intPreferencesKey("favorites_row_count")
        val SHOW_FAVORITE_LABELS = booleanPreferencesKey("show_favorite_labels")
        val THEMED_ICONS_ENABLED = booleanPreferencesKey("themed_icons_enabled")
        val WIDGETS_JSON = stringPreferencesKey("widgets_json")
        val WIDGET_STACK_HEIGHT = stringPreferencesKey("widget_stack_height")
        val WIDGET_STACK_PLACEMENT = stringPreferencesKey("widget_stack_placement")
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
        val USAGE_REMINDERS_ENABLED = booleanPreferencesKey("usage_reminders_enabled")
        val USAGE_REMINDER_PACKAGES = stringSetPreferencesKey("usage_reminder_packages")
        val SEARCH_APP_SHORTCUTS_ENABLED = booleanPreferencesKey("search_app_shortcuts_enabled")
        val SEARCH_BANGS_ENABLED = booleanPreferencesKey("search_bangs_enabled")
        val SEARCH_CALENDAR_EVENTS_ENABLED = booleanPreferencesKey("search_calendar_events_enabled")
        val CURRENCY_CONVERSION_ENABLED = booleanPreferencesKey("currency_conversion_enabled")
        val DIRECT_PHONE_AND_TIMER_ENABLED = booleanPreferencesKey("direct_phone_and_timer_enabled")
        val QUICK_NOTES_ENABLED = booleanPreferencesKey("quick_notes_enabled")
        val QUICK_NOTES_CARD_IN_PANEL = booleanPreferencesKey("quick_notes_card_in_panel")
        val NOTIFICATION_BADGES_ENABLED = booleanPreferencesKey("notification_badges_enabled")
        val NOTIFICATION_BADGE_STYLE = stringPreferencesKey("notification_badge_style")
        val MINDFUL_DELAY_ENABLED = booleanPreferencesKey("mindful_delay_enabled")
        val MINDFUL_DELAY_SECONDS = intPreferencesKey("mindful_delay_seconds")
        val MINDFUL_DELAY_PACKAGES = stringSetPreferencesKey("mindful_delay_packages")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val TEXT_ONLY_MODE = booleanPreferencesKey("text_only_mode")
        val FROSTED_GLASS_ENABLED = booleanPreferencesKey("frosted_glass_enabled")
        val SHOW_APP_STATUS_BADGES_ENABLED = booleanPreferencesKey("show_app_status_badges_enabled")
        val FAVORITE_ICON_SWIPE_ENABLED = booleanPreferencesKey("favorite_icon_swipe_enabled")
        val FAVORITE_SWIPE_ACTIONS_JSON = stringPreferencesKey("favorite_swipe_actions_json")
        val SWIPE_LEFT_ACTION = stringPreferencesKey("swipe_left_action")
        val SWIPE_LEFT_APP_PACKAGE = stringPreferencesKey("swipe_left_app_package")
        val SWIPE_RIGHT_ACTION = stringPreferencesKey("swipe_right_action")
        val SWIPE_RIGHT_APP_PACKAGE = stringPreferencesKey("swipe_right_app_package")
        val A_TO_Z_CATEGORY_BAR_ENABLED = booleanPreferencesKey("a_to_z_category_bar_enabled")
        val ADAPTIVE_LAYOUT_ENABLED = booleanPreferencesKey("adaptive_layout_enabled")
        val LOCK_HOME_ROTATION = booleanPreferencesKey("lock_home_rotation")
    }
}
