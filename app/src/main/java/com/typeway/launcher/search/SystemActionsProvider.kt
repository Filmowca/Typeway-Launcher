package com.typeway.launcher.search

/** Built-in spotlight quick system actions matched alongside apps. */
enum class SystemActionId {
    FLASHLIGHT,
    WIFI,
    BLUETOOTH,
    NFC,
    HOTSPOT,
    LOCATION,
    MOBILE_NETWORK,
    BATTERY,
    SOUND,
    DISPLAY,
    DARK_MODE,
    APPS,
    SYSTEM_SETTINGS,
}

data class SystemActionDefinition(
    val id: SystemActionId,
    val keywords: List<String>,
)

data class SystemActionMatch(
    val action: SystemActionId,
    val score: Int,
    val exact: Boolean,
)

/**
 * Pure keyword matcher for quick system actions (Polish + English, diacritic-insensitive).
 * Android execution lives in [SystemActionsController]; this object stays JVM unit-testable.
 */
object SystemActionsProvider {

    const val MIN_QUERY_LENGTH = 2

    val definitions: List<SystemActionDefinition> = listOf(
        SystemActionDefinition(
            SystemActionId.FLASHLIGHT,
            listOf("flashlight", "torch", "latarka", "latarki", "latarkę", "latarke", "lampka"),
        ),
        SystemActionDefinition(
            SystemActionId.WIFI,
            listOf("wifi", "wi-fi", "internet", "wireless", "sieć", "siec", "łączność", "lacznosc"),
        ),
        SystemActionDefinition(
            SystemActionId.BLUETOOTH,
            listOf("bluetooth", "bt"),
        ),
        SystemActionDefinition(
            SystemActionId.NFC,
            listOf("nfc", "zblizeniowo", "zbliżeniowo", "platnosci", "płatności"),
        ),
        SystemActionDefinition(
            SystemActionId.HOTSPOT,
            listOf("hotspot", "tethering", "udostepnianie", "udostępnianie", "router"),
        ),
        SystemActionDefinition(
            SystemActionId.LOCATION,
            listOf("gps", "location", "lokalizacja", "polozenie", "położenie"),
        ),
        SystemActionDefinition(
            SystemActionId.MOBILE_NETWORK,
            listOf("dane komorkowe", "dane komórkowe", "mobile data", "5g", "lte", "sim", "roaming"),
        ),
        SystemActionDefinition(
            SystemActionId.BATTERY,
            listOf("bateria", "battery", "energia", "baterii", "power"),
        ),
        SystemActionDefinition(
            SystemActionId.SOUND,
            listOf("dźwięk", "dzwiek", "głośność", "głosność", "głosnosc", "glosnosc", "sound", "volume", "dźwięku", "dzwieku"),
        ),
        SystemActionDefinition(
            SystemActionId.DISPLAY,
            listOf("wyświetlacz", "wyswietlacz", "ekran", "jasność", "jasnosc", "display", "brightness"),
        ),
        SystemActionDefinition(
            SystemActionId.DARK_MODE,
            listOf("dark mode", "tryb ciemny", "ciemny motyw", "night mode"),
        ),
        SystemActionDefinition(
            SystemActionId.APPS,
            listOf("aplikacje", "apps", "apki", "aplikacji"),
        ),
        SystemActionDefinition(
            SystemActionId.SYSTEM_SETTINGS,
            listOf("ustawienia telefonu", "system settings", "ustawienia systemu", "ustawienia systemowe"),
        ),
    )

    /** Returns matching quick actions ordered by score (exact matches first), deterministically. */
    fun match(query: String, limit: Int = 4): List<SystemActionMatch> {
        val trimmed = query.trim()
        if (trimmed.length < MIN_QUERY_LENGTH || limit <= 0) return emptyList()
        val normalizedQuery = SearchNormalizer.normalize(trimmed)
        if (normalizedQuery.isEmpty()) return emptyList()
        val compactQuery = normalizedQuery.filter { it.isLetterOrDigit() }
        if (compactQuery.isEmpty()) return emptyList()

        return definitions.asSequence()
            .mapNotNull { definition ->
                var bestScore = 0
                var bestExact = false
                for (keyword in definition.keywords) {
                    val normalizedKeyword = SearchNormalizer.normalize(keyword)
                    val compactKeyword = normalizedKeyword.filter { it.isLetterOrDigit() }
                    if (normalizedKeyword.isEmpty() || compactKeyword.isEmpty()) continue

                    var score = 0
                    var exact = false
                    when {
                        normalizedQuery == normalizedKeyword || compactQuery == compactKeyword -> {
                            score = SCORE_EXACT
                            exact = true
                        }

                        normalizedKeyword.startsWith(normalizedQuery) ||
                            compactKeyword.startsWith(compactQuery) -> score = SCORE_PREFIX

                        normalizedQuery.length >= 2 && (
                            normalizedKeyword.contains(normalizedQuery) ||
                                compactKeyword.contains(compactQuery)
                            ) -> score = SCORE_CONTAINS

                        else -> {
                            if (compactQuery.length >= 3) {
                                FuzzyMatcher.typoScore(compactQuery, compactKeyword)?.let { fuzzyScore ->
                                    if (fuzzyScore > score) score = fuzzyScore
                                }
                                FuzzyMatcher.subsequenceScore(compactQuery, compactKeyword)?.let { fuzzyScore ->
                                    if (fuzzyScore > score) score = fuzzyScore
                                }
                                for (token in normalizedKeyword.split(' ')) {
                                    val compactToken = token.filter { it.isLetterOrDigit() }
                                    if (compactToken.length < 2) continue
                                    FuzzyMatcher.typoScore(compactQuery, compactToken)?.let { fuzzyScore ->
                                        if (fuzzyScore > score) score = fuzzyScore
                                    }
                                    FuzzyMatcher.subsequenceScore(compactQuery, compactToken)?.let { fuzzyScore ->
                                        if (fuzzyScore > score) score = fuzzyScore
                                    }
                                }
                            }
                        }
                    }

                    if (score > bestScore) {
                        bestScore = score
                        bestExact = exact
                    } else if (score == bestScore && exact && !bestExact) {
                        bestExact = true
                    }
                }
                if (bestScore > 0) {
                    SystemActionMatch(definition.id, bestScore, bestExact)
                } else {
                    null
                }
            }
            .sortedWith(
                compareByDescending<SystemActionMatch> { it.score }
                    .thenByDescending { it.exact }
                    .thenBy { it.action.ordinal },
            )
            .take(limit)
            .toList()
    }

    /** Returns the exact-matching quick action for a query, if any (used for the #1 Enter slot). */
    fun exactMatch(query: String): SystemActionId? =
        match(query, limit = definitions.size).firstOrNull { it.exact }?.action

    private const val SCORE_EXACT = 1000
    private const val SCORE_PREFIX = 900
    private const val SCORE_CONTAINS = 800
}
