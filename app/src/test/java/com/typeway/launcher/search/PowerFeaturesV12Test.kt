package com.typeway.launcher.search

import com.typeway.launcher.backup.BackupManager
import com.typeway.launcher.backup.BackupParseResult
import com.typeway.launcher.calendar.UpcomingEvent
import com.typeway.launcher.data.AppCategory
import com.typeway.launcher.data.AppCategoryClassifier
import com.typeway.launcher.data.AppCustomization
import com.typeway.launcher.data.AppCustomizationOps
import com.typeway.launcher.data.AppShortcut
import com.typeway.launcher.data.FavoritesConfig
import com.typeway.launcher.data.HomeSwipeAction
import com.typeway.launcher.data.IconShapeOption
import com.typeway.launcher.data.NotificationBadgeStyle
import com.typeway.launcher.data.QuickNote
import com.typeway.launcher.data.QuickNotesData
import com.typeway.launcher.data.QuickNotesOps
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.ui.home.HomeStackPlanner
import com.typeway.launcher.ui.home.MindfulDelayPolicy
import com.typeway.launcher.ui.home.StackItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class PowerFeaturesV12Test {

    @Test
    fun `search bangs parse leading trailing and custom overrides`() {
        val yt = SearchBangParser.parse("!yt lo-fi beats")
        assertNotNull(yt)
        assertEquals("yt", yt!!.prefix)
        assertEquals("YouTube", yt.name)
        assertTrue(yt.url.startsWith("https://www.youtube.com/results?search_query="))
        assertTrue(yt.url.contains("lo-fi+beats"))

        val trailing = SearchBangParser.parse("kotlin coroutines !gh")
        assertNotNull(trailing)
        assertEquals("gh", trailing!!.prefix)
        assertEquals("kotlin coroutines", trailing.query)

        val custom = CustomSearchBang(
            id = "c1",
            prefix = "olx",
            name = "OLX",
            urlTemplate = "https://www.olx.pl/oferty/q-%s/",
        )
        val parsedCustom = SearchBangParser.parse("!olx rower", listOf(custom))
        assertNotNull(parsedCustom)
        assertTrue(parsedCustom!!.isCustom)
        assertEquals("https://www.olx.pl/oferty/q-rower/", parsedCustom.url)

        assertNull(SearchBangParser.parse("!unknown test"))
        assertNull(SearchBangParser.parse("!yt"))
    }

    @Test
    fun `direct command parser detects phone numbers timers and alarms without colliding with math`() {
        val phone = DirectCommandParser.parse("+48 600 123 456")
        assertTrue(phone is DirectCommand.PhoneNumber)
        assertEquals("+48600123456", (phone as DirectCommand.PhoneNumber).dialNumber)

        assertNull(DirectCommandParser.parse("2026-12-25"))
        assertNull(DirectCommandParser.parse("1200-500"))
        assertNull(DirectCommandParser.parse("15+25"))

        val timer = DirectCommandParser.parse("minutnik 1h 15 min pasta")
        assertTrue(timer is DirectCommand.SetTimer)
        assertEquals(4500, (timer as DirectCommand.SetTimer).durationSeconds)
        assertEquals("pasta", timer.label)

        val bareTimer = DirectCommandParser.parse("timer 10")
        assertTrue(bareTimer is DirectCommand.SetTimer)
        assertEquals(600, (bareTimer as DirectCommand.SetTimer).durationSeconds)

        val alarm = DirectCommandParser.parse("budzik 7:30 praca")
        assertTrue(alarm is DirectCommand.SetAlarm)
        assertEquals(7, (alarm as DirectCommand.SetAlarm).hour)
        assertEquals(30, alarm.minute)
        assertEquals("praca", alarm.label)
        assertNull(DirectCommandParser.parse("alarm 25:00"))
    }

    @Test
    fun `extended inline calculator converts digital volume area speed time kelvin timezone countdown and currency`() {
        assertEquals("1000 MB", InlineCalculator.evaluate("1 gb to mb")?.displayValue)
        assertEquals("2000 ml", InlineCalculator.evaluate("2 l na ml")?.displayValue)
        assertEquals("10000 m²", InlineCalculator.evaluate("1 ha to m2")?.displayValue)
        assertEquals("10 m/s", InlineCalculator.evaluate("36 kmh to ms")?.displayValue)
        assertEquals("120 min", InlineCalculator.evaluate("2 h to min")?.displayValue)
        assertEquals("273.15 K", InlineCalculator.evaluate("0 c to k")?.displayValue)

        val fixedNow = ZonedDateTime.of(2026, 12, 25, 12, 0, 0, 0, ZoneId.of("Europe/Warsaw"))
        val tokyo = InlineCalculator.evaluate("czas tokio", nowZoned = fixedNow)
        assertNotNull(tokyo)
        assertTrue(tokyo!!.displayValue.startsWith("20:00"))

        val countdown = InlineCalculator.evaluate("dni do 2027-01-01", nowZoned = fixedNow)
        assertNotNull(countdown)
        assertEquals("7 dni (2027-01-01)", countdown!!.displayValue)

        val snapshot = CurrencyRatesParser.parseFrankfurterJson(
            """{"base":"EUR","rates":{"PLN":4.30,"USD":1.08}}""",
            fetchedAtEpochMs = 1000L,
        )
        assertNotNull(snapshot)
        val eurToPln = InlineCalculator.evaluate("50€ na zł", currencyRates = snapshot)
        assertEquals("215 PLN", eurToPln?.displayValue)
        val noConnector = InlineCalculator.evaluate("108 usd eur", currencyRates = snapshot)
        assertEquals("100 EUR", noConnector?.displayValue)
        val usdToEur = InlineCalculator.evaluate("108 usd to eur", currencyRates = snapshot)
        assertEquals("100 EUR", usdToEur?.displayValue)
        // Without rates snapshot, currency conversion returns null (zero network default).
        assertNull(InlineCalculator.evaluate("100 usd to pln", currencyRates = null))
    }

    @Test
    fun `quick notes parse add search and remove cleanly without colliding with phones`() {
        assertEquals("kupić mleko", QuickNotesOps.parseCreateCommand("+ kupić mleko"))
        assertEquals("kupić mleko", QuickNotesOps.parseCreateCommand("+kupić mleko"))
        assertNull(QuickNotesOps.parseCreateCommand("+48 600 123 456"))
        assertNull(QuickNotesOps.parseCreateCommand("+5"))
        assertNull(QuickNotesOps.parseCreateCommand("+   "))

        var data = QuickNotesData()
        data = QuickNotesOps.addNote(data, "Kupić mleko i chleb", nowMs = 100L, id = "n1")
        data = QuickNotesOps.addNote(data, "Spotkanie o 15:00", nowMs = 200L, id = "n2")
        val matches = QuickNotesOps.search(data.notes, "mleko")
        assertEquals(listOf("n1"), matches.map { it.id })
        val allNotes = QuickNotesOps.search(data.notes, "notatki")
        assertEquals(listOf("n2", "n1"), allNotes.map { it.id })

        val stack = HomeStackPlanner.plan(
            nowPlaying = null,
            nowPlayingEnabled = false,
            widgetSlots = emptyList(),
            quickNotes = data.notes,
            showQuickNotesCard = true,
        )
        assertEquals(1, stack.size)
        assertTrue(stack.first() is StackItem.QuickNotes)

        data = QuickNotesOps.removeNote(data, "n1")
        assertEquals(1, data.notes.size)
    }

    @Test
    fun `shortcuts calendar search expanded quick actions mindful delay categories and customization work`() {
        val shortcut = SearchableAppShortcut(
            key = "app1::new_note",
            appId = "app1",
            appLabel = "Keep",
            shortcut = AppShortcut("new_note", "com.google.android.keep", "New note"),
        )
        assertEquals(1, ShortcutSearchLogic.match(listOf(shortcut), "note").size)

        val event = UpcomingEvent(
            eventId = 1L,
            calendarId = 1L,
            title = "Dentysta Kraków",
            beginMillis = 1_000_000L,
            endMillis = 2_000_000L,
            allDay = false,
            location = "Rynek",
        )
        assertEquals(1, CalendarSearchLogic.match(listOf(event), "dentysta").size)
        assertEquals(1, CalendarSearchLogic.match(listOf(event), "rynek").size)

        assertEquals(SystemActionId.NFC, SystemActionsProvider.exactMatch("nfc"))
        assertEquals(SystemActionId.HOTSPOT, SystemActionsProvider.exactMatch("hotspot"))
        assertEquals(SystemActionId.LOCATION, SystemActionsProvider.exactMatch("gps"))
        assertEquals(SystemActionId.DARK_MODE, SystemActionsProvider.exactMatch("tryb ciemny"))

        assertTrue(MindfulDelayPolicy.shouldIntercept(true, setOf("com.instagram.android"), "com.instagram.android"))
        assertFalse(MindfulDelayPolicy.shouldIntercept(false, setOf("com.instagram.android"), "com.instagram.android"))

        assertEquals(AppCategory.COMMUNICATION, AppCategoryClassifier.classify(-1, false, "com.whatsapp"))
        assertEquals(AppCategory.GAMES, AppCategoryClassifier.classify(AppCategoryClassifier.CATEGORY_GAME, false, "com.example.x"))
        assertEquals(AppCategory.SHORTCUTS, AppCategoryClassifier.classify(-1, true, "com.android.chrome"))

        var custom = AppCustomization()
        custom = AppCustomizationOps.setCustomLabel(custom, "pkg/.Main", "Poczta")
        custom = AppCustomizationOps.setCustomIcon(custom, "pkg/.Main", "com.pack", "ic_mail")
        assertEquals("Poczta", AppCustomizationOps.customLabelFor(custom, "pkg/.Main"))
        assertEquals("com.pack" to "ic_mail", AppCustomizationOps.customIconFor(custom, "pkg/.Main"))
    }

    @Test
    fun `backup manager round trips all v120 settings notes bangs and customization`() {
        val settings = UserSettings(
            searchAppShortcutsEnabled = false,
            searchBangsEnabled = false,
            searchCalendarEventsEnabled = false,
            currencyConversionEnabled = true,
            directPhoneAndTimerEnabled = false,
            quickNotesEnabled = false,
            quickNotesCardInPanel = false,
            notificationBadgesEnabled = true,
            notificationBadgeStyle = NotificationBadgeStyle.COUNT,
            mindfulDelayEnabled = true,
            mindfulDelaySeconds = 10,
            mindfulDelayPackages = setOf("com.instagram.android"),
            iconShape = IconShapeOption.HEXAGON,
            textOnlyMode = true,
            frostedGlassEnabled = true,
            showAppStatusBadgesEnabled = false,
            favoriteIconSwipeEnabled = false,
            favoriteSwipeActions = mapOf("fav_1" to "com.camera/.Main"),
            swipeLeftAction = HomeSwipeAction.CAMERA,
            swipeRightAction = HomeSwipeAction.LAUNCH_APP,
            swipeRightAppPackage = "com.spotify.music",
            aToZCategoryBarEnabled = false,
            adaptiveLayoutEnabled = false,
            lockHomeRotation = true,
        )
        val bangs = listOf(CustomSearchBang("b1", "olx", "OLX", "https://olx.pl/%s"))
        val notes = listOf(QuickNote("n1", "Test note", 1234L))
        val custom = AppCustomization(
            customLabels = mapOf("k1" to "Renamed"),
            customIcons = mapOf("k1" to "pack/icon"),
        )

        val backup = BackupManager.createBackup(
            appVersion = "1.2.0",
            exportedAtEpochMs = 999L,
            settings = settings,
            favorites = FavoritesConfig(),
            customization = custom,
            usage = null,
            includeUsage = false,
            customBangs = bangs,
            quickNotes = notes,
        )
        val encoded = BackupManager.encode(backup)
        val parsed = BackupManager.parse(encoded)
        assertTrue(parsed is BackupParseResult.Success)
        val restored = (parsed as BackupParseResult.Success).backup
        val restoredSettings = BackupManager.toImportedSettings(restored)

        assertEquals(settings.currencyConversionEnabled, restoredSettings.currencyConversionEnabled)
        assertEquals(settings.notificationBadgesEnabled, restoredSettings.notificationBadgesEnabled)
        assertEquals(settings.notificationBadgeStyle, restoredSettings.notificationBadgeStyle)
        assertEquals(settings.mindfulDelaySeconds, restoredSettings.mindfulDelaySeconds)
        assertEquals(settings.mindfulDelayPackages, restoredSettings.mindfulDelayPackages)
        assertEquals(settings.iconShape, restoredSettings.iconShape)
        assertEquals(settings.textOnlyMode, restoredSettings.textOnlyMode)
        assertEquals(settings.frostedGlassEnabled, restoredSettings.frostedGlassEnabled)
        assertEquals(settings.favoriteSwipeActions, restoredSettings.favoriteSwipeActions)
        assertEquals(settings.swipeLeftAction, restoredSettings.swipeLeftAction)
        assertEquals(settings.swipeRightAppPackage, restoredSettings.swipeRightAppPackage)
        assertEquals(settings.lockHomeRotation, restoredSettings.lockHomeRotation)
        assertEquals(bangs, restored.customBangs)
        assertEquals(notes, restored.quickNotes)
        assertEquals(custom.customLabels, restored.customization.customLabels)
        assertEquals(custom.customIcons, restored.customization.customIcons)
    }
}
