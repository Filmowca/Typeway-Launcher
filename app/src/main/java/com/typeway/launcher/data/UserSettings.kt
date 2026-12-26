package com.typeway.launcher.data

import androidx.compose.runtime.Immutable
import com.typeway.launcher.search.FilesSearchMode
import com.typeway.launcher.search.WebSearchEngine
import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.weather.WeatherPlace
import com.typeway.launcher.widget.WidgetSlot
import com.typeway.launcher.widget.WidgetStackHeight
import com.typeway.launcher.widget.WidgetStackPlacement
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How pinned Favorites & Folders are rendered in the idle thumb zone. */
@Serializable
enum class FavoritesDisplayMode {
    ICONS_WITH_LABELS,
    COMPACT_PILLS,
}

/**
 * Action performed when pressing the system Home button while Typeway Home is already visible.
 * [RESET_AND_SHOW_KEYBOARD] serializes as the legacy "TOGGLE_KEYBOARD" name so older backups keep
 * decoding cleanly while the new default always clears search/overlays and raises the keyboard.
 */
@Serializable
enum class HomeButtonAction {
    @SerialName("TOGGLE_KEYBOARD")
    RESET_AND_SHOW_KEYBOARD,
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

/** Touch target width / letter size of the A–Z alphabet rail. */
@Serializable
enum class AToZRailSize {
    STANDARD,
    LARGE,
}

/** Which edge of the A–Z drawer hosts the alphabet rail. */
@Serializable
enum class AToZRailSide {
    RIGHT,
    LEFT,
}

/** Visual style of in-memory notification indicators on icons (opt-in via Notification Access). */
@Serializable
enum class NotificationBadgeStyle {
    DOT,
    COUNT,
}

/** Adaptive icon mask shape applied across Home Favorites, Search, Folders, and A–Z drawer. */
@Serializable
enum class IconShapeOption {
    SQUIRCLE,
    ROUNDED_SQUARE,
    CIRCLE,
    TEARDROP,
    HEXAGON,
}

/** Optional horizontal swipe gesture actions on the idle Home screen. */
@Serializable
enum class HomeSwipeAction {
    NONE,
    CAMERA,
    FLASHLIGHT,
    CALCULATOR,
    AZ_DRAWER,
    QUICK_NOTE,
    LAUNCH_APP,
}

/**
 * Persistent user settings stored in Preferences DataStore.
 *
 * Sensitive features default to safe/off states:
 * - calendar events are disabled until explicitly enabled with permission
 * - weather is OFF (zero network calls) until a source is chosen
 * - automatic location is off until chosen with permission
 */
@Immutable
data class UserSettings(
    // Keyboard & search
    val allowHidingKeyboard: Boolean = true,
    val autoLaunchSingleMatch: Boolean = false,
    val clearSearchOnAppLaunch: Boolean = true,
    val homeButtonAction: HomeButtonAction = HomeButtonAction.RESET_AND_SHOW_KEYBOARD,
    /** Retired preference kept for backup compatibility only; opening A–Z always hides the IME. */
    val hideKeyboardOnAllApps: Boolean = true,
    val hideKeyboardOnScroll: Boolean = true,
    val swipeDownNotificationsEnabled: Boolean = true,
    val swipeUpDrawerEnabled: Boolean = true,
    val doubleTapLockEnabled: Boolean = false,
    val enterLaunchesTopResult: Boolean = true,
    val quickActionsEnabled: Boolean = true,
    val hiddenAppsSecretPhrase: String = DEFAULT_HIDDEN_APPS_SECRET_PHRASE,
    val hiddenAppsBiometricEnabled: Boolean = false,
    val webSearchEngine: WebSearchEngine = WebSearchEngine.DUCKDUCKGO,
    val contactsSearchEnabled: Boolean = false,
    val filesSearchMode: FilesSearchMode = FilesSearchMode.OFF,
    val filesFolderUris: Set<String> = emptySet(),

    // First-run onboarding, support card & voluntary support reminder
    val onboardingCompleted: Boolean = false,
    val supportCardCollapsed: Boolean = false,
    val firstInstallOrUseTimestampMs: Long = 0L,
    val supportReminderStage: Int = 0,
    val lastSupportReminderShownMs: Long = 0L,
    val supportReminderNeverShowAgain: Boolean = false,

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
    val aToZRailSize: AToZRailSize = AToZRailSize.STANDARD,
    val aToZRailSide: AToZRailSide = AToZRailSide.RIGHT,
    val wallpaperScrimAlpha: Float = DEFAULT_WALLPAPER_SCRIM_ALPHA,
    val favoritesDisplayMode: FavoritesDisplayMode = FavoritesDisplayMode.ICONS_WITH_LABELS,
    val favoriteIconSizeDp: Int = DEFAULT_FAVORITE_ICON_SIZE_DP,
    val favoriteColumns: Int = DEFAULT_FAVORITE_COLUMNS,
    val favoritesRowCount: Int = DEFAULT_FAVORITE_ROWS,
    val showFavoriteLabels: Boolean = true,
    val themedIconsEnabled: Boolean = false,
    val iconPackPackage: String? = null,
    val widgets: List<WidgetSlot> = emptyList(),
    val widgetStackHeight: WidgetStackHeight = WidgetStackHeight.COMPACT,
    val widgetStackPlacement: WidgetStackPlacement = WidgetStackPlacement.BELOW_FAVORITES,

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

    // Opt-in app usage time reminders (5 / 15 / 30 / 60 min)
    val usageRemindersEnabled: Boolean = true,
    val usageReminderPackages: Set<String> = emptySet(),

    // Universal search upgrades (A1–A6)
    val searchAppShortcutsEnabled: Boolean = true,
    val searchBangsEnabled: Boolean = true,
    val searchCalendarEventsEnabled: Boolean = true,
    val currencyConversionEnabled: Boolean = false,
    val directPhoneAndTimerEnabled: Boolean = true,
    val quickNotesEnabled: Boolean = true,
    val quickNotesCardInPanel: Boolean = true,

    // Notification badges & mindful launch delay (B7–B8)
    val notificationBadgesEnabled: Boolean = false,
    val notificationBadgeStyle: NotificationBadgeStyle = NotificationBadgeStyle.DOT,
    val mindfulDelayEnabled: Boolean = true,
    val mindfulDelaySeconds: Int = DEFAULT_MINDFUL_DELAY_SECONDS,
    val mindfulDelayPackages: Set<String> = emptySet(),

    // Icon styling, glassmorphism & Android 15+ status indicators (C10, C12, D17)
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    val textOnlyMode: Boolean = false,
    val frostedGlassEnabled: Boolean = false,
    val showAppStatusBadgesEnabled: Boolean = true,

    // Gestures, A–Z categories, adaptive layout & Home rotation lock (D14–D16, D18)
    val favoriteIconSwipeEnabled: Boolean = true,
    val favoriteSwipeActions: Map<String, String> = emptyMap(),
    val swipeLeftAction: HomeSwipeAction = HomeSwipeAction.NONE,
    val swipeLeftAppPackage: String? = null,
    val swipeRightAction: HomeSwipeAction = HomeSwipeAction.NONE,
    val swipeRightAppPackage: String? = null,
    val aToZCategoryBarEnabled: Boolean = true,
    val adaptiveLayoutEnabled: Boolean = true,
    val lockHomeRotation: Boolean = false,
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
        const val DEFAULT_FAVORITE_ROWS = 1
        const val MIN_FAVORITE_ROWS = 1
        const val MAX_FAVORITE_ROWS = 2
        const val DEFAULT_MINDFUL_DELAY_SECONDS = 5
        val MINDFUL_DELAY_OPTIONS = listOf(3, 5, 10)
        const val DEFAULT_HIDDEN_APPS_SECRET_PHRASE = "#tajne"
    }
}
