package com.typeway.launcher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsNavigationTest {

    @Test
    fun `hub has seven categories split into personalization and system clusters`() {
        assertEquals(7, SettingsCategory.entries.size)
        assertEquals(
            listOf(
                SettingsCategory.APPEARANCE,
                SettingsCategory.HOME_AND_WIDGETS,
                SettingsCategory.SEARCH_AND_KEYBOARD,
                SettingsCategory.APP_LIST_AND_HIDDEN,
            ),
            SettingsNavigator.categoriesFor(SettingsCluster.PERSONALIZATION),
        )
        assertEquals(
            listOf(
                SettingsCategory.GESTURES_AND_PERMISSIONS,
                SettingsCategory.BACKUP_AND_UPDATES,
                SettingsCategory.ABOUT,
            ),
            SettingsNavigator.categoriesFor(SettingsCluster.SYSTEM),
        )
    }

    @Test
    fun `opening a category and navigating back returns to the hub`() {
        val hub = SettingsNavigationState()
        assertTrue(hub.isHub)
        assertNull(SettingsNavigator.back(null))

        val detail = hub.open(SettingsCategory.GESTURES_AND_PERMISSIONS)
        assertFalse(detail.isHub)
        assertEquals(SettingsCategory.GESTURES_AND_PERMISSIONS, detail.current)
        assertEquals(SettingsCategory.GESTURES_AND_PERMISSIONS, SettingsNavigator.open(null, SettingsCategory.GESTURES_AND_PERMISSIONS))

        val backAtHub = detail.back()
        assertTrue(backAtHub.isHub)
        assertNull(backAtHub.current)
        assertNull(SettingsNavigator.back(SettingsCategory.GESTURES_AND_PERMISSIONS))
    }

    @Test
    fun `deep links open the requested sub-screen directly`() {
        val linked = SettingsNavigator.stateForDeepLink(SettingsCategory.GESTURES_AND_PERMISSIONS)
        assertEquals(SettingsCategory.GESTURES_AND_PERMISSIONS, linked.current)
        assertFalse(linked.isHub)

        val updates = SettingsNavigator.stateForDeepLink(SettingsCategory.BACKUP_AND_UPDATES)
        assertEquals(SettingsCategory.BACKUP_AND_UPDATES, updates.current)

        val noLink = SettingsNavigator.stateForDeepLink(null)
        assertTrue(noLink.isHub)
    }

    @Test
    fun `appearance summary formats palette theme and amoled suffix`() {
        assertEquals(
            "Szałwia • Ciemny (AMOLED)",
            SettingsSummaryFormatter.appearance("Szałwia", "Ciemny", amoledBlack = true),
        )
        assertEquals(
            "Lavender • Light",
            SettingsSummaryFormatter.appearance("Lavender", "Light", amoledBlack = false),
        )
    }

    @Test
    fun `home layout summary joins favorites rows, panel height and placement`() {
        assertEquals(
            "1 rząd ulubionych • Kompaktowy stos",
            SettingsSummaryFormatter.homeLayout("1 rząd ulubionych", "Kompaktowy stos"),
        )
        assertEquals(
            "2 rows of favorites • Large stack",
            SettingsSummaryFormatter.homeLayout("2 rows of favorites", "Large stack"),
        )
        assertEquals(
            "2 rows of favorites • Large panel • Below Favorites",
            SettingsSummaryFormatter.homeLayout(
                "2 rows of favorites",
                "Large panel",
                "Below Favorites",
            ),
        )
        assertEquals(
            "1 rząd ulubionych • Kompaktowy panel • Nad ulubionymi",
            SettingsSummaryFormatter.homeLayout(
                "1 rząd ulubionych",
                "Kompaktowy panel",
                "Nad ulubionymi",
            ),
        )
    }

    @Test
    fun `summary join skips null and blank parts and trims labels`() {
        assertEquals("DuckDuckGo", SettingsSummaryFormatter.join("  DuckDuckGo ", null, "   "))
        assertEquals(
            "DuckDuckGo • Contacts & files",
            SettingsSummaryFormatter.searchAndKeyboard("DuckDuckGo", "Contacts & files"),
        )
        assertEquals(
            "Recently installed • Standard rail",
            SettingsSummaryFormatter.appList("Recently installed", "Standard rail"),
        )
        assertEquals(
            "Home: reset & keyboard • Gestures ON",
            SettingsSummaryFormatter.gestures("Home: reset & keyboard", "Gestures ON"),
        )
        assertEquals("Version 0.10.0", SettingsSummaryFormatter.backupAndUpdates("Version 0.10.0"))
        assertEquals(
            "Free for Personal Use — All Rights Reserved",
            SettingsSummaryFormatter.about("Free for Personal Use — All Rights Reserved"),
        )
    }
}
