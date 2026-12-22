package com.typeway.launcher.iconpack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IconPackParserTest {

    @Test
    fun `parses component entries and expands leading-dot class names`() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <item component="ComponentInfo{com.example.app/com.example.app.MainActivity}" drawable="app_icon" />
                <item component="ComponentInfo{com.example.two/.Main}" drawable="two_icon" />
                <item component="ComponentInfo{com.example.three/com.example.three.ui.Home}" drawable="three_icon" />
            </resources>
        """.trimIndent()
        val filter = IconPackParser.parse(xml)

        assertEquals("app_icon", filter.findDrawable("com.example.app", "com.example.app.MainActivity"))
        assertEquals("two_icon", filter.findDrawable("com.example.two", "com.example.two.Main"))
        assertEquals("two_icon", filter.findDrawable("com.example.two", ".Main"))
        assertEquals("three_icon", filter.findDrawable("com.example.three", "com.example.three.ui.Home"))
        assertEquals(3, filter.components.size)
        // Component entries also provide an implicit package fallback for unlisted activities.
        assertEquals("app_icon", filter.findDrawable("com.example.app", "com.example.app.OtherActivity"))
    }

    @Test
    fun `package fallback entries work and explicit package entries win`() {
        val xml = """
            <resources>
                <item component="Package{com.example.bank}" drawable="bank_pkg" />
                <item component="ComponentInfo{com.example.bank/com.example.bank.Main}" drawable="bank_main" />
                <item component="ComponentInfo{com.example.maps}" drawable="maps_pkg" />
                <item component="com.example.notes" drawable="notes_pkg" />
                <item component="Package{com.example.pkgonly}" drawable="pkg_only" />
            </resources>
        """.trimIndent()
        val filter = IconPackParser.parse(xml)

        assertEquals("bank_main", filter.findDrawable("com.example.bank", "com.example.bank.Main"))
        // Explicit Package entry wins over the implicit component-derived package fallback.
        assertEquals("bank_pkg", filter.findDrawable("com.example.bank", "com.example.bank.Other"))
        assertEquals("maps_pkg", filter.findDrawable("com.example.maps", "com.example.maps.AnyActivity"))
        assertEquals("notes_pkg", filter.findDrawable("com.example.notes", "whatever.Cls"))
        assertEquals("pkg_only", filter.findDrawable("com.example.pkgonly", "x.Y"))
        assertNull(filter.findDrawable("com.example.unknown", "com.example.unknown.Main"))
        assertNull(filter.findDrawable("", "x.Y"))
    }

    @Test
    fun `malformed and incomplete entries are ignored safely`() {
        val xml = """
            <resources>
                <item component="ComponentInfo{}" drawable="bad1" />
                <item component="ComponentInfo{/}" drawable="bad2" />
                <item component="ComponentInfo{com.example..broken/com.example..broken.Main}" drawable="bad3" />
                <item component="ComponentInfo{com.example.nodrawable}" />
                <item drawable="no_component" />
                <item component="ComponentInfo{com.example.bad/..}" drawable="bad4" />
                <item component="ComponentInfo{com.example.good/com.example.good.Main}" drawable="good_icon" />
                <item component="ComponentInfo{com.example.good/com.example.good.Main}" drawable="good_icon_updated" />
            </resources>
        """.trimIndent()
        val filter = IconPackParser.parse(xml)

        assertEquals("good_icon_updated", filter.findDrawable("com.example.good", "com.example.good.Main"))
        assertNull(filter.findDrawable("com.example.bad", "com.example.bad.Main"))
        assertNull(filter.findDrawable("com.example", "com.example.Foo"))
        assertFalse(filter.components.keys.any { it.contains("broken") })
    }

    @Test
    fun `broken XML or blank input returns an empty filter`() {
        assertTrue(IconPackParser.parse("").components.isEmpty())
        assertTrue(IconPackParser.parse("<resources><item").components.isEmpty())
        assertTrue(IconPackParser.parse("not xml at all").packages.isEmpty())
    }

    @Test
    fun `builder ignores invalid entries and falls back to package key on blank class`() {
        val builder = AppFilterBuilder()
        builder.addEntry("ComponentInfo{com.example.app/.Main}", "icon")
        builder.addEntry("ComponentInfo{com.example.app/}", "invalid")
        builder.addEntry(null, "x")
        builder.addEntry("ComponentInfo{com.example.app/.Main}", null)
        val filter = builder.build()
        assertEquals("icon", filter.findDrawable("com.example.app", "com.example.app.Main"))
        assertEquals("icon", filter.findDrawable("com.example.app", ""))
    }
}
