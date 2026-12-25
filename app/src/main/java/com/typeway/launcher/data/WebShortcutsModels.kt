package com.typeway.launcher.data

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI
import java.util.Locale

const val WEB_SHORTCUTS_SCHEMA_VERSION = 1

/**
 * User-created browser/web app shortcut stored locally on-device.
 * [browserPackage] is optional; null opens the system default browser.
 */
@Immutable
@Serializable
data class CustomWebShortcut(
    val id: String,
    val label: String,
    val url: String,
    val browserPackage: String? = null,
    val createdAtEpochMs: Long = 0L,
)

/**
 * Optional local metadata for an OS-pinned shortcut (e.g. from Chrome/Firefox/Samsung Internet
 * "Add to Home screen" via CONFIRM_PIN_SHORTCUT) so user-edited labels survive restarts.
 */
@Immutable
@Serializable
data class PinnedShortcutRecord(
    val packageName: String,
    val shortcutId: String,
    val customLabel: String? = null,
    val userSerialNumber: Long = ComponentKeys.PRIMARY_USER_SERIAL_NUMBER,
    val pinnedAtEpochMs: Long = 0L,
)

@Immutable
@Serializable
data class WebShortcutsData(
    val schemaVersion: Int = WEB_SHORTCUTS_SCHEMA_VERSION,
    val webShortcuts: List<CustomWebShortcut> = emptyList(),
    val pinnedShortcuts: List<PinnedShortcutRecord> = emptyList(),
)

/** JSON codec for [WebShortcutsData]. Never throws on corrupt input. */
object WebShortcutsCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(data: WebShortcutsData): String =
        json.encodeToString(WebShortcutsData.serializer(), data)

    fun decode(raw: String?): WebShortcutsData {
        if (raw.isNullOrBlank()) return WebShortcutsData()
        return runCatching {
            json.decodeFromString(WebShortcutsData.serializer(), raw)
        }.getOrElse { WebShortcutsData() }
    }
}

/**
 * Pure URL normalization, validation, and component-key helpers for browser/web shortcuts.
 * Kept free of Android framework classes so every rule can be tested on the JVM.
 */
object WebShortcutUrlUtils {

    private const val WEB_PREFIX = "web:"
    private const val PINNED_PREFIX = "pinned:"
    private val ALLOWED_SCHEMES = setOf("http", "https")

    fun webComponentKey(shortcutId: String): String = "$WEB_PREFIX${shortcutId.trim()}"

    fun parseWebShortcutId(componentKey: String): String? =
        if (componentKey.startsWith(WEB_PREFIX)) {
            componentKey.removePrefix(WEB_PREFIX).takeIf { it.isNotBlank() }
        } else {
            null
        }

    fun pinnedComponentKey(
        packageName: String,
        shortcutId: String,
        userSerialNumber: Long = ComponentKeys.PRIMARY_USER_SERIAL_NUMBER,
    ): String {
        val base = "$PINNED_PREFIX$packageName/$shortcutId"
        return ComponentKeys.forComponent(base, userSerialNumber)
    }

    fun isWebOrPinnedKey(componentKey: String): Boolean =
        componentKey.startsWith(WEB_PREFIX) || componentKey.startsWith(PINNED_PREFIX)

    /**
     * Normalizes a user-entered URL into a safe `http://` or `https://` URL, prepending `https://`
     * when no scheme is present. Rejects blank inputs, whitespace inside hosts, and non-HTTP(S)
     * schemes (e.g. `javascript:`, `file:`, `content:`, `intent:`).
     */
    fun normalizeUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.any { it.isWhitespace() || it == '\u0000' }) return null

        val schemeSeparator = trimmed.indexOf("://")
        val colonIndex = trimmed.indexOf(':')
        // Reject explicit non-hierarchical schemes like javascript:alert(1) or data:text/html
        if (schemeSeparator < 0 && colonIndex > 0) {
            val beforeColon = trimmed.substring(0, colonIndex)
            val afterColon = trimmed.substring(colonIndex + 1)
            val looksLikeHostPort = beforeColon.contains('.') ||
                beforeColon.equals("localhost", ignoreCase = true) ||
                afterColon.takeWhile { it != '/' }.all { it.isDigit() }
            if (!looksLikeHostPort) return null
        }

        val withScheme = if (schemeSeparator >= 0) {
            val rawScheme = trimmed.substring(0, schemeSeparator).lowercase(Locale.ROOT)
            if (rawScheme !in ALLOWED_SCHEMES) return null
            rawScheme + trimmed.substring(schemeSeparator)
        } else {
            "https://$trimmed"
        }

        val parsed = runCatching { URI(withScheme) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme !in ALLOWED_SCHEMES) return null

        val host = parsed.host?.trim()?.takeIf { it.isNotEmpty() }
            ?: extractAuthorityHost(parsed.rawAuthority)
            ?: return null
        if (!isPlausibleHost(host)) return null

        return parsed.toASCIIString().takeIf { it.isNotBlank() } ?: withScheme
    }

    /** Clean domain label without `www.` for subtitles and search aliases (e.g. `youtube.com`). */
    fun extractDisplayHost(url: String): String {
        val normalized = normalizeUrl(url) ?: url.trim()
        val parsed = runCatching { URI(normalized) }.getOrNull()
        val rawHost = parsed?.host?.takeIf { it.isNotBlank() }
            ?: extractAuthorityHost(parsed?.rawAuthority)
            ?: normalized
                .substringAfter("://", normalized)
                .substringBefore('/')
                .substringBefore('?')
                .substringBefore('#')
                .substringBefore(':')
        return rawHost.trim().removePrefix("www.").removePrefix("WWW.").lowercase(Locale.ROOT)
    }

    /** Suggests a clean human-readable title when the user leaves the label blank. */
    fun suggestLabel(rawLabel: String, url: String): String {
        val clean = rawLabel.trim()
        if (clean.isNotEmpty()) return clean
        val host = extractDisplayHost(url)
        if (host.isEmpty()) return url.trim()
        return host.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }
    }

    private fun extractAuthorityHost(authority: String?): String? {
        if (authority.isNullOrBlank()) return null
        val withoutUser = authority.substringAfter('@', authority)
        val host = if (withoutUser.startsWith("[")) {
            withoutUser.substringBefore(']') + "]"
        } else {
            withoutUser.substringBefore(':')
        }
        return host.trim().takeIf { it.isNotEmpty() }
    }

    private fun isPlausibleHost(host: String): Boolean {
        if (host.equals("localhost", ignoreCase = true)) return true
        if (host.startsWith("[") && host.endsWith("]") && host.contains(':')) return true
        // Standard domain or IPv4 needs at least one dot and non-empty labels around dots.
        if (!host.contains('.')) return false
        val parts = host.split('.')
        return parts.size >= 2 && parts.all { part ->
            part.isNotEmpty() && !part.startsWith('-') && !part.endsWith('-')
        }
    }
}
