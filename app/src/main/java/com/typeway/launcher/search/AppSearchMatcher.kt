package com.typeway.launcher.search

/**
 * A searchable item. Every installed app is a candidate; custom aliases/tags are populated from
 * [com.typeway.launcher.data.AppCustomizationRepository].
 */
data class SearchCandidate(
    val id: String,
    val label: String,
    val aliases: List<String> = emptyList(),
)

/**
 * A candidate with its base match [score] and an optional time-decayed [frecencyBonus] from local
 * launch history. [rankingScore] is the blended value used for ordering.
 */
data class SearchResult(
    val candidate: SearchCandidate,
    val score: Int,
    val frecencyBonus: Double = 0.0,
) {
    val rankingScore: Double
        get() = score + frecencyBonus
}

/**
 * Pure-Kotlin app search matcher with deterministic ranking and typo tolerance.
 *
 * Match classes (highest first):
 * 1. Exact normalized label/alias match (1000)
 * 2. Label/alias prefix (900)
 * 3. Word-start prefix (820)
 * 4. Acronym exact (800) / acronym prefix (780)
 * 5. Substring (650)
 * 6. Fuzzy typo edit distance (600 / 560 for 1–2 edits)
 * 7. Ordered subsequence (520 base, penalized by gaps)
 *
 * Alias matches use the same classes with a small 20-point penalty. Typo tolerance only applies to
 * queries of 3+ characters. Frecency adds a bounded local bonus (max 75) blended into
 * [SearchResult.rankingScore]; exact matches still outrank bonus-boosted prefixes.
 *
 * Ties are broken deterministically by: shorter label, normalized label, raw label, candidate id.
 */
class AppSearchMatcher {

    fun search(
        query: String,
        candidates: List<SearchCandidate>,
        frecencyBonuses: Map<String, Double> = emptyMap(),
    ): List<SearchResult> {
        val normalizedQuery = SearchNormalizer.normalize(query)
        if (normalizedQuery.isEmpty()) return emptyList()

        val compactQuery = compact(normalizedQuery)
        if (compactQuery.isEmpty()) return emptyList()
        val fuzzyQuery = compactQuery.filter { it.isLetterOrDigit() }
        val queryTokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }

        return candidates.mapNotNull { candidate ->
            val baseScore = scoreCandidate(
                candidate = candidate,
                normalizedQuery = normalizedQuery,
                compactQuery = compactQuery,
                fuzzyQuery = fuzzyQuery,
                queryTokens = queryTokens,
            )
            if (baseScore <= 0) {
                null
            } else {
                val rawBonus = frecencyBonuses[candidate.id] ?: 0.0
                val bonus = if (rawBonus.isFinite() && rawBonus > 0.0) {
                    rawBonus.coerceAtMost(MAX_FRECENCY_BONUS)
                } else {
                    0.0
                }
                SearchResult(candidate = candidate, score = baseScore, frecencyBonus = bonus)
            }
        }.sortedWith(
            compareByDescending<SearchResult> { it.rankingScore }
                .thenByDescending { it.score }
                .thenBy { it.candidate.label.length }
                .thenBy { SearchNormalizer.normalize(it.candidate.label) }
                .thenBy { it.candidate.label }
                .thenBy { it.candidate.id },
        )
    }

    private fun scoreCandidate(
        candidate: SearchCandidate,
        normalizedQuery: String,
        compactQuery: String,
        fuzzyQuery: String,
        queryTokens: List<String>,
    ): Int {
        var best = scoreText(
            text = candidate.label,
            normalizedQuery = normalizedQuery,
            compactQuery = compactQuery,
            fuzzyQuery = fuzzyQuery,
            queryTokens = queryTokens,
            penalty = 0,
        )
        for (alias in candidate.aliases) {
            if (alias.isBlank()) continue
            val aliasScore = scoreText(
                text = alias,
                normalizedQuery = normalizedQuery,
                compactQuery = compactQuery,
                fuzzyQuery = fuzzyQuery,
                queryTokens = queryTokens,
                penalty = ALIAS_PENALTY,
            )
            if (aliasScore > best) best = aliasScore
        }
        return best
    }

    private fun scoreText(
        text: String,
        normalizedQuery: String,
        compactQuery: String,
        fuzzyQuery: String,
        queryTokens: List<String>,
        penalty: Int,
    ): Int {
        val normalizedText = SearchNormalizer.normalize(text)
        if (normalizedText.isEmpty()) return 0

        val compactText = compact(normalizedText)
        if (compactText.isEmpty()) return 0

        val tokens = SearchNormalizer.tokenize(text)
        val acronym = buildString(tokens.size) {
            for (token in tokens) {
                if (token.isNotEmpty()) append(token[0])
            }
        }

        val classScore = when {
            normalizedText == normalizedQuery || compactText == compactQuery ->
                SCORE_EXACT - penalty

            normalizedText.startsWith(normalizedQuery) || compactText.startsWith(compactQuery) ->
                SCORE_PREFIX - penalty

            tokensMatchQueryPrefixes(tokens, queryTokens) ->
                SCORE_WORD_PREFIX - penalty

            acronym.isNotEmpty() && acronym == compactQuery ->
                SCORE_ACRONYM_EXACT - penalty

            acronym.isNotEmpty() && acronym.startsWith(compactQuery) ->
                SCORE_ACRONYM_PREFIX - penalty

            normalizedText.contains(normalizedQuery) || compactText.contains(compactQuery) ->
                SCORE_SUBSTRING - penalty

            else -> 0
        }
        if (classScore > 0) return classScore

        // Typo tolerance is disabled for queries shorter than 3 characters.
        if (fuzzyQuery.length < 3) return 0

        val fuzzyBest = fuzzyScore(
            fuzzyQuery = fuzzyQuery,
            normalizedText = normalizedText,
            tokens = tokens,
            singleTokenQuery = queryTokens.size == 1,
        )
        return if (fuzzyBest > 0) (fuzzyBest - penalty).coerceAtLeast(1) else 0
    }

    private fun fuzzyScore(
        fuzzyQuery: String,
        normalizedText: String,
        tokens: List<String>,
        singleTokenQuery: Boolean,
    ): Int {
        val fuzzyText = normalizedText.filter { it.isLetterOrDigit() }
        if (fuzzyText.isEmpty()) return 0

        var best = 0
        // Whole label/alias: catches multi-word typos such as "gogle maps".
        FuzzyMatcher.typoScore(fuzzyQuery, fuzzyText)?.let { best = maxOf(best, it) }
        FuzzyMatcher.subsequenceScore(fuzzyQuery, fuzzyText)?.let { best = maxOf(best, it) }

        // Single-token typo against individual words: catches typos on one word of multi-word labels.
        if (singleTokenQuery) {
            for (token in tokens) {
                val fuzzyToken = token.filter { it.isLetterOrDigit() }
                if (fuzzyToken.isEmpty()) continue
                FuzzyMatcher.typoScore(fuzzyQuery, fuzzyToken)?.let { best = maxOf(best, it) }
                FuzzyMatcher.subsequenceScore(fuzzyQuery, fuzzyToken)?.let { best = maxOf(best, it) }
            }
        }
        return best
    }

    /**
     * True when every query token is a prefix of a distinct label token (order-independent).
     * For a single-token query this means any word in the label starts with the query.
     */
    private fun tokensMatchQueryPrefixes(tokens: List<String>, queryTokens: List<String>): Boolean {
        if (tokens.isEmpty() || queryTokens.isEmpty()) return false

        if (queryTokens.size == 1) {
            val queryToken = queryTokens[0]
            return tokens.any { it.startsWith(queryToken) }
        }

        val used = BooleanArray(tokens.size)
        for (queryToken in queryTokens) {
            var matched = false
            for (index in tokens.indices) {
                if (!used[index] && tokens[index].startsWith(queryToken)) {
                    used[index] = true
                    matched = true
                    break
                }
            }
            if (!matched) return false
        }
        return true
    }

    private fun compact(text: String): String = buildString(text.length) {
        for (ch in text) {
            if (!ch.isWhitespace()) append(ch)
        }
    }

    companion object {
        const val SCORE_EXACT = 1000
        const val SCORE_PREFIX = 900
        const val SCORE_WORD_PREFIX = 820
        const val SCORE_ACRONYM_EXACT = 800
        const val SCORE_ACRONYM_PREFIX = 780
        const val SCORE_SUBSTRING = 650
        const val ALIAS_PENALTY = 20
        const val MAX_FRECENCY_BONUS = 75.0
    }
}
