package com.typeway.launcher.backup

import com.typeway.launcher.data.AppCustomization
import com.typeway.launcher.data.AppUsage
import com.typeway.launcher.data.FavoriteApp
import com.typeway.launcher.data.FavoritesConfig
import com.typeway.launcher.data.AToZRailSide
import com.typeway.launcher.data.AToZRailSize
import com.typeway.launcher.data.AToZTopStripMode
import com.typeway.launcher.data.AppThemeMode
import com.typeway.launcher.data.AtAGlanceAlignment
import com.typeway.launcher.data.ClockFontWeightOption
import com.typeway.launcher.data.ColorPaletteOption
import com.typeway.launcher.data.ComponentKeys
import com.typeway.launcher.data.CustomWebShortcut
import com.typeway.launcher.data.FavoritesDisplayMode
import com.typeway.launcher.data.FavoritesOps
import com.typeway.launcher.data.HomeButtonAction
import com.typeway.launcher.data.HomeTextColor
import com.typeway.launcher.data.QueryPick
import com.typeway.launcher.data.UsageData
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.search.FilesSearchMode
import com.typeway.launcher.search.WebSearchEngine
import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.weather.WeatherPlace
import com.typeway.launcher.widget.WidgetHeight
import com.typeway.launcher.widget.WidgetSlot
import com.typeway.launcher.widget.WidgetStackHeight
import com.typeway.launcher.widget.WidgetStackPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupManagerTest {

    private val exportedAt = 1_800_000_000_000L

    private val sampleSettings = UserSettings(
        allowHidingKeyboard = false,
        autoLaunchSingleMatch = true,
        clearSearchOnAppLaunch = false,
        homeButtonAction = HomeButtonAction.OPEN_AZ_DRAWER,
        hideKeyboardOnAllApps = false,
        hideKeyboardOnScroll = false,
        swipeDownNotificationsEnabled = false,
        swipeUpDrawerEnabled = false,
        doubleTapLockEnabled = true,
        enterLaunchesTopResult = false,
        quickActionsEnabled = false,
        hiddenAppsSecretPhrase = "#sekret",
        hiddenAppsBiometricEnabled = true,
        onboardingCompleted = true,
        supportCardCollapsed = true,
        firstInstallOrUseTimestampMs = 1_700_000_000_000L,
        supportReminderStage = 2,
        lastSupportReminderShownMs = 1_750_000_000_000L,
        supportReminderNeverShowAgain = true,
        appThemeMode = AppThemeMode.DARK,
        colorPalette = ColorPaletteOption.LAVENDER,
        amoledBlack = true,
        hapticsEnabled = false,
        webSearchEngine = WebSearchEngine.BRAVE,
        contactsSearchEnabled = true,
        filesSearchMode = FilesSearchMode.SELECTED_FOLDERS,
        filesFolderUris = setOf("content://com.android.externalstorage.documents/tree/primary%3ADocuments"),
        showAtAGlance = false,
        nowPlayingEnabled = true,
        homeTextColor = HomeTextColor.DARK,
        atAGlanceAlignment = AtAGlanceAlignment.CENTER,
        clockFontWeight = ClockFontWeightOption.BOLD,
        aToZTopStripMode = AToZTopStripMode.MOST_USED,
        aToZRailSize = AToZRailSize.LARGE,
        aToZRailSide = AToZRailSide.LEFT,
        wallpaperScrimAlpha = 0.45f,
        favoritesDisplayMode = FavoritesDisplayMode.COMPACT_PILLS,
        favoriteIconSizeDp = 48,
        favoriteColumns = 6,
        favoritesRowCount = 2,
        showFavoriteLabels = false,
        widgetStackHeight = WidgetStackHeight.LARGE,
        widgetStackPlacement = WidgetStackPlacement.ABOVE_FAVORITES,
        themedIconsEnabled = true,
        iconPackPackage = "com.example.iconpack",
        widgets = listOf(WidgetSlot(appWidgetId = 77, height = WidgetHeight.TALL)),
        calendarEnabled = true,
        calendarSelectionInitialized = true,
        selectedCalendarIds = setOf(1L, 5L),
        calendarAppPackage = "com.google.android.calendar",
        weatherMode = WeatherMode.OPEN_METEO,
        weatherUseCoarseLocation = false,
        weatherCity = WeatherPlace(
            name = "Warszawa",
            latitude = 52.2297,
            longitude = 21.0122,
            country = "Polska",
            admin1 = "Mazowieckie",
        ),
        weatherAppPackage = "com.example.miweather",
        clockAppPackage = "com.sec.android.app.clockpackage",
        usageRemindersEnabled = false,
        usageReminderPackages = setOf("com.instagram.android", "com.google.android.youtube"),
    )

    private val sampleFavorites = FavoritesConfig()
        .let {
            FavoritesOps.pinApp(
                it,
                FavoriteApp("com.google.android.youtube/.Main", "com.google.android.youtube", ".Main"),
            )
        }
        .let {
            FavoritesOps.pinApp(
                it,
                FavoriteApp(
                    componentKey = ComponentKeys.forComponent("com.example.work/.Main", 10L),
                    packageName = "com.example.work",
                    className = ".Main",
                    userSerialNumber = 10L,
                ),
            )
        }
        .let {
            FavoritesOps.createFolder(
                it,
                "folder-1",
                "Codzienne",
                listOf("com.google.android.youtube/.Main", ComponentKeys.forComponent("com.example.work/.Main", 10L)),
            )
        }

    private val sampleCustomization = AppCustomization(
        aliases = mapOf(
            "app:bank" to listOf("bank", "przelew"),
            "app:park" to listOf("auto", "parkowanie"),
        ),
        hiddenKeys = setOf("app:bloat"),
    )

    private val sampleUsage = UsageData(
        usage = mapOf("app:a" to AppUsage(launchCount = 5, lastLaunchEpochMs = exportedAt - 10_000L)),
        recentPicks = listOf(QueryPick(query = "spo", componentKey = "app:a", epochMs = exportedAt - 5_000L)),
    )

    private val sampleWebShortcuts = listOf(
        CustomWebShortcut(
            id = "web-1",
            label = "ChatGPT",
            url = "https://chatgpt.com",
            browserPackage = "com.android.chrome",
            createdAtEpochMs = exportedAt - 20_000L,
        ),
    )

    private fun backup(
        settings: UserSettings = sampleSettings,
        includeUsage: Boolean = true,
    ): TypewayBackup = BackupManager.createBackup(
        appVersion = "1.0.0",
        exportedAtEpochMs = exportedAt,
        settings = settings,
        favorites = sampleFavorites,
        customization = sampleCustomization,
        usage = sampleUsage,
        includeUsage = includeUsage,
        webShortcuts = sampleWebShortcuts,
    )

    @Test
    fun `full JSON export and import round-trips every configuration section`() {
        val original = backup()
        val encoded = BackupManager.encode(original)

        // Human-readable pretty JSON with required version metadata.
        assertTrue(encoded.contains("\n"))
        assertTrue(encoded.contains("\"schemaVersion\": 1"))
        assertTrue(encoded.contains("\"appVersion\": \"1.0.0\""))
        assertTrue(encoded.contains("\"exportedAtEpochMs\": $exportedAt"))
        assertTrue(encoded.contains("\"usage\""))

        val parsed = BackupManager.parse(encoded)
        assertTrue(parsed is BackupParseResult.Success)
        val restored = (parsed as BackupParseResult.Success).backup
        assertEquals(original, restored)
        assertEquals(1, restored.schemaVersion)

        // Settings section values
        assertEquals(false, restored.keyboardAndSearch.allowHidingKeyboard)
        assertEquals(true, restored.keyboardAndSearch.autoLaunchSingleMatch)
        assertEquals(false, restored.keyboardAndSearch.clearSearchOnAppLaunch)
        assertEquals(HomeButtonAction.OPEN_AZ_DRAWER, restored.keyboardAndSearch.homeButtonAction)
        assertEquals(false, restored.keyboardAndSearch.hideKeyboardOnAllApps)
        assertEquals(false, restored.keyboardAndSearch.hideKeyboardOnScroll)
        assertEquals(false, restored.keyboardAndSearch.enterLaunchesTopResult)
        assertEquals(false, restored.keyboardAndSearch.quickActionsEnabled)
        assertEquals("#sekret", restored.keyboardAndSearch.hiddenAppsSecretPhrase)
        assertEquals(true, restored.keyboardAndSearch.hiddenAppsBiometricEnabled)
        assertEquals(WebSearchEngine.BRAVE, restored.keyboardAndSearch.webSearchEngine)
        assertEquals(true, restored.keyboardAndSearch.contactsSearchEnabled)
        assertEquals(FilesSearchMode.SELECTED_FOLDERS, restored.keyboardAndSearch.filesSearchMode)
        assertEquals(sampleSettings.filesFolderUris, restored.keyboardAndSearch.filesFolderUris)
        assertEquals(true, restored.homeAndVisual.onboardingCompleted)
        assertEquals(true, restored.homeAndVisual.supportCardCollapsed)
        assertEquals(AppThemeMode.DARK, restored.homeAndVisual.appThemeMode)
        assertEquals(ColorPaletteOption.LAVENDER, restored.homeAndVisual.colorPalette)
        assertEquals(true, restored.homeAndVisual.amoledBlack)
        assertEquals(false, restored.homeAndVisual.hapticsEnabled)
        assertEquals(HomeTextColor.DARK, restored.homeAndVisual.homeTextColor)
        assertEquals(AtAGlanceAlignment.CENTER, restored.homeAndVisual.atAGlanceAlignment)
        assertEquals(ClockFontWeightOption.BOLD, restored.homeAndVisual.clockFontWeight)
        assertEquals(AToZTopStripMode.MOST_USED, restored.homeAndVisual.aToZTopStripMode)
        assertEquals(AToZRailSize.LARGE, restored.homeAndVisual.aToZRailSize)
        assertEquals(AToZRailSide.LEFT, restored.homeAndVisual.aToZRailSide)
        assertEquals(false, restored.homeAndVisual.swipeDownNotificationsEnabled)
        assertEquals(false, restored.homeAndVisual.swipeUpDrawerEnabled)
        assertEquals(true, restored.homeAndVisual.doubleTapLockEnabled)
        assertEquals(true, restored.homeAndVisual.nowPlayingEnabled)
        assertEquals("com.example.iconpack", restored.homeAndVisual.iconPackPackage)
        assertEquals(0.45f, restored.homeAndVisual.wallpaperScrimAlpha, 0.0001f)
        assertEquals(48, restored.homeAndVisual.favoriteIconSizeDp)
        assertEquals(6, restored.homeAndVisual.favoriteColumns)
        assertEquals(2, restored.homeAndVisual.favoritesRowCount)
        assertEquals(false, restored.homeAndVisual.showFavoriteLabels)
        assertEquals(WidgetStackHeight.LARGE, restored.homeAndVisual.widgetStackHeight)
        assertEquals(WidgetStackPlacement.ABOVE_FAVORITES, restored.homeAndVisual.widgetStackPlacement)
        assertEquals(true, restored.homeAndVisual.themedIconsEnabled)
        assertEquals(FavoritesDisplayMode.COMPACT_PILLS, restored.homeAndVisual.favoritesDisplayMode)
        assertEquals(1_700_000_000_000L, restored.supportReminder.firstInstallOrUseTimestampMs)
        assertEquals(2, restored.supportReminder.supportReminderStage)
        assertEquals(1_750_000_000_000L, restored.supportReminder.lastSupportReminderShownMs)
        assertEquals(true, restored.supportReminder.supportReminderNeverShowAgain)
        assertEquals(setOf(1L, 5L), restored.providers.selectedCalendarIds)
        assertEquals("com.google.android.calendar", restored.providers.calendarAppPackage)
        assertEquals(WeatherMode.OPEN_METEO, restored.providers.weatherMode)
        assertEquals("Warszawa", restored.providers.weatherCity?.name)
        assertEquals(52.2297, restored.providers.weatherCity?.latitude ?: 0.0, 0.00001)
        assertEquals(21.0122, restored.providers.weatherCity?.longitude ?: 0.0, 0.00001)
        assertEquals("com.example.miweather", restored.providers.weatherAppPackage)
        assertEquals("com.sec.android.app.clockpackage", restored.providers.clockAppPackage)
        assertEquals(false, restored.providers.usageRemindersEnabled)
        assertEquals(
            setOf("com.instagram.android", "com.google.android.youtube"),
            restored.providers.usageReminderPackages,
        )
        assertEquals(sampleWebShortcuts, restored.webShortcuts)

        // Favorites (including a secondary-profile app with userSerialNumber), customization and usage preserved.
        assertEquals(sampleFavorites, restored.favorites)
        val workFavorite = restored.favorites.sortedItems[1].app
        assertEquals(10L, workFavorite?.userSerialNumber)
        assertEquals("com.example.work/.Main#user:10", workFavorite?.componentKey)
        assertEquals(sampleCustomization, restored.customization)
        assertEquals(sampleUsage, restored.usage)

        // Applying to settings imports all backup-controlled fields; device widgets are not imported.
        val importedSettings = BackupManager.toImportedSettings(restored)
        assertEquals(sampleSettings.copy(widgets = emptyList()), importedSettings)
        assertTrue(importedSettings.widgets.isEmpty())
    }

    @Test
    fun `usage statistics are optional and omitted when not requested`() {
        val withoutUsage = backup(includeUsage = false)
        assertNull(withoutUsage.usage)
        val parsed = BackupManager.parse(BackupManager.encode(withoutUsage))
        assertTrue(parsed is BackupParseResult.Success)
        assertNull((parsed as BackupParseResult.Success).backup.usage)

        val withUsage = backup(includeUsage = true)
        assertNotNull(withUsage.usage)
    }

    @Test
    fun `unknown keys are ignored for forward compatibility`() {
        val encoded = BackupManager.encode(backup())
        val withTopLevelExtra = encoded.replaceFirst(
            "{",
            "{\n  \"futureTopLevelField\": {\"nested\": [1, 2, 3]},",
        )
        val withNestedExtra = withTopLevelExtra.replace(
            "\"allowHidingKeyboard\"",
            "\"futureKeyboardOption\": \"ignored\",\n    \"allowHidingKeyboard\"",
        )

        val parsed = BackupManager.parse(withNestedExtra)
        assertTrue(parsed is BackupParseResult.Success)
        val restored = (parsed as BackupParseResult.Success).backup
        assertEquals(backup(), restored)
    }

    @Test
    fun `older backups without new fields decode with backward-compatible defaults`() {
        val legacyRaw = """
            {
              "schemaVersion": 1,
              "appVersion": "0.5.0",
              "exportedAtEpochMs": 123456789,
              "keyboardAndSearch": {
                "homeButtonAction": "TOGGLE_KEYBOARD"
              },
              "homeAndVisual": {},
              "favorites": {
                "schemaVersion": 1,
                "items": [
                  {
                    "id": "app:pkg/.Main",
                    "type": "APP",
                    "order": 0,
                    "app": {"componentKey": "pkg/.Main", "packageName": "pkg", "className": ".Main"}
                  }
                ]
              },
              "customization": {},
              "providers": {}
            }
        """.trimIndent()
        val parsed = BackupManager.parse(legacyRaw)
        assertTrue(parsed is BackupParseResult.Success)
        val restored = (parsed as BackupParseResult.Success).backup
        assertEquals(true, restored.keyboardAndSearch.clearSearchOnAppLaunch)
        assertEquals(HomeButtonAction.RESET_AND_SHOW_KEYBOARD, restored.keyboardAndSearch.homeButtonAction)
        assertEquals(true, restored.keyboardAndSearch.hideKeyboardOnAllApps)
        assertEquals(true, restored.keyboardAndSearch.hideKeyboardOnScroll)
        assertEquals(true, restored.keyboardAndSearch.enterLaunchesTopResult)
        assertEquals(true, restored.keyboardAndSearch.quickActionsEnabled)
        assertEquals("#tajne", restored.keyboardAndSearch.hiddenAppsSecretPhrase)
        assertEquals(false, restored.keyboardAndSearch.hiddenAppsBiometricEnabled)
        // Missing onboardingCompleted in old backups means an existing user: no onboarding re-run.
        assertEquals(true, restored.homeAndVisual.onboardingCompleted)
        assertEquals(false, restored.homeAndVisual.supportCardCollapsed)
        assertEquals(false, restored.homeAndVisual.nowPlayingEnabled)
        assertNull(restored.homeAndVisual.iconPackPackage)
        assertEquals(AppThemeMode.SYSTEM, restored.homeAndVisual.appThemeMode)
        assertEquals(ColorPaletteOption.MATERIAL_YOU, restored.homeAndVisual.colorPalette)
        assertEquals(false, restored.homeAndVisual.amoledBlack)
        assertEquals(true, restored.homeAndVisual.hapticsEnabled)
        assertEquals(HomeTextColor.AUTO, restored.homeAndVisual.homeTextColor)
        assertEquals(AtAGlanceAlignment.START, restored.homeAndVisual.atAGlanceAlignment)
        assertEquals(ClockFontWeightOption.REGULAR, restored.homeAndVisual.clockFontWeight)
        assertEquals(AToZTopStripMode.RECENTLY_INSTALLED, restored.homeAndVisual.aToZTopStripMode)
        assertEquals(AToZRailSize.STANDARD, restored.homeAndVisual.aToZRailSize)
        assertEquals(AToZRailSide.RIGHT, restored.homeAndVisual.aToZRailSide)
        assertEquals(true, restored.homeAndVisual.swipeDownNotificationsEnabled)
        assertEquals(true, restored.homeAndVisual.swipeUpDrawerEnabled)
        assertEquals(false, restored.homeAndVisual.doubleTapLockEnabled)
        assertEquals(1, restored.homeAndVisual.favoritesRowCount)
        assertEquals(WidgetStackHeight.COMPACT, restored.homeAndVisual.widgetStackHeight)
        assertEquals(WidgetStackPlacement.BELOW_FAVORITES, restored.homeAndVisual.widgetStackPlacement)
        assertEquals(0L, restored.supportReminder.firstInstallOrUseTimestampMs)
        assertEquals(0, restored.supportReminder.supportReminderStage)
        assertEquals(0L, restored.supportReminder.lastSupportReminderShownMs)
        assertEquals(false, restored.supportReminder.supportReminderNeverShowAgain)
        assertEquals(0L, restored.favorites.items.single().app?.userSerialNumber)

        val imported = BackupManager.toImportedSettings(restored)
        assertEquals(true, imported.clearSearchOnAppLaunch)
        assertEquals(HomeButtonAction.RESET_AND_SHOW_KEYBOARD, imported.homeButtonAction)
        assertEquals(AToZRailSize.STANDARD, imported.aToZRailSize)
        assertEquals(AToZRailSide.RIGHT, imported.aToZRailSide)
        assertEquals(1, imported.favoritesRowCount)
        assertEquals(WidgetStackHeight.COMPACT, imported.widgetStackHeight)
        assertEquals(WidgetStackPlacement.BELOW_FAVORITES, imported.widgetStackPlacement)
        assertEquals(0L, imported.firstInstallOrUseTimestampMs)
        assertEquals(0, imported.supportReminderStage)
        assertEquals(false, imported.supportReminderNeverShowAgain)
        assertEquals(true, imported.hideKeyboardOnAllApps)
        assertEquals(true, imported.swipeDownNotificationsEnabled)
        assertEquals(true, imported.swipeUpDrawerEnabled)
        assertEquals(false, imported.doubleTapLockEnabled)
        assertEquals("#tajne", imported.hiddenAppsSecretPhrase)
        assertEquals(AppThemeMode.SYSTEM, imported.appThemeMode)
        assertEquals(ColorPaletteOption.MATERIAL_YOU, imported.colorPalette)
        assertEquals(false, imported.amoledBlack)
        assertEquals(true, imported.hapticsEnabled)
        assertEquals(AtAGlanceAlignment.START, imported.atAGlanceAlignment)
        assertEquals(ClockFontWeightOption.REGULAR, imported.clockFontWeight)
        assertEquals(AToZTopStripMode.RECENTLY_INSTALLED, imported.aToZTopStripMode)
        assertEquals(true, imported.onboardingCompleted)
        assertNull(imported.iconPackPackage)
        assertEquals(true, imported.usageRemindersEnabled)
        assertTrue(imported.usageReminderPackages.isEmpty())
        assertTrue(restored.webShortcuts.isEmpty())
    }

    @Test
    fun `legacy backup preserves explicit retired hideKeyboardOnAllApps value`() {
        val legacyWithRetiredToggle = """
            {
              "schemaVersion": 1,
              "appVersion": "0.8.0",
              "exportedAtEpochMs": 123456789,
              "keyboardAndSearch": {
                "hideKeyboardOnAllApps": false
              },
              "homeAndVisual": {},
              "favorites": {},
              "customization": {},
              "providers": {}
            }
        """.trimIndent()
        val parsed = BackupManager.parse(legacyWithRetiredToggle)
        assertTrue(parsed is BackupParseResult.Success)
        val restored = (parsed as BackupParseResult.Success).backup
        assertEquals(false, restored.keyboardAndSearch.hideKeyboardOnAllApps)
        val imported = BackupManager.toImportedSettings(restored)
        assertEquals(false, imported.hideKeyboardOnAllApps)
        // New gesture settings still decode their safe defaults.
        assertEquals(true, imported.swipeDownNotificationsEnabled)
        assertEquals(true, imported.swipeUpDrawerEnabled)
        assertEquals(false, imported.doubleTapLockEnabled)
    }

    @Test
    fun `invalid JSON and structurally invalid backups are rejected`() {
        assertEquals(BackupParseResult.Invalid, BackupManager.parse(""))
        assertEquals(BackupParseResult.Invalid, BackupManager.parse("   "))
        assertEquals(BackupParseResult.Invalid, BackupManager.parse("{not valid json"))
        assertEquals(BackupParseResult.Invalid, BackupManager.parse("[]"))
        assertEquals(BackupParseResult.Invalid, BackupManager.parse("{}"))
        assertEquals(BackupParseResult.Invalid, BackupManager.parse("""{"schemaVersion": 1}"""))
        assertEquals(
            BackupParseResult.Invalid,
            BackupManager.parse("""{"schemaVersion": "1", "appVersion": "0.7.0"}"""),
        )

        val encoded = BackupManager.encode(backup())
        assertEquals(BackupParseResult.Invalid, BackupManager.parse(encoded.take(encoded.length / 2)))
        // Blank appVersion fails validation.
        val blankVersion = encoded.replace("\"appVersion\": \"1.0.0\"", "\"appVersion\": \"\"")
        assertEquals(BackupParseResult.Invalid, BackupManager.parse(blankVersion))
    }

    @Test
    fun `unsupported schema versions are rejected with the found version`() {
        val encoded = BackupManager.encode(backup())
        val future = encoded.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2")
        assertEquals(
            BackupParseResult.UnsupportedVersion(2),
            BackupManager.parse(future),
        )
        val old = encoded.replace("\"schemaVersion\": 1", "\"schemaVersion\": 0")
        assertEquals(
            BackupParseResult.UnsupportedVersion(0),
            BackupManager.parse(old),
        )
    }

    @Test
    fun `import clamps invalid numeric values and filters inaccessible SAF folders`() {
        val encoded = BackupManager.encode(backup())
        val modified = encoded
            .replace("\"wallpaperScrimAlpha\": 0.45", "\"wallpaperScrimAlpha\": 9.0")
            .replace("\"favoriteIconSizeDp\": 48", "\"favoriteIconSizeDp\": 999")
            .replace("\"favoriteColumns\": 6", "\"favoriteColumns\": 42")
            .replace("\"favoritesRowCount\": 2", "\"favoritesRowCount\": 99")
        val parsed = BackupManager.parse(modified)
        assertTrue(parsed is BackupParseResult.Success)
        val backup = (parsed as BackupParseResult.Success).backup

        val imported = BackupManager.toImportedSettings(backup, accessibleFolderUris = emptySet())
        assertEquals(UserSettings.MAX_WALLPAPER_SCRIM_ALPHA, imported.wallpaperScrimAlpha, 0.0001f)
        assertEquals(UserSettings.MAX_FAVORITE_ICON_SIZE_DP, imported.favoriteIconSizeDp)
        assertEquals(UserSettings.DEFAULT_FAVORITE_COLUMNS, imported.favoriteColumns)
        assertEquals(UserSettings.MAX_FAVORITE_ROWS, imported.favoritesRowCount)
        assertTrue(imported.filesFolderUris.isEmpty())
        assertEquals(FilesSearchMode.SELECTED_FOLDERS, imported.filesSearchMode)
    }

    @Test
    fun `blank folder URIs and package names are normalized on import`() {
        val backup = backup().let { original ->
            original.copy(
                keyboardAndSearch = original.keyboardAndSearch.copy(
                    filesFolderUris = setOf("content://tree/one", "", "  "),
                ),
                providers = original.providers.copy(
                    calendarAppPackage = "   ",
                    weatherAppPackage = "",
                    clockAppPackage = "  ",
                ),
            )
        }
        val imported = BackupManager.toImportedSettings(backup)
        assertNull(imported.calendarAppPackage)
        assertNull(imported.weatherAppPackage)
        assertNull(imported.clockAppPackage)
        // Empty strings are preserved only if accessible filter allows them; caller normally filters them out.
        assertTrue(imported.filesFolderUris.contains("content://tree/one"))
    }

    @Test
    fun `default backup filename uses ISO date`() {
        assertEquals(
            "typeway-backup-2026-12-22.json",
            BackupManager.defaultFileName(LocalDate.of(2026, 12, 22)),
        )
        assertFalse(BackupManager.defaultFileName(LocalDate.of(2026, 1, 2)).contains(" "))
    }
}
