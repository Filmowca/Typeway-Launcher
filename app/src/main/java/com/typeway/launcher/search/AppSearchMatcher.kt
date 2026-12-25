package com.typeway.launcher.search

/**
 * A searchable item. Every installed app or shortcut is a candidate; custom aliases/tags are
 * populated from [com.typeway.launcher.data.AppCustomizationRepository].
 */
data class SearchCandidate(
    val id: String,
    val label: String,
    val aliases: List<String> = emptyList(),
)

/**
 * Pre-normalized representation of a [SearchCandidate] so fast typing in Universal Search never
 * re-normalizes, re-tokenizes, or re-builds acronyms across 200+ installed apps on every keystroke.
 */
class PreparedSearchCandidate internal constructor(
    val candidate: SearchCandidate,
    internal val labelTarget: PreparedText?,
    internal val aliasTargets: List<PreparedText>,
    internal val sortNormalizedLabel: String,
)

internal class PreparedText(
    val normalized: String,
    val compact: String,
    val fuzzyText: String,
    val tokens: List<String>,
    val fuzzyTokens: List<String>,
    val acronym: String,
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

    /** Pre-indexes [candidates] once; reuse across keystrokes via [searchPrepared]. */
    fun prepare(candidates: List<SearchCandidate>): List<PreparedSearchCandidate> =
        candidates.map(::prepareCandidate)

    fun search(
        query: String,
        candidates: List<SearchCandidate>,
        frecencyBonuses: Map<String, Double> = emptyMap(),
    ): List<SearchResult> = searchPrepared(
        query = query,
        preparedCandidates = prepare(candidates),
        frecencyBonuses = frecencyBonuses,
    )

    fun searchPrepared(
        query: String,
        preparedCandidates: List<PreparedSearchCandidate>,
        frecencyBonuses: Map<String, Double> = emptyMap(),
    ): List<SearchResult> {
        val normalizedQuery = SearchNormalizer.normalize(query)
        if (normalizedQuery.isEmpty()) return emptyList()

        val compactQuery = compact(normalizedQuery)
        if (compactQuery.isEmpty()) return emptyList()
        val fuzzyQuery = compactQuery.filter { it.isLetterOrDigit() }
        val queryTokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }

        return preparedCandidates.mapNotNull { prepared ->
            val baseScore = scorePreparedCandidate(
                prepared = prepared,
                normalizedQuery = normalizedQuery,
                compactQuery = compactQuery,
                fuzzyQuery = fuzzyQuery,
                queryTokens = queryTokens,
            )
            if (baseScore <= 0) {
                null
            } else {
                val rawBonus = frecencyBonuses[prepared.candidate.id] ?: 0.0
                val bonus = if (rawBonus.isFinite() && rawBonus > 0.0) {
                    rawBonus.coerceAtMost(MAX_FRECENCY_BONUS)
                } else {
                    0.0
                }
                IndexedSearchResult(
                    result = SearchResult(
                        candidate = prepared.candidate,
                        score = baseScore,
                        frecencyBonus = bonus,
                    ),
                    sortNormalizedLabel = prepared.sortNormalizedLabel,
                )
            }
        }.sortedWith(
            compareByDescending<IndexedSearchResult> { it.result.rankingScore }
                .thenByDescending { it.result.score }
                .thenBy { it.result.candidate.label.length }
                .thenBy { it.sortNormalizedLabel }
                .thenBy { it.result.candidate.label }
                .thenBy { it.result.candidate.id },
        ).map { it.result }
    }

    private data class IndexedSearchResult(
        val result: SearchResult,
        val sortNormalizedLabel: String,
    )

    private fun prepareCandidate(candidate: SearchCandidate): PreparedSearchCandidate {
        val labelTarget = prepareText(candidate.label)
        val aliasTargets = if (candidate.aliases.isEmpty()) {
            emptyList()
        } else {
            candidate.aliases.mapNotNull { alias ->
                if (alias.isBlank()) null else prepareText(alias)
            }
        }
        return PreparedSearchCandidate(
            candidate = candidate,
            labelTarget = labelTarget,
            aliasTargets = aliasTargets,
            sortNormalizedLabel = labelTarget?.normalized ?: SearchNormalizer.normalize(candidate.label),
        )
    }

    private fun prepareText(raw: String): PreparedText? {
        val normalized = SearchNormalizer.normalize(raw)
        if (normalized.isEmpty()) return null
        val compactText = compact(normalized)
        if (compactText.isEmpty()) return null
        val tokens = SearchNormalizer.tokenize(raw)
        val acronym = buildString(tokens.size) {
            for (token in tokens) {
                if (token.isNotEmpty()) append(token[0])
            }
        }
        val fuzzyText = compactText.filter { it.isLetterOrDigit() }
        val fuzzyTokens = tokens.mapNotNull { token ->
            token.filter { it.isLetterOrDigit() }.takeIf { it.isNotEmpty() }
        }
        return PreparedText(
            normalized = normalized,
            compact = compactText,
            fuzzyText = fuzzyText,
            tokens = tokens,
            fuzzyTokens = fuzzyTokens,
            acronym = acronym,
        )
    }

    private fun scorePreparedCandidate(
        prepared: PreparedSearchCandidate,
        normalizedQuery: String,
        compactQuery: String,
        fuzzyQuery: String,
        queryTokens: List<String>,
    ): Int {
        var best = prepared.labelTarget?.let { target ->
            scorePreparedText(
                target = target,
                normalizedQuery = normalizedQuery,
                compactQuery = compactQuery,
                fuzzyQuery = fuzzyQuery,
                queryTokens = queryTokens,
                penalty = 0,
            )
        } ?: 0

        for (aliasTarget in prepared.aliasTargets) {
            val aliasScore = scorePreparedText(
                target = aliasTarget,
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

    private fun scorePreparedText(
        target: PreparedText,
        normalizedQuery: String,
        compactQuery: String,
        fuzzyQuery: String,
        queryTokens: List<String>,
        penalty: Int,
    ): Int {
        val classScore = when {
            target.normalized == normalizedQuery || target.compact == compactQuery ->
                SCORE_EXACT - penalty

            target.normalized.startsWith(normalizedQuery) || target.compact.startsWith(compactQuery) ->
                SCORE_PREFIX - penalty

            tokensMatchQueryPrefixes(target.tokens, queryTokens) ->
                SCORE_WORD_PREFIX - penalty

            target.acronym.isNotEmpty() && target.acronym == compactQuery ->
                SCORE_ACRONYM_EXACT - penalty

            target.acronym.isNotEmpty() && target.acronym.startsWith(compactQuery) ->
                SCORE_ACRONYM_PREFIX - penalty

            target.normalized.contains(normalizedQuery) || target.compact.contains(compactQuery) ->
                SCORE_SUBSTRING - penalty

            else -> 0
        }
        if (classScore > 0) return classScore

        // Typo tolerance is disabled for queries shorter than 3 characters.
        if (fuzzyQuery.length < 3) return 0

        val fuzzyBest = fuzzyScore(
            fuzzyQuery = fuzzyQuery,
            target = target,
            singleTokenQuery = queryTokens.size == 1,
        )
        return if (fuzzyBest > 0) (fuzzyBest - penalty).coerceAtLeast(1) else 0
    }

    private fun fuzzyScore(
        fuzzyQuery: String,
        target: PreparedText,
        singleTokenQuery: Boolean,
    ): Int {
        if (target.fuzzyText.isEmpty()) return 0

        var best = 0
        FuzzyMatcher.typoScore(fuzzyQuery, target.fuzzyText)?.let { best = maxOf(best, it) }
        FuzzyMatcher.subsequenceScore(fuzzyQuery, target.fuzzyText)?.let { best = maxOf(best, it) }

        if (singleTokenQuery) {
            for (fuzzyToken in target.fuzzyTokens) {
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
