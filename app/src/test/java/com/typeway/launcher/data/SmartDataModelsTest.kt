package com.typeway.launcher.data

import com.typeway.launcher.search.WebSearch
import com.typeway.launcher.search.WebSearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartDataModelsTest {

    private val dayMs = 24L * 60L * 60L * 1000L
    private val now = 1_800_000_000_000L

    // --- Usage / frecency ------------------------------------------------------------------

    @Test
    fun `usage data round-trips through json and corrupt json falls back safely`() {
        val data = UsageData(
            usage = mapOf(
                "app:a" to AppUsage(launchCount = 7, lastLaunchEpochMs = now - 3600_000L),
                "app:b" to AppUsage(launchCount = 1, lastLaunchEpochMs = now - dayMs),
            ),
            recentPicks = listOf(
                QueryPick(query = "sp", componentKey = "app:a", epochMs = now - 60_000L),
                QueryPick(query = "notes", componentKey = "app:b", epochMs = now - 2 * dayMs),
            ),
        )
        val decoded = UsageCodec.decode(UsageCodec.encode(data))
        assertEquals(data, decoded)

        assertEquals(UsageData(), UsageCodec.decode(null))
        assertEquals(UsageData(), UsageCodec.decode("not json"))
        assertEquals(UsageData(), UsageCodec.decode("""{"unexpected":true}"""))
    }

    @Test
    fun `frecency bonus grows with frequency and decays with age`() {
        assertEquals(0.0, FrecencyCalculator.bonus(null, now), 0.0001)
        assertEquals(0.0, FrecencyCalculator.bonus(AppUsage(0, 0L), now), 0.0001)

        val oneRecent = FrecencyCalculator.bonus(AppUsage(1, now), now)
        val tenRecent = FrecencyCalculator.bonus(AppUsage(10, now), now)
        val saturated = FrecencyCalculator.bonus(AppUsage(200, now), now)
        assertTrue(oneRecent > 0.0)
        assertTrue(tenRecent > oneRecent)
        assertTrue(saturated <= FrecencyCalculator.MAX_BONUS + 0.0001)
        assertEquals(FrecencyCalculator.MAX_BONUS, saturated, 0.0001)

        // Half-life decay: the same launch count 14 days ago is worth half.
        val oneRecentOld = FrecencyCalculator.bonus(AppUsage(5, now), now)
        val oneOld = FrecencyCalculator.bonus(AppUsage(5, now - 14 * dayMs), now)
        assertEquals(oneRecentOld / 2.0, oneOld, 0.0001)

        // Future timestamps (clock skew) clamp to zero age instead of inflating.
        val future = FrecencyCalculator.bonus(AppUsage(1, now + 5 * dayMs), now)
        assertEquals(FrecencyCalculator.bonus(AppUsage(1, now), now), future, 0.0001)
    }

    @Test
    fun `frecency bonuses blend recent query picks and respect cap`() {
        val data = UsageData(
            usage = mapOf(
                "app:a" to AppUsage(launchCount = 10, lastLaunchEpochMs = now),
                "app:b" to AppUsage(launchCount = 2, lastLaunchEpochMs = now - 30 * dayMs),
            ),
            recentPicks = listOf(
                QueryPick(query = "sp", componentKey = "app:b", epochMs = now),
                QueryPick(query = "notes", componentKey = "app:a", epochMs = now),
            ),
        )

        val plain = FrecencyCalculator.bonuses(data, now)
        assertTrue(plain.getValue("app:a") > plain.getValue("app:b"))
        assertTrue(plain.getValue("app:b") > 0.0)

        // Query pick boosts the app previously chosen for a matching prefix.
        val withQuery = FrecencyCalculator.bonuses(data, now, normalizedQuery = "spo")
        assertTrue(withQuery.getValue("app:b") > plain.getValue("app:b"))
        assertTrue(withQuery.getValue("app:a") <= FrecencyCalculator.MAX_BONUS + 0.0001)
        // Unrelated query does not apply pick boost.
        val unrelated = FrecencyCalculator.bonuses(data, now, normalizedQuery = "zzz")
        assertEquals(plain, unrelated)
    }

    @Test
    fun `frecency data serialization forgets old picks after cap`() {
        val picks = (1..50).map { QueryPick(query = "q$it", componentKey = "app:$it", epochMs = now - it) }
        val encoded = UsageCodec.encode(UsageData(recentPicks = picks))
        val decoded = UsageCodec.decode(encoded)
        assertEquals(50, decoded.recentPicks.size)

        // Older data without schemaVersion / fields still decodes with defaults.
        val legacy = UsageCodec.decode("""{"usage":{"app:x":{"launchCount":3,"lastLaunchEpochMs":$now}}}""")
        assertEquals(3, legacy.usage.getValue("app:x").launchCount)
        assertTrue(legacy.recentPicks.isEmpty())
    }

    // --- App customization -----------------------------------------------------------------

    @Test
    fun `customization json round trips aliases and hidden apps`() {
        val config = AppCustomization(
            aliases = mapOf("app:bank" to listOf("bank", "przelew"), "app:park" to listOf("auto")),
            hiddenKeys = setOf("app:bloat"),
        )
        assertEquals(config, AppCustomizationCodec.decode(AppCustomizationCodec.encode(config)))
        assertEquals(AppCustomization(), AppCustomizationCodec.decode(null))
        assertEquals(AppCustomization(), AppCustomizationCodec.decode("corrupt"))
    }

    @Test
    fun `alias parsing trims splits and removes duplicates`() {
        assertEquals(
            listOf("bank", "przelew", "auto"),
            AppCustomizationCodec.parseAliases(" bank, przelew ; auto , bank ,  , PRZELEW "),
        )
        assertEquals(listOf("Żabka", "sklep"), AppCustomizationCodec.parseAliases("Żabka; sklep, zabka"))
        assertTrue(AppCustomizationCodec.parseAliases(" , ; ").isEmpty())
    }

    @Test
    fun `customization ops set and clear aliases and hide or unhide apps`() {
        val empty = AppCustomization()
        val withAliases = AppCustomizationOps.setAliases(empty, "app:bank", listOf(" bank ", "przelew", "bank"))
        assertEquals(listOf("bank", "przelew"), AppCustomizationOps.aliasesFor(withAliases, "app:bank"))
        assertEquals(withAliases, AppCustomizationOps.setAliases(withAliases, "app:bank", listOf("bank", "przelew")))
        assertEquals(empty, AppCustomizationOps.setAliases(withAliases, "app:bank", emptyList()))

        val hidden = AppCustomizationOps.hideApp(withAliases, "app:bank")
        assertTrue(AppCustomizationOps.isHidden(hidden, "app:bank"))
        assertEquals(hidden, AppCustomizationOps.hideApp(hidden, "app:bank"))
        assertTrue(withAliases == AppCustomizationOps.unhideApp(hidden, "app:bank"))
        assertFalse(AppCustomizationOps.isHidden(AppCustomizationOps.toggleHidden(hidden, "app:bank"), "app:bank"))
        assertTrue(AppCustomizationOps.isHidden(AppCustomizationOps.toggleHidden(empty, "app:x"), "app:x"))
        assertEquals(empty, AppCustomizationOps.setAliases(empty, "  ", listOf("x")))
    }

    // --- Web search URLs -------------------------------------------------------------------

    @Test
    fun `web search engines build encoded urls and off disables pills`() {
        assertEquals("https://duckduckgo.com/?q=hello+world", WebSearch.searchUrl(WebSearchEngine.DUCKDUCKGO, "hello world"))
        assertEquals("https://www.google.com/search?q=hello+world", WebSearch.searchUrl(WebSearchEngine.GOOGLE, "hello world"))
        assertEquals("https://www.startpage.com/sp/search?query=hello+world", WebSearch.searchUrl(WebSearchEngine.STARTPAGE, "hello world"))
        assertEquals("https://search.brave.com/search?q=hello+world", WebSearch.searchUrl(WebSearchEngine.BRAVE, "hello world"))
        assertNull(WebSearch.searchUrl(WebSearchEngine.OFF, "hello"))
        assertNull(WebSearch.searchUrl(WebSearchEngine.GOOGLE, "   "))
        assertEquals("https://www.google.com/maps/search/?api=1&query=warszawa", WebSearch.mapsUrl("warszawa"))
        assertEquals("https://play.google.com/store/search?q=spotify&c=apps", WebSearch.playStoreUrl("spotify"))
        assertNull(WebSearch.mapsUrl(""))
        assertNull(WebSearch.playStoreUrl("  "))
    }
}
