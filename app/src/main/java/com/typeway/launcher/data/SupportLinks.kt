package com.typeway.launcher.data

import java.util.Locale

enum class SupportLinkKind {
    SUPPI,
    KOFI,
}

/** Pure support-link catalogue and locale-aware ordering (Polish prefers Suppi.pl first). */
object SupportLinks {
    const val SUPPI_URL = "https://suppi.pl/filmowca"
    const val KOFI_URL = "https://ko-fi.com/filmowca"

    fun orderedForLanguage(language: String): List<SupportLinkKind> {
        val normalized = language.trim().lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')
        return if (normalized == "pl") {
            listOf(SupportLinkKind.SUPPI, SupportLinkKind.KOFI)
        } else {
            listOf(SupportLinkKind.KOFI, SupportLinkKind.SUPPI)
        }
    }

    fun orderedForLocale(locale: Locale = Locale.getDefault()): List<SupportLinkKind> =
        orderedForLanguage(locale.language)

    fun url(kind: SupportLinkKind): String = when (kind) {
        SupportLinkKind.SUPPI -> SUPPI_URL
        SupportLinkKind.KOFI -> KOFI_URL
    }
}
