package com.typeway.launcher.search

import kotlin.math.abs

/**
 * Pure-Kotlin typo-tolerant matching helpers:
 * - Damerau-Levenshtein (optimal string alignment) edit distance with adjacent transpositions
 * - Ordered subsequence scoring for dropped characters
 *
 * Typo tolerance is intentionally disabled for queries shorter than 3 characters so 1–2 letter
 * queries never produce noisy fuzzy matches.
 */
object FuzzyMatcher {

    /** Returns the Damerau-Levenshtein distance; short-circuits when above [maxDistance]. */
    fun damerauLevenshtein(a: String, b: String, maxDistance: Int = Int.MAX_VALUE): Int {
        if (a == b) return 0
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m
        if (abs(m - n) > maxDistance) return maxDistance + 1

        var prevPrev = IntArray(n + 1)
        var prev = IntArray(n + 1) { it }
        var curr = IntArray(n + 1)

        for (i in 1..m) {
            curr[0] = i
            var rowMin = curr[0]
            val charA = a[i - 1]
            for (j in 1..n) {
                val charB = b[j - 1]
                val substitutionCost = if (charA == charB) 0 else 1
                var value = minOf(
                    prev[j] + 1, // deletion
                    curr[j - 1] + 1, // insertion
                    prev[j - 1] + substitutionCost, // substitution
                )
                if (i > 1 && j > 1 && charA == b[j - 2] && a[i - 2] == charB) {
                    // Transposition of two adjacent characters.
                    value = minOf(value, prevPrev[j - 2] + 1)
                }
                curr[j] = value
                if (value < rowMin) rowMin = value
            }
            if (rowMin > maxDistance) return maxDistance + 1
            val recycled = prevPrev
            prevPrev = prev
            prev = curr
            curr = recycled
        }
        return prev[n]
    }

    /**
     * Allowed edit distance for a query/target pair. Zero disables fuzzy matching (short queries
     * or length differences that are too large to be a plausible typo).
     */
    fun maxTypoDistance(queryLength: Int, targetLength: Int): Int {
        if (queryLength < 3 || targetLength < 2) return 0
        val allowed = when {
            queryLength <= 5 -> 1
            queryLength <= 9 -> 2
            else -> 2
        }
        return if (abs(queryLength - targetLength) > allowed) 0 else allowed
    }

    /** Edit-distance typo score, or null when not within the typo tolerance. */
    fun typoScore(
        query: String,
        target: String,
        baseScore: Int = 600,
        perEditPenalty: Int = 40,
    ): Int? {
        if (query.length < 3 || target.isEmpty()) return null
        val allowed = maxTypoDistance(query.length, target.length)
        if (allowed <= 0) return null
        val distance = damerauLevenshtein(query, target, allowed)
        if (distance !in 1..allowed) return null
        return (baseScore - (distance - 1) * perEditPenalty).coerceAtLeast(1)
    }

    /** Ordered subsequence score for plausible dropped characters, or null when too scattered. */
    fun subsequenceScore(
        query: String,
        target: String,
        baseScore: Int = 520,
        perGapPenalty: Int = 14,
    ): Int? {
        if (query.length < 3 || target.length <= query.length) return null
        var queryIndex = 0
        var firstMatch = -1
        var lastMatch = -1
        var previousMatch = -1
        var gapCount = 0

        for (targetIndex in target.indices) {
            if (queryIndex >= query.length) break
            if (target[targetIndex] == query[queryIndex]) {
                if (firstMatch == -1) firstMatch = targetIndex
                if (previousMatch != -1) gapCount += targetIndex - previousMatch - 1
                previousMatch = targetIndex
                lastMatch = targetIndex
                queryIndex++
            }
        }
        if (queryIndex != query.length) return null

        val span = lastMatch - firstMatch + 1
        if (span > query.length + 4) return null
        if (gapCount > query.length + 2) return null
        return (baseScore - gapCount * perGapPenalty).coerceAtLeast(baseScore / 2)
    }
}
