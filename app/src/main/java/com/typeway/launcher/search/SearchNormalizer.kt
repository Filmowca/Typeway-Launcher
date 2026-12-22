package com.typeway.launcher.search

import java.text.Normalizer
import java.util.Locale

/**
 * Pure-Kotlin text normalization used by app search.
 *
 * - Lowercases with [Locale.ROOT].
 * - Strips Polish and common Latin diacritics: "Żabka" -> "zabka", "Łódź" -> "lodz".
 * - Collapses and trims whitespace.
 * - Splits labels into normalized tokens for word-prefix and acronym matching, including
 *   camel-case boundaries ("YouTube" -> ["you", "tube"]).
 */
object SearchNormalizer {

    // Letters that do not decompose to ASCII under Unicode NFD, or need explicit folding.
    private val SPECIAL_REPLACEMENTS: Map<Char, String> = mapOf(
        'ł' to "l",
        'đ' to "d",
        'ð' to "d",
        'ø' to "o",
        'ß' to "ss",
        'æ' to "ae",
        'œ' to "oe",
        'þ' to "th",
        'ı' to "i",
    )

    /**
     * Normalizes [raw] into a lowercase, diacritic-free, whitespace-collapsed string.
     * Returns an empty string for blank input.
     */
    fun normalize(raw: String): String {
        if (raw.isBlank()) return ""

        val lowered = raw.lowercase(Locale.ROOT)
        val out = StringBuilder(lowered.length)
        var pendingSpace = false

        fun appendSeparator() {
            if (out.isNotEmpty()) pendingSpace = true
        }

        fun appendText(text: String) {
            if (text.isEmpty()) return
            if (pendingSpace) {
                out.append(' ')
                pendingSpace = false
            }
            out.append(text)
        }

        for (ch in lowered) {
            // Fast path for ASCII (the common case for app labels): no Normalizer allocation.
            if (ch.code < 0x80) {
                if (ch.isWhitespace()) appendSeparator() else appendText(ch.toString())
                continue
            }

            if (isSeparator(ch)) {
                appendSeparator()
                continue
            }

            val special = SPECIAL_REPLACEMENTS[ch]
            if (special != null) {
                appendText(special)
                continue
            }

            // Decompose and drop combining marks (ą -> a + ogonek -> a, é -> e + acute -> e).
            val decomposed = Normalizer.normalize(ch.toString(), Normalizer.Form.NFD)
            for (part in decomposed) {
                if (isCombiningMark(part)) continue
                if (isSeparator(part)) {
                    appendSeparator()
                } else {
                    appendText(part.toString())
                }
            }
        }

        return out.toString()
    }

    /**
     * Splits [text] into normalized alphanumeric tokens. Boundaries are non-alphanumeric
     * characters and camel-case transitions ("YouTube" -> ["you", "tube"],
     * "VLCPlayer" -> ["vlc", "player"]).
     */
    fun tokenize(text: String): List<String> {
        if (text.isEmpty()) return emptyList()

        val tokens = ArrayList<String>()
        val current = StringBuilder()

        fun flush() {
            if (current.isNotEmpty()) {
                val normalized = normalize(current.toString())
                if (normalized.isNotEmpty()) tokens.add(normalized)
                current.setLength(0)
            }
        }

        for (index in text.indices) {
            val ch = text[index]
            if (!ch.isLetterOrDigit()) {
                flush()
                continue
            }

            if (current.isNotEmpty() && shouldSplitCamelCase(text, index)) {
                flush()
            }
            current.append(ch)
        }
        flush()

        return tokens
    }

    /**
     * Returns the acronym formed by the first letter of each normalized token.
     * Examples: "YouTube" -> "yt", "Google Maps" -> "gm".
     */
    fun initials(text: String): String {
        val tokens = tokenize(text)
        if (tokens.isEmpty()) return ""
        return buildString(tokens.size) {
            for (token in tokens) {
                if (token.isNotEmpty()) append(token[0])
            }
        }
    }

    private fun shouldSplitCamelCase(text: String, index: Int): Boolean {
        val current = text[index]
        if (!current.isUpperCase()) return false

        val previous = text[index - 1]
        if (previous.isLowerCase() || previous.isDigit()) return true

        // "VLCPlayer" -> split before 'P' (uppercase run followed by a lowercase letter).
        if (previous.isUpperCase()) {
            val next = text.getOrNull(index + 1)
            if (next != null && next.isLowerCase()) return true
        }
        return false
    }

    private fun isSeparator(ch: Char): Boolean =
        ch.isWhitespace() || Character.isSpaceChar(ch)

    private fun isCombiningMark(ch: Char): Boolean {
        val type = Character.getType(ch)
        return type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt() ||
            type == Character.ENCLOSING_MARK.toInt()
    }
}
