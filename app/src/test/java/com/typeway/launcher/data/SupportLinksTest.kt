package com.typeway.launcher.data

import org.junit.Assert.assertEquals
import java.util.Locale
import org.junit.Test

class SupportLinksTest {

    @Test
    fun `polish orders Suppi first then Ko-fi`() {
        assertEquals(
            listOf(SupportLinkKind.SUPPI, SupportLinkKind.KOFI),
            SupportLinks.orderedForLanguage("pl"),
        )
        assertEquals(
            listOf(SupportLinkKind.SUPPI, SupportLinkKind.KOFI),
            SupportLinks.orderedForLocale(Locale.forLanguageTag("pl-PL")),
        )
        assertEquals(
            listOf(SupportLinkKind.SUPPI, SupportLinkKind.KOFI),
            SupportLinks.orderedForLanguage("PL_pl"),
        )
    }

    @Test
    fun `english and other locales order Ko-fi first then Suppi`() {
        assertEquals(
            listOf(SupportLinkKind.KOFI, SupportLinkKind.SUPPI),
            SupportLinks.orderedForLanguage("en"),
        )
        assertEquals(
            listOf(SupportLinkKind.KOFI, SupportLinkKind.SUPPI),
            SupportLinks.orderedForLanguage("de"),
        )
        assertEquals(
            listOf(SupportLinkKind.KOFI, SupportLinkKind.SUPPI),
            SupportLinks.orderedForLanguage(""),
        )
        assertEquals(
            listOf(SupportLinkKind.KOFI, SupportLinkKind.SUPPI),
            SupportLinks.orderedForLocale(Locale.US),
        )
    }

    @Test
    fun `support urls use official links`() {
        assertEquals("https://suppi.pl/filmowca", SupportLinks.url(SupportLinkKind.SUPPI))
        assertEquals("https://ko-fi.com/filmowca", SupportLinks.url(SupportLinkKind.KOFI))
        assertEquals("https://suppi.pl/filmowca", SupportLinks.SUPPI_URL)
        assertEquals("https://ko-fi.com/filmowca", SupportLinks.KOFI_URL)
    }
}
