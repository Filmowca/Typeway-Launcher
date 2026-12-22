package com.typeway.launcher.search

import java.util.Locale

/** A local Contact row resolved from ContactsContract.CommonDataKinds.Phone. */
data class ContactEntry(
    val contactId: Long,
    val displayName: String,
    val phoneNumber: String,
    val photoUri: String? = null,
    val lookupUri: String? = null,
)

data class ContactMatch(
    val contact: ContactEntry,
    val score: Int,
)

/** Pure phone-number sanitization helpers for Call, SMS and WhatsApp actions. */
object ContactPhoneUtils {

    fun digitsOnly(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            if (ch.isDigit()) append(ch)
        }
    }

    /** Keeps digits and a leading '+' (if the first non-space character was '+'). */
    fun dialableNumber(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val digits = digitsOnly(trimmed)
        if (digits.isEmpty()) return ""
        return if (trimmed.startsWith("+")) "+$digits" else digits
    }

    fun telUri(raw: String): String? {
        val number = dialableNumber(raw)
        return if (number.isEmpty()) null else "tel:$number"
    }

    fun smsUri(raw: String): String? {
        val number = dialableNumber(raw)
        return if (number.isEmpty()) null else "smsto:$number"
    }

    fun whatsappUrl(raw: String): String? {
        val digits = digitsOnly(raw)
        if (digits.isEmpty()) return null
        return "https://api.whatsapp.com/send?phone=$digits"
    }
}

/**
 * Pure contact matcher using SearchNormalizer + FuzzyMatcher. Matches names (including Polish
 * diacritics, partial names, word prefixes, acronyms, typos) and phone digits. Returns up to
 * [limit] results only when the trimmed query has at least 2 characters.
 */
object ContactSearchLogic {

    const val MIN_QUERY_LENGTH = 2
    private const val SCORE_EXACT = 1000
    private const val SCORE_PREFIX = 900
    private const val SCORE_WORD_PREFIX = 820
    private const val SCORE_ACRONYM = 800
    private const val SCORE_PHONE_EXACT = 980
    private const val SCORE_PHONE_PREFIX = 880
    private const val SCORE_PHONE_CONTAINS = 720
    private const val SCORE_SUBSTRING = 650

    fun matchContacts(
        query: String,
        contacts: List<ContactEntry>,
        limit: Int = 4,
    ): List<ContactMatch> {
        val raw = query.trim()
        if (raw.length < MIN_QUERY_LENGTH || contacts.isEmpty() || limit <= 0) return emptyList()

        val normalizedQuery = SearchNormalizer.normalize(raw)
        if (normalizedQuery.isEmpty()) return emptyList()
        val compactQuery = normalizedQuery.filterNot { it.isWhitespace() }
        val fuzzyQuery = compactQuery.filter { it.isLetterOrDigit() }
        val queryTokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }
        val queryDigits = ContactPhoneUtils.digitsOnly(raw)

        return contacts.asSequence()
            .mapNotNull { contact ->
                val nameScore = scoreName(contact.displayName, normalizedQuery, compactQuery, fuzzyQuery, queryTokens)
                val phoneScore = scorePhone(contact.phoneNumber, queryDigits)
                val best = maxOf(nameScore, phoneScore)
                if (best > 0) ContactMatch(contact, best) else null
            }
            .sortedWith(
                compareByDescending<ContactMatch> { it.score }
                    .thenBy { it.contact.displayName.length }
                    .thenBy { SearchNormalizer.normalize(it.contact.displayName) }
                    .thenBy { it.contact.displayName }
                    .thenBy { it.contact.contactId },
            )
            .take(limit)
            .toList()
    }

    private fun scoreName(
        name: String,
        normalizedQuery: String,
        compactQuery: String,
        fuzzyQuery: String,
        queryTokens: List<String>,
    ): Int {
        val normalized = SearchNormalizer.normalize(name)
        if (normalized.isEmpty()) return 0
        val compact = normalized.filterNot { it.isWhitespace() }
        val tokens = SearchNormalizer.tokenize(name)
        val acronym = buildString(tokens.size) {
            for (token in tokens) if (token.isNotEmpty()) append(token[0])
        }

        val base = when {
            normalized == normalizedQuery || compact == compactQuery -> SCORE_EXACT
            normalized.startsWith(normalizedQuery) || compact.startsWith(compactQuery) -> SCORE_PREFIX
            tokensMatchPrefixes(tokens, queryTokens) -> SCORE_WORD_PREFIX
            acronym.isNotEmpty() && acronym == compactQuery -> SCORE_ACRONYM
            normalized.contains(normalizedQuery) || compact.contains(compactQuery) -> SCORE_SUBSTRING
            else -> 0
        }
        if (base > 0) return base
        if (fuzzyQuery.length < 3) return 0

        val fuzzyName = normalized.filter { it.isLetterOrDigit() }
        if (fuzzyName.isEmpty()) return 0
        var best = 0
        FuzzyMatcher.typoScore(fuzzyQuery, fuzzyName)?.let { best = maxOf(best, it) }
        FuzzyMatcher.subsequenceScore(fuzzyQuery, fuzzyName)?.let { best = maxOf(best, it) }
        if (queryTokens.size == 1) {
            for (token in tokens) {
                val fuzzyToken = token.filter { it.isLetterOrDigit() }
                if (fuzzyToken.isEmpty()) continue
                FuzzyMatcher.typoScore(fuzzyQuery, fuzzyToken)?.let { best = maxOf(best, it) }
                FuzzyMatcher.subsequenceScore(fuzzyQuery, fuzzyToken)?.let { best = maxOf(best, it) }
            }
        }
        return best
    }

    private fun scorePhone(phoneNumber: String, queryDigits: String): Int {
        if (queryDigits.length < 2) return 0
        val digits = ContactPhoneUtils.digitsOnly(phoneNumber)
        if (digits.isEmpty()) return 0
        return when {
            digits == queryDigits -> SCORE_PHONE_EXACT
            digits.startsWith(queryDigits) -> SCORE_PHONE_PREFIX
            digits.contains(queryDigits) -> SCORE_PHONE_CONTAINS
            else -> 0
        }
    }

    private fun tokensMatchPrefixes(tokens: List<String>, queryTokens: List<String>): Boolean {
        if (tokens.isEmpty() || queryTokens.isEmpty()) return false
        if (queryTokens.size == 1) {
            return tokens.any { it.startsWith(queryTokens[0]) }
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

    @Suppress("unused")
    private fun lower(text: String): String = text.lowercase(Locale.ROOT)
}
