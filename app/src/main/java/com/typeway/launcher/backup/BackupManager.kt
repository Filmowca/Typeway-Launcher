package com.typeway.launcher.backup

import com.typeway.launcher.data.AppCustomization
import com.typeway.launcher.data.AppThemeMode
import com.typeway.launcher.data.AtAGlanceAlignment
import com.typeway.launcher.data.AToZRailSide
import com.typeway.launcher.data.AToZRailSize
import com.typeway.launcher.data.AToZTopStripMode
import com.typeway.launcher.data.ClockFontWeightOption
import com.typeway.launcher.data.ColorPaletteOption
import com.typeway.launcher.data.CustomWebShortcut
import com.typeway.launcher.data.FavoritesConfig
import com.typeway.launcher.data.FavoritesDisplayMode
import com.typeway.launcher.data.HomeButtonAction
import com.typeway.launcher.data.HomeSwipeAction
import com.typeway.launcher.data.HomeTextColor
import com.typeway.launcher.data.IconShapeOption
import com.typeway.launcher.data.NotificationBadgeStyle
import com.typeway.launcher.data.QuickNote
import com.typeway.launcher.data.UsageData
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.search.CustomSearchBang
import com.typeway.launcher.search.FilesSearchMode
import com.typeway.launcher.search.WebSearchEngine
import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.weather.WeatherPlace
import com.typeway.launcher.widget.WidgetStackHeight
import com.typeway.launcher.widget.WidgetStackPlacement
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import java.time.LocalDate

const val BACKUP_SCHEMA_VERSION = 1
const val BACKUP_MIME_TYPE = "application/json"
const val BACKUP_FILE_PREFIX = "typeway-backup-"

/** Versioned, human-readable backup document (pretty-printed JSON). */
@Serializable
data class TypewayBackup(
    val schemaVersion: Int = BACKUP_SCHEMA_VERSION,
    val appVersion: String,
    val exportedAtEpochMs: Long,
    val keyboardAndSearch: BackupKeyboardAndSearch,
    val homeAndVisual: BackupHomeAndVisual,
    val favorites: FavoritesConfig,
    val customization: AppCustomization,
    val providers: BackupProviders,
    val usage: UsageData? = null,
    val supportReminder: BackupSupportReminder = BackupSupportReminder(),
    val webShortcuts: List<CustomWebShortcut> = emptyList(),
    val customBangs: List<CustomSearchBang> = emptyList(),
    val quickNotes: List<QuickNote> = emptyList(),
)

@Serializable
data class BackupKeyboardAndSearch(
    val allowHidingKeyboard: Boolean = true,
    val autoLaunchSingleMatch: Boolean = false,
    val clearSearchOnAppLaunch: Boolean = true,
    val homeButtonAction: HomeButtonAction = HomeButtonAction.RESET_AND_SHOW_KEYBOARD,
    val hideKeyboardOnAllApps: Boolean = true,
    val hideKeyboardOnScroll: Boolean = true,
    val enterLaunchesTopResult: Boolean = true,
    val quickActionsEnabled: Boolean = true,
    val hiddenAppsSecretPhrase: String = UserSettings.DEFAULT_HIDDEN_APPS_SECRET_PHRASE,
    val hiddenAppsBiometricEnabled: Boolean = false,
    val webSearchEngine: WebSearchEngine = WebSearchEngine.DUCKDUCKGO,
    val contactsSearchEnabled: Boolean = false,
    val filesSearchMode: FilesSearchMode = FilesSearchMode.OFF,
    val filesFolderUris: Set<String> = emptySet(),
    val searchAppShortcutsEnabled: Boolean = true,
    val searchBangsEnabled: Boolean = true,
    val searchCalendarEventsEnabled: Boolean = true,
    val currencyConversionEnabled: Boolean = false,
    val directPhoneAndTimerEnabled: Boolean = true,
    val quickNotesEnabled: Boolean = true,
    val quickNotesCardInPanel: Boolean = true,
)

@Serializable
data class BackupHomeAndVisual(
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val colorPalette: ColorPaletteOption = ColorPaletteOption.MATERIAL_YOU,
    val amoledBlack: Boolean = false,
    val showAtAGlance: Boolean = true,
    val nowPlayingEnabled: Boolean = false,
    val homeTextColor: HomeTextColor = HomeTextColor.AUTO,
    val atAGlanceAlignment: AtAGlanceAlignment = AtAGlanceAlignment.START,
    val clockFontWeight: ClockFontWeightOption = ClockFontWeightOption.REGULAR,
    val aToZTopStripMode: AToZTopStripMode = AToZTopStripMode.RECENTLY_INSTALLED,
    val aToZRailSize: AToZRailSize = AToZRailSize.STANDARD,
    val aToZRailSide: AToZRailSide = AToZRailSide.RIGHT,
    val swipeDownNotificationsEnabled: Boolean = true,
    val swipeUpDrawerEnabled: Boolean = true,
    val doubleTapLockEnabled: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val wallpaperScrimAlpha: Float = UserSettings.DEFAULT_WALLPAPER_SCRIM_ALPHA,
    val favoritesDisplayMode: FavoritesDisplayMode = FavoritesDisplayMode.ICONS_WITH_LABELS,
    val favoriteIconSizeDp: Int = UserSettings.DEFAULT_FAVORITE_ICON_SIZE_DP,
    val favoriteColumns: Int = UserSettings.DEFAULT_FAVORITE_COLUMNS,
    val favoritesRowCount: Int = UserSettings.DEFAULT_FAVORITE_ROWS,
    val showFavoriteLabels: Boolean = true,
    val widgetStackHeight: WidgetStackHeight = WidgetStackHeight.COMPACT,
    val widgetStackPlacement: WidgetStackPlacement = WidgetStackPlacement.BELOW_FAVORITES,
    val themedIconsEnabled: Boolean = false,
    val iconPackPackage: String? = null,
    // Defaults to true so restoring an older backup (missing field) doesn't re-trigger onboarding.
    val onboardingCompleted: Boolean = true,
    val supportCardCollapsed: Boolean = false,
    val notificationBadgesEnabled: Boolean = false,
    val notificationBadgeStyle: NotificationBadgeStyle = NotificationBadgeStyle.DOT,
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    val textOnlyMode: Boolean = false,
    val frostedGlassEnabled: Boolean = false,
    val showAppStatusBadgesEnabled: Boolean = true,
    val favoriteIconSwipeEnabled: Boolean = true,
    val favoriteSwipeActions: Map<String, String> = emptyMap(),
    val swipeLeftAction: HomeSwipeAction = HomeSwipeAction.NONE,
    val swipeLeftAppPackage: String? = null,
    val swipeRightAction: HomeSwipeAction = HomeSwipeAction.NONE,
    val swipeRightAppPackage: String? = null,
    val aToZCategoryBarEnabled: Boolean = true,
    val adaptiveLayoutEnabled: Boolean = true,
    val lockHomeRotation: Boolean = false,
)

@Serializable
data class BackupSupportReminder(
    val firstInstallOrUseTimestampMs: Long = 0L,
    val supportReminderStage: Int = 0,
    val lastSupportReminderShownMs: Long = 0L,
    val supportReminderNeverShowAgain: Boolean = false,
)

@Serializable
data class BackupProviders(
    val calendarEnabled: Boolean = false,
    val calendarSelectionInitialized: Boolean = false,
    val selectedCalendarIds: Set<Long> = emptySet(),
    val calendarAppPackage: String? = null,
    val weatherMode: WeatherMode = WeatherMode.OFF,
    val weatherUseCoarseLocation: Boolean = false,
    val weatherCity: WeatherPlace? = null,
    val weatherAppPackage: String? = null,
    val clockAppPackage: String? = null,
    val usageRemindersEnabled: Boolean = true,
    val usageReminderPackages: Set<String> = emptySet(),
    val mindfulDelayEnabled: Boolean = true,
    val mindfulDelaySeconds: Int = UserSettings.DEFAULT_MINDFUL_DELAY_SECONDS,
    val mindfulDelayPackages: Set<String> = emptySet(),
)

sealed interface BackupParseResult {
    data class Success(val backup: TypewayBackup) : BackupParseResult
    data object Invalid : BackupParseResult
    data class UnsupportedVersion(val foundVersion: Int) : BackupParseResult
}

enum class BackupError {
    INVALID,
    UNSUPPORTED_VERSION,
    READ,
    WRITE,
}

sealed interface BackupUiState {
    data object Idle : BackupUiState
    data object Working : BackupUiState
    data object Exported : BackupUiState
    data object Imported : BackupUiState
    data class Error(val error: BackupError) : BackupUiState
}

/**
 * Pure backup/restore logic. Android code only writes/reads the encoded string via the Storage
 * Access Framework; everything here is JVM unit-testable.
 */
object BackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun defaultFileName(today: LocalDate = LocalDate.now()): String =
        "$BACKUP_FILE_PREFIX$today.json"

    fun createBackup(
        appVersion: String,
        exportedAtEpochMs: Long,
        settings: UserSettings,
        favorites: FavoritesConfig,
        customization: AppCustomization,
        usage: UsageData?,
        includeUsage: Boolean,
        webShortcuts: List<CustomWebShortcut> = emptyList(),
        customBangs: List<CustomSearchBang> = emptyList(),
        quickNotes: List<QuickNote> = emptyList(),
    ): TypewayBackup = TypewayBackup(
        schemaVersion = BACKUP_SCHEMA_VERSION,
        appVersion = appVersion,
        exportedAtEpochMs = exportedAtEpochMs,
        keyboardAndSearch = BackupKeyboardAndSearch(
            allowHidingKeyboard = settings.allowHidingKeyboard,
            autoLaunchSingleMatch = settings.autoLaunchSingleMatch,
            clearSearchOnAppLaunch = settings.clearSearchOnAppLaunch,
            homeButtonAction = settings.homeButtonAction,
            hideKeyboardOnAllApps = settings.hideKeyboardOnAllApps,
            hideKeyboardOnScroll = settings.hideKeyboardOnScroll,
            enterLaunchesTopResult = settings.enterLaunchesTopResult,
            quickActionsEnabled = settings.quickActionsEnabled,
            hiddenAppsSecretPhrase = settings.hiddenAppsSecretPhrase,
            hiddenAppsBiometricEnabled = settings.hiddenAppsBiometricEnabled,
            webSearchEngine = settings.webSearchEngine,
            contactsSearchEnabled = settings.contactsSearchEnabled,
            filesSearchMode = settings.filesSearchMode,
            filesFolderUris = settings.filesFolderUris,
            searchAppShortcutsEnabled = settings.searchAppShortcutsEnabled,
            searchBangsEnabled = settings.searchBangsEnabled,
            searchCalendarEventsEnabled = settings.searchCalendarEventsEnabled,
            currencyConversionEnabled = settings.currencyConversionEnabled,
            directPhoneAndTimerEnabled = settings.directPhoneAndTimerEnabled,
            quickNotesEnabled = settings.quickNotesEnabled,
            quickNotesCardInPanel = settings.quickNotesCardInPanel,
        ),
        homeAndVisual = BackupHomeAndVisual(
            appThemeMode = settings.appThemeMode,
            colorPalette = settings.colorPalette,
            amoledBlack = settings.amoledBlack,
            showAtAGlance = settings.showAtAGlance,
            nowPlayingEnabled = settings.nowPlayingEnabled,
            homeTextColor = settings.homeTextColor,
            atAGlanceAlignment = settings.atAGlanceAlignment,
            clockFontWeight = settings.clockFontWeight,
            aToZTopStripMode = settings.aToZTopStripMode,
            aToZRailSize = settings.aToZRailSize,
            aToZRailSide = settings.aToZRailSide,
            swipeDownNotificationsEnabled = settings.swipeDownNotificationsEnabled,
            swipeUpDrawerEnabled = settings.swipeUpDrawerEnabled,
            doubleTapLockEnabled = settings.doubleTapLockEnabled,
            hapticsEnabled = settings.hapticsEnabled,
            wallpaperScrimAlpha = settings.wallpaperScrimAlpha,
            favoritesDisplayMode = settings.favoritesDisplayMode,
            favoriteIconSizeDp = settings.favoriteIconSizeDp,
            favoriteColumns = settings.favoriteColumns,
            favoritesRowCount = settings.favoritesRowCount,
            showFavoriteLabels = settings.showFavoriteLabels,
            widgetStackHeight = settings.widgetStackHeight,
            widgetStackPlacement = settings.widgetStackPlacement,
            themedIconsEnabled = settings.themedIconsEnabled,
            iconPackPackage = settings.iconPackPackage,
            onboardingCompleted = settings.onboardingCompleted,
            supportCardCollapsed = settings.supportCardCollapsed,
            notificationBadgesEnabled = settings.notificationBadgesEnabled,
            notificationBadgeStyle = settings.notificationBadgeStyle,
            iconShape = settings.iconShape,
            textOnlyMode = settings.textOnlyMode,
            frostedGlassEnabled = settings.frostedGlassEnabled,
            showAppStatusBadgesEnabled = settings.showAppStatusBadgesEnabled,
            favoriteIconSwipeEnabled = settings.favoriteIconSwipeEnabled,
            favoriteSwipeActions = settings.favoriteSwipeActions,
            swipeLeftAction = settings.swipeLeftAction,
            swipeLeftAppPackage = settings.swipeLeftAppPackage,
            swipeRightAction = settings.swipeRightAction,
            swipeRightAppPackage = settings.swipeRightAppPackage,
            aToZCategoryBarEnabled = settings.aToZCategoryBarEnabled,
            adaptiveLayoutEnabled = settings.adaptiveLayoutEnabled,
            lockHomeRotation = settings.lockHomeRotation,
        ),
        favorites = favorites,
        customization = customization,
        providers = BackupProviders(
            calendarEnabled = settings.calendarEnabled,
            calendarSelectionInitialized = settings.calendarSelectionInitialized,
            selectedCalendarIds = settings.selectedCalendarIds,
            calendarAppPackage = settings.calendarAppPackage,
            weatherMode = settings.weatherMode,
            weatherUseCoarseLocation = settings.weatherUseCoarseLocation,
            weatherCity = settings.weatherCity,
            weatherAppPackage = settings.weatherAppPackage,
            clockAppPackage = settings.clockAppPackage,
            usageRemindersEnabled = settings.usageRemindersEnabled,
            usageReminderPackages = settings.usageReminderPackages,
            mindfulDelayEnabled = settings.mindfulDelayEnabled,
            mindfulDelaySeconds = settings.mindfulDelaySeconds,
            mindfulDelayPackages = settings.mindfulDelayPackages,
        ),
        usage = if (includeUsage) usage else null,
        supportReminder = BackupSupportReminder(
            firstInstallOrUseTimestampMs = settings.firstInstallOrUseTimestampMs,
            supportReminderStage = settings.supportReminderStage,
            lastSupportReminderShownMs = settings.lastSupportReminderShownMs,
            supportReminderNeverShowAgain = settings.supportReminderNeverShowAgain,
        ),
        webShortcuts = webShortcuts,
        customBangs = customBangs,
        quickNotes = quickNotes,
    )

    fun encode(backup: TypewayBackup): String =
        json.encodeToString(TypewayBackup.serializer(), backup)

    /** Validates JSON structure and schemaVersion, ignoring unknown keys for forward compatibility. */
    fun parse(raw: String): BackupParseResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return BackupParseResult.Invalid

        val element = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
            ?: return BackupParseResult.Invalid
        val root = element as? JsonObject ?: return BackupParseResult.Invalid

        val versionElement = root["schemaVersion"] as? JsonPrimitive
            ?: return BackupParseResult.Invalid
        if (versionElement.isString) return BackupParseResult.Invalid
        val version = versionElement.intOrNull ?: return BackupParseResult.Invalid
        if (version != BACKUP_SCHEMA_VERSION) {
            return BackupParseResult.UnsupportedVersion(version)
        }

        val backup = runCatching {
            json.decodeFromJsonElement(TypewayBackup.serializer(), root)
        }.getOrNull() ?: return BackupParseResult.Invalid
        if (backup.appVersion.isBlank()) return BackupParseResult.Invalid
        return BackupParseResult.Success(backup)
    }

    /**
     * Converts backup sections into [UserSettings] for atomic persistence. Device-bound widget IDs
     * are not imported; [accessibleFolderUris] should only contain SAF folders whose persisted
     * read permission exists on the target device.
     */
    fun toImportedSettings(
        backup: TypewayBackup,
        accessibleFolderUris: Set<String> = backup.keyboardAndSearch.filesFolderUris,
    ): UserSettings {
        val search = backup.keyboardAndSearch
        val visual = backup.homeAndVisual
        val providers = backup.providers
        val reminder = backup.supportReminder
        return UserSettings(
            allowHidingKeyboard = search.allowHidingKeyboard,
            autoLaunchSingleMatch = search.autoLaunchSingleMatch,
            clearSearchOnAppLaunch = search.clearSearchOnAppLaunch,
            homeButtonAction = search.homeButtonAction,
            hideKeyboardOnAllApps = search.hideKeyboardOnAllApps,
            hideKeyboardOnScroll = search.hideKeyboardOnScroll,
            enterLaunchesTopResult = search.enterLaunchesTopResult,
            quickActionsEnabled = search.quickActionsEnabled,
            hiddenAppsSecretPhrase = search.hiddenAppsSecretPhrase,
            hiddenAppsBiometricEnabled = search.hiddenAppsBiometricEnabled,
            webSearchEngine = search.webSearchEngine,
            contactsSearchEnabled = search.contactsSearchEnabled,
            filesSearchMode = search.filesSearchMode,
            filesFolderUris = accessibleFolderUris,
            onboardingCompleted = visual.onboardingCompleted,
            supportCardCollapsed = visual.supportCardCollapsed,
            firstInstallOrUseTimestampMs = reminder.firstInstallOrUseTimestampMs.coerceAtLeast(0L),
            supportReminderStage = reminder.supportReminderStage.coerceIn(0, 2),
            lastSupportReminderShownMs = reminder.lastSupportReminderShownMs.coerceAtLeast(0L),
            supportReminderNeverShowAgain = reminder.supportReminderNeverShowAgain,
            appThemeMode = visual.appThemeMode,
            colorPalette = visual.colorPalette,
            amoledBlack = visual.amoledBlack,
            hapticsEnabled = visual.hapticsEnabled,
            showAtAGlance = visual.showAtAGlance,
            nowPlayingEnabled = visual.nowPlayingEnabled,
            homeTextColor = visual.homeTextColor,
            atAGlanceAlignment = visual.atAGlanceAlignment,
            clockFontWeight = visual.clockFontWeight,
            aToZTopStripMode = visual.aToZTopStripMode,
            aToZRailSize = visual.aToZRailSize,
            aToZRailSide = visual.aToZRailSide,
            swipeDownNotificationsEnabled = visual.swipeDownNotificationsEnabled,
            swipeUpDrawerEnabled = visual.swipeUpDrawerEnabled,
            doubleTapLockEnabled = visual.doubleTapLockEnabled,
            wallpaperScrimAlpha = visual.wallpaperScrimAlpha.coerceIn(
                UserSettings.MIN_WALLPAPER_SCRIM_ALPHA,
                UserSettings.MAX_WALLPAPER_SCRIM_ALPHA,
            ),
            favoritesDisplayMode = visual.favoritesDisplayMode,
            favoriteIconSizeDp = visual.favoriteIconSizeDp.coerceIn(
                UserSettings.MIN_FAVORITE_ICON_SIZE_DP,
                UserSettings.MAX_FAVORITE_ICON_SIZE_DP,
            ),
            favoriteColumns = visual.favoriteColumns.takeIf {
                it in UserSettings.MIN_FAVORITE_COLUMNS..UserSettings.MAX_FAVORITE_COLUMNS
            } ?: UserSettings.DEFAULT_FAVORITE_COLUMNS,
            favoritesRowCount = visual.favoritesRowCount.coerceIn(
                UserSettings.MIN_FAVORITE_ROWS,
                UserSettings.MAX_FAVORITE_ROWS,
            ),
            showFavoriteLabels = visual.showFavoriteLabels,
            widgetStackHeight = visual.widgetStackHeight,
            widgetStackPlacement = visual.widgetStackPlacement,
            themedIconsEnabled = visual.themedIconsEnabled,
            iconPackPackage = visual.iconPackPackage?.takeIf { it.isNotBlank() },
            widgets = emptyList(),
            calendarEnabled = providers.calendarEnabled,
            calendarSelectionInitialized = providers.calendarSelectionInitialized,
            selectedCalendarIds = providers.selectedCalendarIds,
            calendarAppPackage = providers.calendarAppPackage?.takeIf { it.isNotBlank() },
            weatherMode = providers.weatherMode,
            weatherUseCoarseLocation = providers.weatherUseCoarseLocation,
            weatherCity = providers.weatherCity,
            weatherAppPackage = providers.weatherAppPackage?.takeIf { it.isNotBlank() },
            clockAppPackage = providers.clockAppPackage?.takeIf { it.isNotBlank() },
            usageRemindersEnabled = providers.usageRemindersEnabled,
            usageReminderPackages = providers.usageReminderPackages
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet(),
            searchAppShortcutsEnabled = search.searchAppShortcutsEnabled,
            searchBangsEnabled = search.searchBangsEnabled,
            searchCalendarEventsEnabled = search.searchCalendarEventsEnabled,
            currencyConversionEnabled = search.currencyConversionEnabled,
            directPhoneAndTimerEnabled = search.directPhoneAndTimerEnabled,
            quickNotesEnabled = search.quickNotesEnabled,
            quickNotesCardInPanel = search.quickNotesCardInPanel,
            notificationBadgesEnabled = visual.notificationBadgesEnabled,
            notificationBadgeStyle = visual.notificationBadgeStyle,
            mindfulDelayEnabled = providers.mindfulDelayEnabled,
            mindfulDelaySeconds = providers.mindfulDelaySeconds
                .takeIf { it in UserSettings.MINDFUL_DELAY_OPTIONS }
                ?: UserSettings.DEFAULT_MINDFUL_DELAY_SECONDS,
            mindfulDelayPackages = providers.mindfulDelayPackages
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet(),
            iconShape = visual.iconShape,
            textOnlyMode = visual.textOnlyMode,
            frostedGlassEnabled = visual.frostedGlassEnabled,
            showAppStatusBadgesEnabled = visual.showAppStatusBadgesEnabled,
            favoriteIconSwipeEnabled = visual.favoriteIconSwipeEnabled,
            favoriteSwipeActions = visual.favoriteSwipeActions,
            swipeLeftAction = visual.swipeLeftAction,
            swipeLeftAppPackage = visual.swipeLeftAppPackage?.takeIf { it.isNotBlank() },
            swipeRightAction = visual.swipeRightAction,
            swipeRightAppPackage = visual.swipeRightAppPackage?.takeIf { it.isNotBlank() },
            aToZCategoryBarEnabled = visual.aToZCategoryBarEnabled,
            adaptiveLayoutEnabled = visual.adaptiveLayoutEnabled,
            lockHomeRotation = visual.lockHomeRotation,
        )
    }
}
