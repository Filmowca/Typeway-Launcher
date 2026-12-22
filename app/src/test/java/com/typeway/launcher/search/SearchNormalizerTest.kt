package com.typeway.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchNormalizerTest {

    @Test
    fun `polish diacritics are stripped and lowercased`() {
        assertEquals("zabka", SearchNormalizer.normalize("Żabka"))
        assertEquals("zabka", SearchNormalizer.normalize("ZABKA"))
        assertEquals("zabka", SearchNormalizer.normalize("żabka"))
        assertEquals("lodz", SearchNormalizer.normalize("Łódź"))
        assertEquals("lodz", SearchNormalizer.normalize("ŁÓDŹ"))
        assertEquals("acelnoszz", SearchNormalizer.normalize("ąćęłńóśźż"))
    }

    @Test
    fun `polish pangram folds to plain ascii`() {
        assertEquals(
            "zazolc gesla jazn",
            SearchNormalizer.normalize("Zażółć gęślą jaźń"),
        )
    }

    @Test
    fun `common latin extensions are folded`() {
        assertEquals("cafe", SearchNormalizer.normalize("Café"))
        assertEquals("strasse", SearchNormalizer.normalize("Straße"))
        assertEquals("oresund", SearchNormalizer.normalize("Øresund"))
        assertEquals("oeuvre", SearchNormalizer.normalize("Œuvre"))
        assertEquals("aether", SearchNormalizer.normalize("Æther"))
        assertEquals("thorn", SearchNormalizer.normalize("Þorn"))
        assertEquals("istanbul", SearchNormalizer.normalize("İstanbul"))
        assertEquals("isik", SearchNormalizer.normalize("Işık"))
    }

    @Test
    fun `whitespace is collapsed and trimmed`() {
        assertEquals("you tube", SearchNormalizer.normalize("  You   Tube  "))
        assertEquals("google maps", SearchNormalizer.normalize("Google\tMaps"))
        assertEquals("hello world", SearchNormalizer.normalize("\u00A0Hello\u00A0World\u00A0"))
        assertEquals("line break", SearchNormalizer.normalize("Line\nBreak"))
    }

    @Test
    fun `blank input normalizes to empty string`() {
        assertEquals("", SearchNormalizer.normalize(""))
        assertEquals("", SearchNormalizer.normalize("   "))
        assertEquals("", SearchNormalizer.normalize("\t\n\u00A0"))
    }

    @Test
    fun `tokenize splits on whitespace punctuation and camel case`() {
        assertEquals(listOf("google", "maps"), SearchNormalizer.tokenize("Google Maps"))
        assertEquals(listOf("google", "maps"), SearchNormalizer.tokenize("GoogleMaps"))
        assertEquals(listOf("you", "tube"), SearchNormalizer.tokenize("YouTube"))
        assertEquals(listOf("vlc", "player"), SearchNormalizer.tokenize("VLCPlayer"))
        assertEquals(listOf("zabka", "fresh"), SearchNormalizer.tokenize("  Żabka   Fresh  "))
        assertEquals(listOf("cafe", "co"), SearchNormalizer.tokenize("Café & Co."))
        assertEquals(emptyList<String>(), SearchNormalizer.tokenize(""))
        assertEquals(emptyList<String>(), SearchNormalizer.tokenize("  ---  "))
    }

    @Test
    fun `initials build normalized acronyms`() {
        assertEquals("yt", SearchNormalizer.initials("YouTube"))
        assertEquals("gm", SearchNormalizer.initials("Google Maps"))
        assertEquals("ytm", SearchNormalizer.initials("YouTube Music"))
        assertEquals("tube", SearchNormalizer.initials("The Ultimate Browser Experiment"))
        assertEquals("lc", SearchNormalizer.initials("Łódź Cinema"))
        assertEquals("", SearchNormalizer.initials(""))
        assertEquals("", SearchNormalizer.initials("   "))
    }

    @Test
    fun `normalization is idempotent`() {
        val once = SearchNormalizer.normalize("  Żółć  i  Łódź  ")
        val twice = SearchNormalizer.normalize(once)
        assertEquals(once, twice)
        assertTrue(twice.all { it.code < 128 })
    }
}
