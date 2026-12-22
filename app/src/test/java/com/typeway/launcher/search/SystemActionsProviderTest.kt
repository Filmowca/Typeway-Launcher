package com.typeway.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemActionsProviderTest {

    private fun top(query: String): SystemActionId? =
        SystemActionsProvider.match(query, limit = 4).firstOrNull()?.action

    @Test
    fun `polish flashlight keywords match with diacritics and fuzzy typos`() {
        assertEquals(SystemActionId.FLASHLIGHT, top("latarka"))
        assertTrue(SystemActionsProvider.match("latarka").first().exact)
        assertEquals(SystemActionId.FLASHLIGHT, top("latarki"))
        assertEquals(SystemActionId.FLASHLIGHT, top("latarkę"))
        assertEquals(SystemActionId.FLASHLIGHT, top("latrka"))
        assertEquals(SystemActionId.FLASHLIGHT, top("flashlight"))
        assertEquals(SystemActionId.FLASHLIGHT, top("torch"))
    }

    @Test
    fun `english and polish system settings shortcuts match`() {
        assertEquals(SystemActionId.WIFI, top("wifi"))
        assertEquals(SystemActionId.WIFI, top("wi-fi"))
        assertEquals(SystemActionId.WIFI, top("internet"))
        assertEquals(SystemActionId.BLUETOOTH, top("bluetooth"))
        assertEquals(SystemActionId.BLUETOOTH, top("bt"))
        assertEquals(SystemActionId.BATTERY, top("bateria"))
        assertEquals(SystemActionId.BATTERY, top("battery"))
        assertEquals(SystemActionId.BATTERY, top("energia"))
        assertEquals(SystemActionId.APPS, top("aplikacje"))
        assertEquals(SystemActionId.APPS, top("apps"))
        assertEquals(SystemActionId.SYSTEM_SETTINGS, top("ustawienia telefonu"))
        assertEquals(SystemActionId.SYSTEM_SETTINGS, top("system settings"))
        assertEquals(SystemActionId.DISPLAY, top("ekran"))
        assertEquals(SystemActionId.DISPLAY, top("display"))
        assertEquals(SystemActionId.DISPLAY, top("brightness"))
    }

    @Test
    fun `polish diacritics are folded for sound and display keywords`() {
        for (query in listOf("dźwięk", "dzwiek", "głośność", "glosnosc", "głosność", "volume", "sound")) {
            assertEquals("query=$query", SystemActionId.SOUND, top(query))
        }
        for (query in listOf("wyświetlacz", "wyswietlacz", "jasność", "jasnosc", "brightness")) {
            assertEquals("query=$query", SystemActionId.DISPLAY, top(query))
        }
    }

    @Test
    fun `exact match helper returns only exact keyword matches`() {
        assertEquals(SystemActionId.FLASHLIGHT, SystemActionsProvider.exactMatch("latarka"))
        assertEquals(SystemActionId.FLASHLIGHT, SystemActionsProvider.exactMatch("flashlight"))
        assertEquals(SystemActionId.WIFI, SystemActionsProvider.exactMatch("wi-fi"))
        assertEquals(SystemActionId.SOUND, SystemActionsProvider.exactMatch("dźwięk"))
        assertNull(SystemActionsProvider.exactMatch("latrka"))
        assertNull(SystemActionsProvider.exactMatch("zzzzzz"))
    }

    @Test
    fun `short blank and unrelated queries return no quick actions`() {
        assertTrue(SystemActionsProvider.match("").isEmpty())
        assertTrue(SystemActionsProvider.match("   ").isEmpty())
        assertTrue(SystemActionsProvider.match("a").isEmpty())
        assertTrue(SystemActionsProvider.match("xyzqwerty").isEmpty())
        assertTrue(SystemActionsProvider.match("latarka", limit = 0).isEmpty())
    }

    @Test
    fun `results respect limit and are deterministically ordered`() {
        val results = SystemActionsProvider.match("b", limit = 2)
        assertTrue(results.isEmpty()) // 1-char queries never match
        val full = SystemActionsProvider.match("apps", limit = 1)
        assertEquals(1, full.size)
        assertEquals(SystemActionId.APPS, full.first().action)
        assertEquals(full.map { it.action }, SystemActionsProvider.match("apps", limit = 1).map { it.action })
    }
}
