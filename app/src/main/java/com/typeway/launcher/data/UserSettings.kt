package com.typeway.launcher.data

import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.weather.WeatherPlace
import com.typeway.launcher.widget.WidgetSlot

/** How pinned Favorites & Folders are rendered in the idle thumb zone. */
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

    // Home screen & favorites
    val showAtAGlance: Boolean = true,
    val favoritesDisplayMode: FavoritesDisplayMode = FavoritesDisplayMode.ICONS_WITH_LABELS,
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
)
