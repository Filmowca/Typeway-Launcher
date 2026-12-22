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

/** Action performed when pressing the system Home button while Typeway Home is already visible. */
@Serializable
enum class HomeButtonAction {
    TOGGLE_KEYBOARD,
    OPEN_AZ_DRAWER,
    NOTHING,
}

/** Color palette choices: Material You dynamic colors, six pastel themes, or monochrome. */
@Serializable
enum class ColorPaletteOption {
    MATERIAL_YOU,
    SAGE,
    LAVENDER,
    PEACH,
    SKY,
    SAND,
    BLUSH,
    MONOCHROME,
}

@Serializable
enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class HomeTextColor {
    AUTO,
    LIGHT,
    DARK,
}

@Serializable
enum class AtAGlanceAlignment {
    START,
    CENTER,
}

@Serializable
enum class ClockFontWeightOption {
    LIGHT,
    REGULAR,
    MEDIUM,
    BOLD,
}

/** Which 4–5 app strip appears at the top of the A–Z drawer. */
@Serializable
enum class AToZTopStripMode {
    RECENTLY_INSTALLED,
    MOST_USED,
    OFF,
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
    val clearSearchOnAppLaunch: Boolean = true,
    val homeButtonAction: HomeButtonAction = HomeButtonAction.TOGGLE_KEYBOARD,
    val hideKeyboardOnAllApps: Boolean = true,
    val hideKeyboardOnScroll: Boolean = true,
    val enterLaunchesTopResult: Boolean = true,
    val quickActionsEnabled: Boolean = true,
    val hiddenAppsSecretPhrase: String = DEFAULT_HIDDEN_APPS_SECRET_PHRASE,
    val hiddenAppsBiometricEnabled: Boolean = false,
    val webSearchEngine: WebSearchEngine = WebSearchEngine.DUCKDUCKGO,
    val contactsSearchEnabled: Boolean = false,
    val filesSearchMode: FilesSearchMode = FilesSearchMode.OFF,
    val filesFolderUris: Set<String> = emptySet(),

    // First-run onboarding & support card
    val onboardingCompleted: Boolean = false,
    val supportCardCollapsed: Boolean = false,

    // Appearance & theme
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorPalette: ColorPaletteOption = ColorPaletteOption.MATERIAL_YOU,
    val amoledBlack: Boolean = false,
    val hapticsEnabled: Boolean = true,

    // Home screen & favorites
    val showAtAGlance: Boolean = true,
    val nowPlayingEnabled: Boolean = false,
    val homeTextColor: HomeTextColor = HomeTextColor.AUTO,
    val atAGlanceAlignment: AtAGlanceAlignment = AtAGlanceAlignment.START,
    val clockFontWeight: ClockFontWeightOption = ClockFontWeightOption.REGULAR,
    val aToZTopStripMode: AToZTopStripMode = AToZTopStripMode.RECENTLY_INSTALLED,
    val wallpaperScrimAlpha: Float = DEFAULT_WALLPAPER_SCRIM_ALPHA,
    val favoritesDisplayMode: FavoritesDisplayMode = FavoritesDisplayMode.ICONS_WITH_LABELS,
    val favoriteIconSizeDp: Int = DEFAULT_FAVORITE_ICON_SIZE_DP,
    val favoriteColumns: Int = DEFAULT_FAVORITE_COLUMNS,
    val showFavoriteLabels: Boolean = true,
    val themedIconsEnabled: Boolean = false,
    val iconPackPackage: String? = null,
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
        const val DEFAULT_HIDDEN_APPS_SECRET_PHRASE = "#tajne"
    }
}
