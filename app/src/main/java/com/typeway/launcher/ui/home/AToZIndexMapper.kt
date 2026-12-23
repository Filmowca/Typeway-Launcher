package com.typeway.launcher.ui.home

import com.typeway.launcher.search.SearchNormalizer
import kotlin.math.abs
import java.util.Locale

/**
 * Pure mapping helpers for the A–Z drawer's alphabet rail.
 *
 * The rail always shows the full A–Z alphabet (plus `#` when needed for digits/symbols), while
 * the drawer only has section headers for installed apps. Touches over letters with no installed
 * apps snap to the nearest available section header.
 */
object AToZIndexMapper {

    const val OTHER_SECTION = "#"
    const val BOTTOM_SECTION = "★"

    val alphabet: List<String> = ('A'..'Z').map { it.toString() }

    /**
     * Letters shown on the rail: full A–Z, optional `#` for digits/symbols, and an optional
     * bottom-section anchor (★) shown at the very bottom below Z for Recently Installed / Most Used.
     */
    fun railLetters(
        includeOther: Boolean,
        includeBottomSection: Boolean = false,
    ): List<String> = buildList {
        addAll(alphabet)
        if (includeOther) add(OTHER_SECTION)
        if (includeBottomSection) add(BOTTOM_SECTION)
    }

    /** Converts a vertical touch fraction in `0f..1f` into the corresponding rail letter. */
    fun letterAtFraction(fraction: Float, letters: List<String> = alphabet): String {
        if (letters.isEmpty()) return "#"
        val clamped = if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
        val index = (clamped * letters.size).toInt().coerceIn(0, letters.lastIndex)
        return letters[index]
    }

    /** Converts a local Y coordinate inside a rail of [heightPx] into the corresponding letter. */
    fun letterAtY(y: Float, heightPx: Float, letters: List<String> = alphabet): String {
        if (letters.isEmpty()) return "#"
        if (heightPx <= 0f) return letters.first()
        return letterAtFraction(y / heightPx, letters)
    }

    /**
     * Resolves [requestedLetter] to the nearest section letter present in [availableLetters].
     * On equal distance the following section is preferred so dragging downwards advances
     * naturally. Returns null when there are no sections at all.
     */
    fun nearestSectionLetter(
        requestedLetter: String,
        availableLetters: List<String>,
        fullOrder: List<String> = alphabet,
    ): String? {
        if (availableLetters.isEmpty()) return null
        if (requestedLetter in availableLetters) return requestedLetter

        val order = buildList {
            addAll(fullOrder)
            if (OTHER_SECTION !in this) {
                val bottomIndex = indexOf(BOTTOM_SECTION)
                if (bottomIndex >= 0) add(bottomIndex, OTHER_SECTION) else add(OTHER_SECTION)
            }
            if (BOTTOM_SECTION !in this && requestedLetter == BOTTOM_SECTION) add(BOTTOM_SECTION)
        }
        val requestedIndex = order.indexOf(requestedLetter).let { if (it < 0) order.lastIndex else it }
        return availableLetters.minWithOrNull(
            compareBy<String>(
                { candidate ->
                    val index = order.indexOf(candidate).let { if (it < 0) order.lastIndex else it }
                    abs(index - requestedIndex)
                },
                { candidate ->
                    val index = order.indexOf(candidate).let { if (it < 0) order.lastIndex else it }
                    if (index >= requestedIndex) 0 else 1
                },
            ),
        )
    }

    /** Maps an app label to its drawer section: normalized A–Z letter, or `#` for digits/symbols. */
    fun sectionLetter(label: String): String {
        val normalized = SearchNormalizer.normalize(label).trim()
        val first = normalized.firstOrNull() ?: return "#"
        val upper = first.uppercase(Locale.ROOT)
        return if (upper.length == 1 && upper[0] in 'A'..'Z') upper else "#"
    }
}
