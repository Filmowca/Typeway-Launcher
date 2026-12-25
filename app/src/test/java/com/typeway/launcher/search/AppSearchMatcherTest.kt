package com.typeway.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchMatcherTest {

    private val matcher = AppSearchMatcher()

    private fun app(id: String, label: String, aliases: List<String> = emptyList()) =
        SearchCandidate(id = id, label = label, aliases = aliases)

    private fun ids(query: String, candidates: List<SearchCandidate>): List<String> =
        matcher.search(query, candidates).map { it.candidate.id }

    private val sampleApps = listOf(
        app("youtube", "YouTube"),
        app("ytmusic", "YouTube Music"),
        app("gmaps", "Google Maps"),
        app("gphotos", "Google Photos"),
        app("gmail", "Gmail"),
        app("zabka", "Żabka"),
        app("lodz", "Łódź"),
        app("notes", "Notes"),
    )

    // --- Diacritics / case ----------------------------------------------------------------

    @Test
    fun `diacritics are ignored regardless of query or label accents`() {
        assertEquals(listOf("zabka"), ids("zabka", sampleApps))
        assertEquals(listOf("zabka"), ids("żabka", sampleApps))
        assertEquals(listOf("zabka"), ids("ZABKA", sampleApps))
        assertEquals(listOf("zabka"), ids("Żabka", sampleApps))

        assertEquals(listOf("lodz"), ids("lodz", sampleApps))
        assertEquals(listOf("lodz"), ids("łódź", sampleApps))
        assertEquals(listOf("lodz"), ids("LODZ", sampleApps))
    }

    @Test
    fun `diacritic prefix and word prefix match`() {
        val apps = listOf(app("zabka", "Żabka"), app("zoliborz", "Żoliborz"))
        assertEquals(listOf("zabka"), ids("zab", apps))
        assertEquals(listOf("zoliborz"), ids("zol", apps))
        assertEquals(listOf("zabka"), ids("żab", apps))
    }

    @Test
    fun `matching is case insensitive`() {
        assertEquals(listOf("youtube", "ytmusic"), ids("youtube", sampleApps).take(2))
        assertEquals(listOf("youtube", "ytmusic"), ids("YOUTUBE", sampleApps))
        assertEquals(listOf("youtube", "ytmusic"), ids("yOuTuBe", sampleApps))
    }

    // --- Acronyms -------------------------------------------------------------------------

    @Test
    fun `two-letter query yt matches YouTube and ranks the shorter label first`() {
        val results = ids("yt", sampleApps)
        assertEquals(listOf("youtube", "ytmusic"), results)
    }

    @Test
    fun `acronym exact match works for camel case and multi-word labels`() {
        assertEquals(listOf("ytmusic"), ids("ytm", sampleApps))
        assertEquals(listOf("gmaps"), ids("gm", listOf(app("gmaps", "Google Maps"), app("gphotos", "Google Photos"), app("youtube", "YouTube"))))
        assertEquals(listOf("gphotos"), ids("gp", listOf(app("gphotos", "Google Photos"), app("gmaps", "Google Maps"), app("gmail", "Gmail"))))
    }

    @Test
    fun `acronym prefix matches shorter queries that are not a label prefix`() {
        // Tokens: Ultimate, Browser, Explorer -> acronym "ube".
        val apps = listOf(
            app("acronym", "Ultimate Browser Explorer"),
            app("other", "Other"),
        )
        assertEquals(listOf("acronym"), ids("ub", apps))
        assertEquals(listOf("acronym"), ids("ube", apps))
        assertTrue(ids("xyz", apps).isEmpty())
    }

    @Test
    fun `acronym matching is diacritic-insensitive`() {
        val apps = listOf(app("lc", "Łódzkie Centrum"), app("other", "Other"))
        assertEquals(listOf("lc"), ids("lc", apps))
        assertEquals(listOf("lc"), ids("łc", apps))
    }

    // --- Prefix priority & ranking classes ------------------------------------------------

    @Test
    fun `prefix ranks above acronym which ranks above substring`() {
        val apps = listOf(
            app("acronym", "The Ultimate Browser Experiment"),
            app("substring", "Stubes"),
            app("prefix", "TubeFinder"),
        )
        assertEquals(listOf("prefix", "acronym", "substring"), ids("tube", apps))
    }

    @Test
    fun `exact match ranks above prefix matches`() {
        val apps = listOf(
            app("note", "Note"),
            app("notes", "Notes"),
            app("notes_pro", "Notes Pro"),
            app("notebook", "Notebook"),
        )
        assertEquals(listOf("note", "notes", "notebook", "notes_pro"), ids("note", apps))
        // Smart search typo tolerance also returns "Note" as a distance-1 fuzzy match last.
        assertEquals(listOf("notes", "notes_pro", "note"), ids("notes", apps))
    }

    @Test
    fun `word-start prefix ranks above an arbitrary substring`() {
        val apps = listOf(
            app("streetmaps", "Streetmaps"),
            app("gmaps", "Google Maps"),
        )
        assertEquals(listOf("gmaps", "streetmaps"), ids("maps", apps))
    }

    @Test
    fun `word-start prefix works for camel case words`() {
        val apps = listOf(app("youtube", "YouTube"), app("other", "Other"))
        assertEquals(listOf("youtube"), ids("tube", apps))
    }

    @Test
    fun `label prefix beats acronym match`() {
        val apps = listOf(
            app("gmaps", "Google Maps"),
            app("gmail", "Gmail"),
        )
        // Gmail is a label prefix ("gm..."), Google Maps matches by acronym ("gm").
        assertEquals(listOf("gmail", "gmaps"), ids("gm", apps))
    }

    @Test
    fun `multi-word query tokens can prefix distinct words in any order`() {
        val apps = listOf(
            app("gmaps", "Google Maps"),
            app("photos", "Photos"),
        )
        assertEquals(listOf("gmaps"), ids("maps google", apps))
        assertEquals(listOf("gmaps"), ids("goo map", apps))
        assertEquals(listOf("gmaps"), ids("google maps", apps))
    }

    @Test
    fun `queries with extra or missing spaces still match camel case labels`() {
        assertEquals(listOf("youtube", "ytmusic"), ids("  you   tube ", sampleApps).take(2))
        assertEquals(listOf("youtube", "ytmusic"), ids("you tube", sampleApps))
    }

    // --- Deterministic ties ---------------------------------------------------------------

    @Test
    fun `ties prefer shorter labels then normalized label then raw label then id`() {
        val apps = listOf(
            app("c", "Apex!"),
            app("b", "Apps"),
            app("a", "Apex"),
        )
        val first = ids("ap", apps)
        val second = ids("ap", apps.reversed())
        assertEquals(listOf("a", "b", "c"), first)
        assertEquals(first, second)

        val duplicates = listOf(app("z", "Duplicate"), app("a", "Duplicate"))
        assertEquals(listOf("a", "z"), ids("dup", duplicates))
        assertEquals(listOf("a", "z"), ids("dup", duplicates.reversed()))
    }

    // --- Aliases (future-ready API) -------------------------------------------------------

    @Test
    fun `alias exact and prefix match with a penalty below label matches`() {
        val chrome = app("chrome", "Chrome", aliases = listOf("Przeglądarka", "browser"))
        val browserX = app("browserx", "BrowserX")

        assertEquals(listOf("chrome"), ids("przegladarka", listOf(chrome, browserX)))
        assertEquals(listOf("chrome"), ids("przegl", listOf(chrome, browserX)))
        // Label prefix (900) beats alias prefix (880).
        assertEquals(listOf("browserx", "chrome"), ids("bro", listOf(chrome, browserX)))
    }

    // --- Edge cases -----------------------------------------------------------------------

    @Test
    fun `blank queries return no results`() {
        assertTrue(matcher.search("", sampleApps).isEmpty())
        assertTrue(matcher.search("   ", sampleApps).isEmpty())
        assertTrue(matcher.search("\t\n", sampleApps).isEmpty())
    }

    @Test
    fun `unmatched queries return no results`() {
        assertTrue(matcher.search("zzzzzz", sampleApps).isEmpty())
        assertTrue(matcher.search("qq qq", sampleApps).isEmpty())
        assertTrue(matcher.search("12345", sampleApps).isEmpty())
    }

    @Test
    fun `empty candidate list and blank labels are handled safely`() {
        assertTrue(matcher.search("yt", emptyList()).isEmpty())
        val apps = listOf(app("blank", "   "), app("punct", "---"), app("real", "Real"))
        assertEquals(listOf("real"), ids("real", apps))
        assertTrue(ids("zzz", apps).isEmpty())
    }

    @Test
    fun `punctuation in labels does not break prefix or acronym search`() {
        val apps = listOf(app("cafe", "Café & Co."), app("other", "Other"))
        assertEquals(listOf("cafe"), ids("cafe", apps))
        assertEquals(listOf("cafe"), ids("cafe co", apps))
        assertEquals(listOf("cafe"), ids("cc", apps))
    }

    @Test
    fun `exact matches score higher than prefix matches`() {
        val results = matcher.search(
            "zabka",
            listOf(app("zabka_shop", "Żabka Shop"), app("zabka", "Żabka")),
        )
        assertEquals(listOf("zabka", "zabka_shop"), results.map { it.candidate.id })
        assertEquals(AppSearchMatcher.SCORE_EXACT, results[0].score)
        assertEquals(AppSearchMatcher.SCORE_PREFIX, results[1].score)
    }

    @Test
    fun `pre-indexed searchPrepared produces identical ranking to direct search`() {
        val apps = sampleApps + app("chatgpt_web", "ChatGPT", aliases = listOf("chatgpt.com", "ai"))
        val prepared = matcher.prepare(apps)
        val bonuses = mapOf("ytmusic" to 42.0, "gmaps" to 18.5)
        for (query in listOf("yt", "zabka", "gogle maps", "chatgpt.com", "not", "gm")) {
            assertEquals(
                matcher.search(query, apps, bonuses),
                matcher.searchPrepared(query, prepared, bonuses),
            )
        }
    }
}
