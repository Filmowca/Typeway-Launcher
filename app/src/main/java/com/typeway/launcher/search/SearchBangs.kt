package com.typeway.launcher.search

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.URLEncoder
import java.util.UUID

/**
 * User-defined or built-in search bang (e.g. `!yt lo-fi`, `!w kraków`, `!a ładowarka`).
 * [prefix] is stored normalized lowercase without the leading `!` (e.g. `"yt"`).
 * [urlTemplate] uses `%s` (or `{query}`) as the placeholder for the URL-encoded query.
 */
@Immutable
@Serializable
data class CustomSearchBang(
    val id: String,
    val prefix: String,
    val name: String,
    val urlTemplate: String,
)

@Immutable
data class ResolvedSearchBang(
    val prefix: String,
    val name: String,
    val query: String,
    val url: String,
    val isCustom: Boolean,
)

@Serializable
data class CustomSearchBangsData(
    val schemaVersion: Int = 1,
    val bangs: List<CustomSearchBang> = emptyList(),
)

/** Pure JVM-testable search bang definitions and parser. */
object SearchBangParser {

    val BUILT_IN_BANGS: List<CustomSearchBang> = listOf(
        CustomSearchBang("builtin_yt", "yt", "YouTube", "https://www.youtube.com/results?search_query=%s"),
        CustomSearchBang("builtin_w", "w", "Wikipedia", "https://en.wikipedia.org/wiki/Special:Search?search=%s"),
        CustomSearchBang("builtin_wpl", "wpl", "Wikipedia PL", "https://pl.wikipedia.org/wiki/Special:Search?search=%s"),
        CustomSearchBang("builtin_m", "m", "Maps", "https://www.google.com/maps/search/?api=1&query=%s"),
        CustomSearchBang("builtin_g", "g", "Google", "https://www.google.com/search?q=%s"),
        CustomSearchBang("builtin_ddg", "ddg", "DuckDuckGo", "https://duckduckgo.com/?q=%s"),
        CustomSearchBang("builtin_a", "a", "Allegro", "https://allegro.pl/listing?string=%s"),
        CustomSearchBang("builtin_amz", "amz", "Amazon", "https://www.amazon.com/s?k=%s"),
        CustomSearchBang("builtin_gh", "gh", "GitHub", "https://github.com/search?q=%s"),
        CustomSearchBang("builtin_r", "r", "Reddit", "https://www.reddit.com/search/?q=%s"),
        CustomSearchBang("builtin_play", "play", "Play Store", "https://play.google.com/store/search?q=%s&c=apps"),
        CustomSearchBang("builtin_tr", "tr", "Translate", "https://translate.google.com/?sl=auto&tl=en&text=%s"),
    )

    fun normalizePrefix(raw: String): String =
        raw.trim().removePrefix("!").trim().lowercase().filter { it.isLetterOrDigit() || it == '_' || it == '-' }

    fun normalizeUrlTemplate(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
        val scheme = withScheme.substringBefore("://").lowercase()
        if (scheme != "https" && scheme != "http") return null
        return if ("%s" in withScheme || "{query}" in withScheme) {
            withScheme.replace("{query}", "%s")
        } else {
            "$withScheme%s"
        }
    }

    /**
     * Matches `!prefix <query>` (also allows trailing `!prefix` like `kotlin !gh`).
     * Custom bangs override built-in bangs with the same prefix.
     */
    fun parse(
        input: String,
        customBangs: List<CustomSearchBang> = emptyList(),
    ): ResolvedSearchBang? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null

        val allBangsByPrefix = LinkedHashMap<String, Pair<CustomSearchBang, Boolean>>()
        for (b in BUILT_IN_BANGS) allBangsByPrefix[b.prefix.lowercase()] = b to false
        for (b in customBangs) {
            val cleanPrefix = normalizePrefix(b.prefix)
            if (cleanPrefix.isNotEmpty()) {
                allBangsByPrefix[cleanPrefix] = b to true
            }
        }

        // Case 1: Leading bang "!yt lo-fi"
        if (trimmed.startsWith("!")) {
            val spaceIdx = trimmed.indexOfFirst { it.isWhitespace() }
            if (spaceIdx <= 1) return null
            val prefix = normalizePrefix(trimmed.substring(1, spaceIdx))
            val query = trimmed.substring(spaceIdx + 1).trim()
            if (prefix.isEmpty() || query.isEmpty()) return null
            val match = allBangsByPrefix[prefix] ?: return null
            return buildResolved(match.first, match.second, query)
        }

        // Case 2: Trailing bang "lo-fi !yt"
        val lastSpace = trimmed.lastIndexOf(' ')
        if (lastSpace > 0 && trimmed.getOrNull(lastSpace + 1) == '!') {
            val prefix = normalizePrefix(trimmed.substring(lastSpace + 2))
            val query = trimmed.substring(0, lastSpace).trim()
            if (prefix.isEmpty() || query.isEmpty()) return null
            val match = allBangsByPrefix[prefix] ?: return null
            return buildResolved(match.first, match.second, query)
        }

        return null
    }

    private fun buildResolved(
        bang: CustomSearchBang,
        isCustom: Boolean,
        query: String,
    ): ResolvedSearchBang? {
        val template = normalizeUrlTemplate(bang.urlTemplate) ?: return null
        val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
        val url = template.replace("%s", encoded)
        return ResolvedSearchBang(
            prefix = normalizePrefix(bang.prefix),
            name = bang.name.ifBlank { bang.prefix },
            query = query,
            url = url,
            isCustom = isCustom,
        )
    }
}

object CustomSearchBangsCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(data: CustomSearchBangsData): String =
        json.encodeToString(CustomSearchBangsData.serializer(), data)

    fun decode(raw: String?): CustomSearchBangsData {
        if (raw.isNullOrBlank()) return CustomSearchBangsData()
        return runCatching { json.decodeFromString(CustomSearchBangsData.serializer(), raw) }
            .getOrElse { CustomSearchBangsData() }
    }
}

private val Context.typewaySearchBangsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "typeway_search_bangs",
)

class CustomSearchBangsRepository(context: Context) {

    private val dataStore = context.applicationContext.typewaySearchBangsDataStore

    val customBangs: Flow<List<CustomSearchBang>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> CustomSearchBangsCodec.decode(prefs[Keys.BANGS_JSON]).bangs }

    suspend fun upsert(
        prefix: String,
        name: String,
        urlTemplate: String,
        existingId: String? = null,
    ): Boolean {
        val cleanPrefix = SearchBangParser.normalizePrefix(prefix)
        val cleanTemplate = SearchBangParser.normalizeUrlTemplate(urlTemplate) ?: return false
        if (cleanPrefix.isEmpty()) return false
        val cleanName = name.trim().ifEmpty { "!$cleanPrefix" }
        dataStore.edit { prefs ->
            val current = CustomSearchBangsCodec.decode(prefs[Keys.BANGS_JSON]).bangs
            val id = existingId ?: UUID.randomUUID().toString()
            val entry = CustomSearchBang(
                id = id,
                prefix = cleanPrefix,
                name = cleanName,
                urlTemplate = cleanTemplate,
            )
            val filtered = current.filterNot { it.id == id || it.prefix.equals(cleanPrefix, ignoreCase = true) }
            prefs[Keys.BANGS_JSON] = CustomSearchBangsCodec.encode(
                CustomSearchBangsData(bangs = filtered + entry),
            )
        }
        return true
    }

    suspend fun remove(id: String) {
        dataStore.edit { prefs ->
            val current = CustomSearchBangsCodec.decode(prefs[Keys.BANGS_JSON]).bangs
            val updated = current.filterNot { it.id == id }
            if (updated.size != current.size) {
                prefs[Keys.BANGS_JSON] = CustomSearchBangsCodec.encode(CustomSearchBangsData(bangs = updated))
            }
        }
    }

    suspend fun replaceAll(bangs: List<CustomSearchBang>) {
        dataStore.edit { prefs ->
            val clean = bangs.mapNotNull { b ->
                val p = SearchBangParser.normalizePrefix(b.prefix)
                val t = SearchBangParser.normalizeUrlTemplate(b.urlTemplate)
                if (p.isEmpty() || t == null) null else b.copy(prefix = p, urlTemplate = t)
            }
            prefs[Keys.BANGS_JSON] = CustomSearchBangsCodec.encode(CustomSearchBangsData(bangs = clean))
        }
    }

    private object Keys {
        val BANGS_JSON = stringPreferencesKey("custom_search_bangs_json")
    }
}
