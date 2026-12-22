package com.typeway.launcher.search

/** Pure secret-phrase matching for quick hidden-apps access. */
object HiddenAppsAccess {
    /** True only when the trimmed query equals the configured non-blank secret phrase. */
    fun matchesSecretPhrase(query: String, secretPhrase: String): Boolean {
        val phrase = secretPhrase.trim()
        if (phrase.isEmpty()) return false
        return query.trim().equals(phrase, ignoreCase = true)
    }

    /** Hidden-apps quick access is enabled only while a non-blank phrase is configured. */
    fun isEnabled(secretPhrase: String): Boolean = secretPhrase.trim().isNotEmpty()
}
