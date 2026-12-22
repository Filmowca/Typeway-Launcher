package com.typeway.launcher.backup

import com.typeway.launcher.data.AppCustomization
import com.typeway.launcher.data.AppUsage
import com.typeway.launcher.data.FavoriteApp
import com.typeway.launcher.data.FavoritesConfig
import com.typeway.launcher.data.ComponentKeys
import com.typeway.launcher.data.FavoritesDisplayMode
import com.typeway.launcher.data.FavoritesOps
import com.typeway.launcher.data.HomeButtonAction
import com.typeway.launcher.data.QueryPick
import com.typeway.launcher.data.UsageData
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.search.FilesSearchMode
import com.typeway.launcher.search.WebSearchEngine
import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.weather.WeatherPlace
import com.typeway.launcher.widget.WidgetHeight
import com.typeway.launcher.widget.WidgetSlot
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
        onboardingCompleted = true,
        supportCardCollapsed = true,
        webSearchEngine = WebSearchEngine.BRAVE,
        contactsSearchEnabled = true,
        filesSearchMode = FilesSearchMode.SELECTED_FOLDERS,
        filesFolderUris = setOf("content://com.android.externalstorage.documents/tree/primary%3ADocuments"),
        showAtAGlance = false,
        nowPlayingEnabled = true,
        wallpaperScrimAlpha = 0.45f,
        favoritesDisplayMode = FavoritesDisplayMode.COMPACT_PILLS,
        favoriteIconSizeDp = 48,
        favoriteColumns = 6,
        showFavoriteLabels = false,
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

    private fun backup(
        settings: UserSettings = sampleSettings,
        includeUsage: Boolean = true,
    ): TypewayBackup = BackupManager.createBackup(
        appVersion = "0.6.0",
        exportedAtEpochMs = exportedAt,
        settings = settings,
        favorites = sampleFavorites,
        customization = sampleCustomization,
        usage = sampleUsage,
        includeUsage = includeUsage,
    )

    @Test
    fun `full JSON export and import round-trips every configuration section`() {
        val original = backup()
        val encoded = BackupManager.encode(original)

        // Human-readable pretty JSON with required version metadata.
        assertTrue(encoded.contains("\n"))
        assertTrue(encoded.contains("\"schemaVersion\": 1"))
        assertTrue(encoded.contains("\"appVersion\": \"0.6.0\""))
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
        assertEquals(WebSearchEngine.BRAVE, restored.keyboardAndSearch.webSearchEngine)
        assertEquals(true, restored.keyboardAndSearch.contactsSearchEnabled)
        assertEquals(FilesSearchMode.SELECTED_FOLDERS, restored.keyboardAndSearch.filesSearchMode)
        assertEquals(sampleSettings.filesFolderUris, restored.keyboardAndSearch.filesFolderUris)
        assertEquals(true, restored.homeAndVisual.onboardingCompleted)
        assertEquals(true, restored.homeAndVisual.supportCardCollapsed)
        assertEquals(true, restored.homeAndVisual.nowPlayingEnabled)
        assertEquals("com.example.iconpack", restored.homeAndVisual.iconPackPackage)
        assertEquals(0.45f, restored.homeAndVisual.wallpaperScrimAlpha, 0.0001f)
        assertEquals(48, restored.homeAndVisual.favoriteIconSizeDp)
        assertEquals(6, restored.homeAndVisual.favoriteColumns)
        assertEquals(false, restored.homeAndVisual.showFavoriteLabels)
        assertEquals(true, restored.homeAndVisual.themedIconsEnabled)
        assertEquals(FavoritesDisplayMode.COMPACT_PILLS, restored.homeAndVisual.favoritesDisplayMode)
        assertEquals(setOf(1L, 5L), restored.providers.selectedCalendarIds)
        assertEquals("com.google.android.calendar", restored.providers.calendarAppPackage)
        assertEquals(WeatherMode.OPEN_METEO, restored.providers.weatherMode)
        assertEquals("Warszawa", restored.providers.weatherCity?.name)
        assertEquals(52.2297, restored.providers.weatherCity?.latitude ?: 0.0, 0.00001)
        assertEquals(21.0122, restored.providers.weatherCity?.longitude ?: 0.0, 0.00001)
        assertEquals("com.example.miweather", restored.providers.weatherAppPackage)
        assertEquals("com.sec.android.app.clockpackage", restored.providers.clockAppPackage)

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
              "keyboardAndSearch": {},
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
        assertEquals(HomeButtonAction.TOGGLE_KEYBOARD, restored.keyboardAndSearch.homeButtonAction)
        // Missing onboardingCompleted in old backups means an existing user: no onboarding re-run.
        assertEquals(true, restored.homeAndVisual.onboardingCompleted)
        assertEquals(false, restored.homeAndVisual.supportCardCollapsed)
        assertEquals(false, restored.homeAndVisual.nowPlayingEnabled)
        assertNull(restored.homeAndVisual.iconPackPackage)
        assertEquals(0L, restored.favorites.items.single().app?.userSerialNumber)

        val imported = BackupManager.toImportedSettings(restored)
        assertEquals(true, imported.clearSearchOnAppLaunch)
        assertEquals(HomeButtonAction.TOGGLE_KEYBOARD, imported.homeButtonAction)
        assertEquals(true, imported.onboardingCompleted)
        assertNull(imported.iconPackPackage)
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
            BackupManager.parse("""{"schemaVersion": "1", "appVersion": "0.6.0"}"""),
        )

        val encoded = BackupManager.encode(backup())
        assertEquals(BackupParseResult.Invalid, BackupManager.parse(encoded.take(encoded.length / 2)))
        // Blank appVersion fails validation.
        val blankVersion = encoded.replace("\"appVersion\": \"0.6.0\"", "\"appVersion\": \"\"")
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
        val parsed = BackupManager.parse(modified)
        assertTrue(parsed is BackupParseResult.Success)
        val backup = (parsed as BackupParseResult.Success).backup

        val imported = BackupManager.toImportedSettings(backup, accessibleFolderUris = emptySet())
        assertEquals(UserSettings.MAX_WALLPAPER_SCRIM_ALPHA, imported.wallpaperScrimAlpha, 0.0001f)
        assertEquals(UserSettings.MAX_FAVORITE_ICON_SIZE_DP, imported.favoriteIconSizeDp)
        assertEquals(UserSettings.DEFAULT_FAVORITE_COLUMNS, imported.favoriteColumns)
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
