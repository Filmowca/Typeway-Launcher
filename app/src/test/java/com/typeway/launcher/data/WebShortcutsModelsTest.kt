package com.typeway.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebShortcutsModelsTest {

    @Test
    fun `normalizeUrl prepends https to bare domains and preserves valid http or https urls`() {
        assertEquals("https://youtube.com", WebShortcutUrlUtils.normalizeUrl("youtube.com"))
        assertEquals(
            "https://chat.openai.com/c/123?model=4",
            WebShortcutUrlUtils.normalizeUrl("  chat.openai.com/c/123?model=4  "),
        )
        assertEquals(
            "http://192.168.1.1:8080/admin",
            WebShortcutUrlUtils.normalizeUrl("http://192.168.1.1:8080/admin"),
        )
        assertEquals(
            "https://localhost:3000/app",
            WebShortcutUrlUtils.normalizeUrl("localhost:3000/app"),
        )
    }

    @Test
    fun `normalizeUrl rejects blank strings, unsafe schemes, and non-domain words`() {
        assertNull(WebShortcutUrlUtils.normalizeUrl(""))
        assertNull(WebShortcutUrlUtils.normalizeUrl("   "))
        assertNull(WebShortcutUrlUtils.normalizeUrl("javascript:alert(1)"))
        assertNull(WebShortcutUrlUtils.normalizeUrl("data:text/html,<h1>Hi</h1>"))
        assertNull(WebShortcutUrlUtils.normalizeUrl("file:///sdcard/Download/test.html"))
        assertNull(WebShortcutUrlUtils.normalizeUrl("intent://example.com#Intent;end"))
        assertNull(WebShortcutUrlUtils.normalizeUrl("justaword"))
        assertNull(WebShortcutUrlUtils.normalizeUrl("https://has space.com"))
    }

    @Test
    fun `extractDisplayHost and suggestLabel format clean readable titles`() {
        assertEquals(
            "allegro.pl",
            WebShortcutUrlUtils.extractDisplayHost("https://www.allegro.pl/oferta/123"),
        )
        assertEquals(
            "Allegro.pl",
            WebShortcutUrlUtils.suggestLabel("  ", "https://www.allegro.pl/oferta/123"),
        )
        assertEquals(
            "Moje Allegro",
            WebShortcutUrlUtils.suggestLabel(" Moje Allegro ", "https://www.allegro.pl"),
        )
    }

    @Test
    fun `component keys distinguish custom web shortcuts and profile-aware pinned shortcuts`() {
        val webKey = WebShortcutUrlUtils.webComponentKey("abc-123")
        assertEquals("web:abc-123", webKey)
        assertEquals("abc-123", WebShortcutUrlUtils.parseWebShortcutId(webKey))
        assertTrue(WebShortcutUrlUtils.isWebOrPinnedKey(webKey))

        val primaryPinned = WebShortcutUrlUtils.pinnedComponentKey("com.android.chrome", "webapp_1", 0L)
        assertEquals("pinned:com.android.chrome/webapp_1", primaryPinned)
        assertNull(WebShortcutUrlUtils.parseWebShortcutId(primaryPinned))
        assertTrue(WebShortcutUrlUtils.isWebOrPinnedKey(primaryPinned))

        val workPinned = WebShortcutUrlUtils.pinnedComponentKey("com.android.chrome", "webapp_1", 10L)
        assertEquals("pinned:com.android.chrome/webapp_1#user:10", workPinned)
        assertFalse(WebShortcutUrlUtils.isWebOrPinnedKey("com.android.chrome/com.google.android.apps.chrome.Main"))
    }

    @Test
    fun `codec round-trips web shortcuts and pinned shortcut records and survives corrupt json`() {
        val original = WebShortcutsData(
            webShortcuts = listOf(
                CustomWebShortcut(
                    id = "w1",
                    label = "YouTube",
                    url = "https://youtube.com",
                    browserPackage = "org.mozilla.firefox",
                    createdAtEpochMs = 1_700_000_000_000L,
                ),
            ),
            pinnedShortcuts = listOf(
                PinnedShortcutRecord(
                    packageName = "com.android.chrome",
                    shortcutId = "shortcut_42",
                    customLabel = "Bank",
                    userSerialNumber = 0L,
                    pinnedAtEpochMs = 1_700_000_005_000L,
                ),
            ),
        )
        val encoded = WebShortcutsCodec.encode(original)
        assertEquals(original, WebShortcutsCodec.decode(encoded))
        assertEquals(WebShortcutsData(), WebShortcutsCodec.decode(null))
        assertEquals(WebShortcutsData(), WebShortcutsCodec.decode("{invalid json"))
    }
}
