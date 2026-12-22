package com.typeway.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.system.measureNanoTime

class SmartSearchTest {

    private val matcher = AppSearchMatcher()

    private val apps = listOf(
        SearchCandidate("youtube", "YouTube"),
        SearchCandidate("youtube_music", "YouTube Music"),
        SearchCandidate("spotify", "Spotify"),
        SearchCandidate("whatsapp", "WhatsApp"),
        SearchCandidate("kalendarz", "Kalendarz"),
        SearchCandidate("zabka", "Żabka"),
        SearchCandidate("lodz", "Łódź"),
        SearchCandidate("zazolc", "Zażółć"),
        SearchCandidate("gmail", "Gmail"),
        SearchCandidate("gmaps", "Google Maps"),
        SearchCandidate("mbank", "mBank"),
        SearchCandidate("notes", "Notes"),
        SearchCandidate("chrome", "Google Chrome", aliases = listOf("przeglądarka", "browser")),
        SearchCandidate("bank", "Moje Finanse", aliases = listOf("bank", "przelew")),
    )

    private fun ids(query: String, candidates: List<SearchCandidate> = apps): List<String> =
        matcher.search(query, candidates).map { it.candidate.id }

    // --- Typo tolerance -------------------------------------------------------------------

    @Test
    fun `typo queries reliably find their apps`() {
        assertTrue(ids("yutube").firstOrNull() == "youtube")
        assertTrue(ids("spotfy").firstOrNull() == "spotify")
        assertTrue(ids("watsap").firstOrNull() == "whatsapp")
        assertTrue(ids("kalendaz").firstOrNull() == "kalendarz")
        assertTrue(ids("gogle maps").firstOrNull() == "gmaps")
        assertTrue(ids("chorme").firstOrNull() == "chrome")
        assertTrue(ids("gogle").firstOrNull() == "gmaps")
    }

    @Test
    fun `damerau levenshtein handles insertion deletion substitution and transposition`() {
        assertEquals(0, FuzzyMatcher.damerauLevenshtein("youtube", "youtube"))
        assertEquals(1, FuzzyMatcher.damerauLevenshtein("yutube", "youtube")) // insertion
        assertEquals(1, FuzzyMatcher.damerauLevenshtein("youtub", "youtube")) // deletion
        assertEquals(1, FuzzyMatcher.damerauLevenshtein("kalendaz", "kalendarz")) // substitution
        assertEquals(1, FuzzyMatcher.damerauLevenshtein("zabak", "zabka")) // transposition
        assertEquals(2, FuzzyMatcher.damerauLevenshtein("watsap", "whatsapp"))
        assertEquals(3, FuzzyMatcher.damerauLevenshtein("kitten", "sitting"))
    }

    @Test
    fun `short queries never use noisy typo matching`() {
        // 1-2 character queries still support prefix/substring/acronym but not fuzzy edits.
        assertTrue(matcher.search("qx", apps).isEmpty())
        assertTrue(matcher.search("zq", apps).isEmpty())
        assertTrue(matcher.search("x", apps).isEmpty())
        // "yt" is a prefix/acronym match, not a fuzzy match for unrelated apps.
        val yt = ids("yt")
        assertEquals(listOf("youtube", "youtube_music"), yt)
        assertFalse("spotify" in yt)
        assertFalse("whatsapp" in yt)
    }

    @Test
    fun `fuzzy scores rank below exact prefix acronym and substring matches`() {
        val candidates = listOf(
            SearchCandidate("exact", "Spotfy"),
            SearchCandidate("prefix", "SpotfyPro"),
            SearchCandidate("typo", "Spotify"),
        )
        val results = matcher.search("spotfy", candidates)
        // "Spotfy" is exact (1000), "SpotfyPro" prefix (900), "Spotify" fuzzy (600).
        assertEquals(listOf("exact", "prefix", "typo"), results.map { it.candidate.id })
        assertEquals(AppSearchMatcher.SCORE_EXACT, results[0].score)
        assertEquals(AppSearchMatcher.SCORE_PREFIX, results[1].score)
        assertTrue(results[2].score in 500..650)
    }

    @Test
    fun `ordered subsequence matches plausible shortened queries`() {
        // "gogl" is not within the 1-edit typo threshold of "google" (distance 2),
        // but is an ordered subsequence with one gap.
        assertTrue(ids("gogl").firstOrNull() == "gmaps")
        assertEquals(520 - 14, FuzzyMatcher.subsequenceScore("gogl", "google"))
        // Too scattered subsequence is rejected.
        assertEquals(null, FuzzyMatcher.subsequenceScore("gxe", "google"))
    }

    // --- Polish diacritics & acronyms -----------------------------------------------------

    @Test
    fun `polish diacritics are normalized for query and label`() {
        assertTrue(ids("zabka").firstOrNull() == "zabka")
        assertTrue(ids("żabka").firstOrNull() == "zabka")
        assertTrue(ids("ZABKA").firstOrNull() == "zabka")
        assertTrue(ids("lodz").firstOrNull() == "lodz")
        assertTrue(ids("łódź").firstOrNull() == "lodz")
        assertTrue(ids("zazolc").firstOrNull() == "zazolc")
        assertTrue(ids("zażółć").firstOrNull() == "zazolc")
    }

    @Test
    fun `acronyms and word initials match reliably`() {
        assertEquals(
            listOf("gmail", "gmaps"),
            ids("gm", listOf(SearchCandidate("gmail", "Gmail"), SearchCandidate("gmaps", "Google Maps"))),
        )
        assertTrue(ids("mb").firstOrNull() == "mbank")
        assertTrue(ids("ytm").firstOrNull() == "youtube_music")
        assertTrue(ids("gp", listOf(SearchCandidate("gphotos", "Google Photos"))).firstOrNull() == "gphotos")
    }

    // --- Aliases ---------------------------------------------------------------------------

    @Test
    fun `custom aliases match with high priority alongside labels`() {
        // Alias exact (980) outranks another app's label prefix (900).
        val candidates = listOf(
            SearchCandidate("other", "Przelewowy"),
            SearchCandidate("bank", "Moje Finanse", aliases = listOf("przelew", "bank")),
        )
        val results = matcher.search("przelew", candidates)
        assertEquals("bank", results.first().candidate.id)
        assertEquals(AppSearchMatcher.SCORE_EXACT - AppSearchMatcher.ALIAS_PENALTY, results.first().score)

        assertTrue(ids("przelew").firstOrNull() == "bank")
        assertTrue(ids("przel").firstOrNull() == "bank")
        // Diacritics inside aliases are normalized too.
        assertTrue(ids("przegladarka").firstOrNull() == "chrome")
    }

    @Test
    fun `alias typo matching works and aliases do not leak to other apps`() {
        val candidates = listOf(
            SearchCandidate("bank", "Moje Finanse", aliases = listOf("przelew")),
            SearchCandidate("notes", "Notes"),
        )
        assertTrue(matcher.search("przelef", candidates).firstOrNull()?.candidate?.id == "bank")
        assertTrue(matcher.search("przelef", listOf(SearchCandidate("notes", "Notes"))).isEmpty())
    }

    // --- Frecency --------------------------------------------------------------------------

    @Test
    fun `frecency tie-breaking prefers the frequently and recently used app`() {
        val candidates = listOf(
            SearchCandidate("alpha", "Alpha"),
            SearchCandidate("alpine", "Alpine"),
        )
        // Without frecency both are equal prefix matches; "Alpha" wins alphabetically.
        val baseline = matcher.search("al", candidates)
        assertEquals(listOf("alpha", "alpine"), baseline.map { it.candidate.id })
        assertTrue(baseline.all { it.frecencyBonus == 0.0 })

        val boosted = matcher.search("al", candidates, frecencyBonuses = mapOf("alpine" to 20.0))
        assertEquals(listOf("alpine", "alpha"), boosted.map { it.candidate.id })
        assertEquals(AppSearchMatcher.SCORE_PREFIX, boosted[0].score)
        assertEquals(20.0, boosted[0].frecencyBonus, 0.0001)
        assertEquals(AppSearchMatcher.SCORE_PREFIX + 20.0, boosted[0].rankingScore, 0.0001)
    }

    @Test
    fun `frecency bonus is capped and exact matches still beat boosted prefixes`() {
        val candidates = listOf(
            SearchCandidate("note", "Note"),
            SearchCandidate("notes", "Notes"),
        )
        val results = matcher.search("note", candidates, frecencyBonuses = mapOf("notes" to 500.0))
        // Exact "Note" (1000) stays above boosted prefix "Notes" (900 + 75 cap = 975).
        assertEquals(listOf("note", "notes"), results.map { it.candidate.id })
        assertEquals(AppSearchMatcher.MAX_FRECENCY_BONUS, results[1].frecencyBonus, 0.0001)
        assertEquals(975.0, results[1].rankingScore, 0.0001)

        // Negative or NaN bonuses are ignored.
        val ignored = matcher.search(
            "al",
            listOf(
                SearchCandidate("alpha", "Alpha"),
                SearchCandidate("alpine", "Alpine"),
            ),
            frecencyBonuses = mapOf("alpine" to Double.NaN, "alpha" to -50.0),
        )
        assertEquals(listOf("alpha", "alpine"), ignored.map { it.candidate.id })
    }

    @Test
    fun `frecency can lift a lower match class above another close class`() {
        val candidates = listOf(
            SearchCandidate("youtube", "YouTube"), // word prefix 820 for "tube"
            SearchCandidate("acronym", "The Ultimate Browser Experiment"), // acronym exact 800
        )
        assertEquals(listOf("youtube", "acronym"), matcher.search("tube", candidates).map { it.candidate.id })
        val boosted = matcher.search("tube", candidates, frecencyBonuses = mapOf("acronym" to 75.0))
        assertEquals(listOf("acronym", "youtube"), boosted.map { it.candidate.id })
    }

    // --- Performance -----------------------------------------------------------------------

    @Test
    fun `three hundred apps are scored deterministically and quickly`() {
        val largeCatalog = (1..320).map { index ->
            SearchCandidate(
                id = "app-$index",
                label = when (index) {
                    1 -> "YouTube"
                    2 -> "Spotify"
                    3 -> "WhatsApp"
                    4 -> "Kalendarz"
                    else -> "Sample Application $index"
                },
            )
        }
        // Warm up the JVM / regex-free normalizer paths.
        matcher.search("sample", largeCatalog)
        matcher.search("yutube", largeCatalog)

        val elapsedNanos = measureNanoTime {
            val results = matcher.search("yutube", largeCatalog)
            assertEquals("app-1", results.first().candidate.id)
        }
        // Generous CI bound; the algorithm is linear in candidate count with tiny edit matrices
        // and typically completes well under 10 ms on a modern device.
        assertTrue("Fuzzy search over 320 apps took ${elapsedNanos / 1_000_000} ms", elapsedNanos < 250_000_000L)

        val first = matcher.search("sample app", largeCatalog).map { it.candidate.id }
        val second = matcher.search("sample app", largeCatalog.reversed()).map { it.candidate.id }
        assertEquals(first, second)
    }
}
