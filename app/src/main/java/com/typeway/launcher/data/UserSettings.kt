package com.typeway.launcher.data

import com.typeway.launcher.search.FilesSearchMode
import com.typeway.launcher.search.WebSearchEngine
import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.weather.WeatherPlace
import com.typeway.launcher.widget.WidgetSlot
import kotlinx.serialization.Serializable

/** How pinned Favorites & Folders are rendered in the idle thumb zone. */
@Serializable
enum class FavoritesDisplayMode {
    ICONS_WITH_LABELS,
    COMPACT_PILLS,
}

/**
 * Persistent user settings stored in Preferences DataStore.
 *
 * Sensitive features default to safe/off states:
 * - calendar events are disabled until explicitly enabled with permission
 * - weather is OFF (zero network calls) until a source is chosen
 * - automatic location is off until chosen with permission
 */
data class UserSettings(
    // Keyboard & search
    val allowHidingKeyboard: Boolean = true,
    val autoLaunchSingleMatch: Boolean = false,
    val webSearchEngine: WebSearchEngine = WebSearchEngine.DUCKDUCKGO,
    val contactsSearchEnabled: Boolean = false,
    val filesSearchMode: FilesSearchMode = FilesSearchMode.OFF,
    val filesFolderUris: Set<String> = emptySet(),

    // Home screen & favorites
    val showAtAGlance: Boolean = true,
    val wallpaperScrimAlpha: Float = DEFAULT_WALLPAPER_SCRIM_ALPHA,
    val favoritesDisplayMode: FavoritesDisplayMode = FavoritesDisplayMode.ICONS_WITH_LABELS,
    val favoriteIconSizeDp: Int = DEFAULT_FAVORITE_ICON_SIZE_DP,
    val favoriteColumns: Int = DEFAULT_FAVORITE_COLUMNS,
    val showFavoriteLabels: Boolean = true,
    val themedIconsEnabled: Boolean = false,
    val widgets: List<WidgetSlot> = emptyList(),

    // Calendar (opt-in)
    val calendarEnabled: Boolean = false,
    val calendarSelectionInitialized: Boolean = false,
    val selectedCalendarIds: Set<Long> = emptySet(),
    val calendarAppPackage: String? = null,

    // Weather (OFF by default)
    val weatherMode: WeatherMode = WeatherMode.OFF,
    val weatherUseCoarseLocation: Boolean = false,
    val weatherCity: WeatherPlace? = null,
    val weatherAppPackage: String? = null,

    // Clock
    val clockAppPackage: String? = null,
) {
    companion object {
        const val DEFAULT_WALLPAPER_SCRIM_ALPHA = 0.30f
        const val MIN_WALLPAPER_SCRIM_ALPHA = 0.0f
        const val MAX_WALLPAPER_SCRIM_ALPHA = 0.70f
        const val DEFAULT_FAVORITE_ICON_SIZE_DP = 40
        const val MIN_FAVORITE_ICON_SIZE_DP = 32
        const val MAX_FAVORITE_ICON_SIZE_DP = 56
        const val DEFAULT_FAVORITE_COLUMNS = 5
        const val MIN_FAVORITE_COLUMNS = 4
        const val MAX_FAVORITE_COLUMNS = 6
    }
}
