package com.typeway.launcher.search

/**
 * A searchable item. In Milestone 1 every installed app is a candidate with an empty alias list;
 * aliases and tags will be populated from Room in a later milestone.
 */
data class SearchCandidate(
    val id: String,
    val label: String,
    val aliases: List<String> = emptyList(),
)

/** A candidate with the score class it matched at. Higher [score] means a stronger match. */
data class SearchResult(
    val candidate: SearchCandidate,
    val score: Int,
)

/**
 * Pure-Kotlin app search matcher with deterministic ranking.
 *
 * Matching classes (highest score first):
 * 1. Exact normalized label match (1000)
 * 2. Label prefix (900)
 * 3. Word-start prefix; every query token prefixes a distinct label word (820)
 * 4. Acronym exact (800) / acronym prefix (780)
 * 5. Substring (650)
 *
 * Alias matches use the same classes with a small penalty so label matches win ties.
 * Ties are broken by: shorter label, normalized label, raw label, candidate id.
 */
class AppSearchMatcher {

    fun search(query: String, candidates: List<SearchCandidate>): List<SearchResult> {
        val normalizedQuery = SearchNormalizer.normalize(query)
        if (normalizedQuery.isEmpty()) return emptyList()

        val compactQuery = compact(normalizedQuery)
        if (compactQuery.isEmpty()) return emptyList()

        val queryTokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }

        return candidates.mapNotNull { candidate ->
            val score = scoreCandidate(candidate, normalizedQuery, compactQuery, queryTokens)
            if (score > 0) SearchResult(candidate = candidate, score = score) else null
        }.sortedWith(
            compareByDescending<SearchResult> { it.score }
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
        queryTokens: List<String>,
    ): Int {
        var best = scoreText(
            text = candidate.label,
            normalizedQuery = normalizedQuery,
            compactQuery = compactQuery,
            queryTokens = queryTokens,
            penalty = 0,
        )
        for (alias in candidate.aliases) {
            if (alias.isBlank()) continue
            val aliasScore = scoreText(
                text = alias,
                normalizedQuery = normalizedQuery,
                compactQuery = compactQuery,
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

        return when {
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
        const val ALIAS_PENALTY = 40
    }
}
