package com.typeway.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.typeway.launcher.search.SearchNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException

/** Custom comma-separated aliases/tags, display labels, custom icon overrides and hidden keys. */
@Serializable
data class AppCustomization(
    val schemaVersion: Int = 1,
    val aliases: Map<String, List<String>> = emptyMap(),
    val hiddenKeys: Set<String> = emptySet(),
    /** Optional per-app custom display label overrides (`componentKey -> displayLabel`). */
    val customLabels: Map<String, String> = emptyMap(),
    /** Optional per-app custom icon overrides (`componentKey -> "$packPackage/$drawableName"`). */
    val customIcons: Map<String, String> = emptyMap(),
)

object AppCustomizationCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(config: AppCustomization): String =
        json.encodeToString(AppCustomization.serializer(), config)

    fun decode(raw: String?): AppCustomization {
        if (raw.isNullOrBlank()) return AppCustomization()
        return runCatching { json.decodeFromString(AppCustomization.serializer(), raw) }
            .getOrElse { AppCustomization() }
    }

    /** Splits comma/semicolon separated input, trims, drops blanks and case/diacritic duplicates. */
    fun parseAliases(raw: String): List<String> {
        val seen = mutableSetOf<String>()
        val result = mutableListOf<String>()
        for (part in raw.split(',', ';')) {
            val clean = part.trim()
            if (clean.isEmpty()) continue
            val normalized = SearchNormalizer.normalize(clean)
            if (normalized.isEmpty()) continue
            if (seen.add(normalized)) result += clean
        }
        return result
    }
}

/** Pure customization operations (kept Android-free for unit testing). */
object AppCustomizationOps {

    fun aliasesFor(config: AppCustomization, componentKey: String): List<String> =
        config.aliases[componentKey].orEmpty()

    fun isHidden(config: AppCustomization, componentKey: String): Boolean =
        componentKey in config.hiddenKeys

    fun setAliases(
        config: AppCustomization,
        componentKey: String,
        aliases: List<String>,
    ): AppCustomization {
        if (componentKey.isBlank()) return config
        val cleaned = AppCustomizationCodec.parseAliases(aliases.joinToString(","))
        val updatedAliases = config.aliases.toMutableMap()
        if (cleaned.isEmpty()) {
            if (!updatedAliases.containsKey(componentKey)) return config
            updatedAliases.remove(componentKey)
        } else {
            if (updatedAliases[componentKey] == cleaned) return config
            updatedAliases[componentKey] = cleaned
        }
        return config.copy(aliases = updatedAliases)
    }

    fun hideApp(config: AppCustomization, componentKey: String): AppCustomization {
        if (componentKey.isBlank() || componentKey in config.hiddenKeys) return config
        return config.copy(hiddenKeys = config.hiddenKeys + componentKey)
    }

    fun unhideApp(config: AppCustomization, componentKey: String): AppCustomization {
        if (componentKey !in config.hiddenKeys) return config
        return config.copy(hiddenKeys = config.hiddenKeys - componentKey)
    }

    fun toggleHidden(config: AppCustomization, componentKey: String): AppCustomization =
        if (componentKey in config.hiddenKeys) unhideApp(config, componentKey) else hideApp(config, componentKey)

    fun customLabelFor(config: AppCustomization, componentKey: String): String? =
        config.customLabels[componentKey]?.trim()?.takeIf { it.isNotEmpty() }

    fun setCustomLabel(
        config: AppCustomization,
        componentKey: String,
        label: String?,
    ): AppCustomization {
        if (componentKey.isBlank()) return config
        val clean = label?.trim()?.take(60)?.takeIf { it.isNotEmpty() }
        val updated = config.customLabels.toMutableMap()
        if (clean == null) {
            if (!updated.containsKey(componentKey)) return config
            updated.remove(componentKey)
        } else {
            if (updated[componentKey] == clean) return config
            updated[componentKey] = clean
        }
        return config.copy(customLabels = updated)
    }

    fun customIconFor(config: AppCustomization, componentKey: String): Pair<String, String>? {
        val raw = config.customIcons[componentKey] ?: return null
        val slash = raw.indexOf('/')
        if (slash <= 0 || slash >= raw.lastIndex) return null
        val pack = raw.substring(0, slash).trim()
        val drawable = raw.substring(slash + 1).trim()
        return if (pack.isNotEmpty() && drawable.isNotEmpty()) pack to drawable else null
    }

    fun setCustomIcon(
        config: AppCustomization,
        componentKey: String,
        packPackage: String?,
        drawableName: String?,
    ): AppCustomization {
        if (componentKey.isBlank()) return config
        val updated = config.customIcons.toMutableMap()
        val p = packPackage?.trim().orEmpty()
        val d = drawableName?.trim().orEmpty()
        if (p.isEmpty() || d.isEmpty()) {
            if (!updated.containsKey(componentKey)) return config
            updated.remove(componentKey)
        } else {
            val encoded = "$p/$d"
            if (updated[componentKey] == encoded) return config
            updated[componentKey] = encoded
        }
        return config.copy(customIcons = updated)
    }

    fun setCustomIconSpec(
        config: AppCustomization,
        componentKey: String,
        spec: String?,
    ): AppCustomization {
        if (componentKey.isBlank()) return config
        val clean = spec?.trim()?.takeIf { it.isNotEmpty() }
        val updated = config.customIcons.toMutableMap()
        if (clean == null) {
            if (!updated.containsKey(componentKey)) return config
            updated.remove(componentKey)
        } else {
            if (updated[componentKey] == clean) return config
            updated[componentKey] = clean
        }
        return config.copy(customIcons = updated)
    }
}

// Dedicated local-only DataStore file for aliases/tags and hidden apps.
private val Context.typewayCustomizationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "typeway_app_customization",
)

class AppCustomizationRepository(context: Context) {

    private val dataStore = context.applicationContext.typewayCustomizationDataStore

    val customization: Flow<AppCustomization> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences -> AppCustomizationCodec.decode(preferences[Keys.CUSTOMIZATION_JSON]) }

    suspend fun update(transform: (AppCustomization) -> AppCustomization) {
        dataStore.edit { preferences ->
            val current = AppCustomizationCodec.decode(preferences[Keys.CUSTOMIZATION_JSON])
            val updated = transform(current)
            if (updated != current) {
                preferences[Keys.CUSTOMIZATION_JSON] = AppCustomizationCodec.encode(updated)
            }
        }
    }

    private object Keys {
        val CUSTOMIZATION_JSON = stringPreferencesKey("customization_json")
    }
}
