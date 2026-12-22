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
import kotlin.math.ln
import kotlin.math.pow

/** Local launch statistics for one app component. */
@Serializable
data class AppUsage(
    val launchCount: Int = 0,
    val lastLaunchEpochMs: Long = 0L,
)

/** Optional query -> chosen app history; stored locally and cleared with usage history. */
@Serializable
data class QueryPick(
    val query: String,
    val componentKey: String,
    val epochMs: Long,
)

@Serializable
data class UsageData(
    val schemaVersion: Int = 1,
    val usage: Map<String, AppUsage> = emptyMap(),
    val recentPicks: List<QueryPick> = emptyList(),
)

object UsageCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(data: UsageData): String = json.encodeToString(UsageData.serializer(), data)

    fun decode(raw: String?): UsageData {
        if (raw.isNullOrBlank()) return UsageData()
        return runCatching { json.decodeFromString(UsageData.serializer(), raw) }.getOrElse { UsageData() }
    }
}

/**
 * Pure time-decayed frecency math. Launch frequency is logarithmic (saturating at 20 launches)
 * and decays with a 14-day half-life from the last launch. Recent query-specific picks add a
 * smaller 7-day half-life boost, capped so exact matches are never outranked by noise.
 */
object FrecencyCalculator {

    const val MAX_BONUS = 75.0
    private const val DAY_MS = 24.0 * 60.0 * 60.0 * 1000.0
    private const val LAUNCH_HALF_LIFE_DAYS = 14.0
    private const val PICK_HALF_LIFE_DAYS = 7.0
    private const val MAX_PICK_BOOST = 25.0
    private val FREQUENCY_SATURATION = ln(1.0 + 20.0)

    fun bonus(usage: AppUsage?, nowMillis: Long): Double {
        if (usage == null || usage.launchCount <= 0 || usage.lastLaunchEpochMs <= 0L) return 0.0
        val ageDays = (nowMillis - usage.lastLaunchEpochMs).coerceAtLeast(0L) / DAY_MS
        val decay = 0.5.pow(ageDays / LAUNCH_HALF_LIFE_DAYS)
        val frequency = (ln(1.0 + usage.launchCount) / FREQUENCY_SATURATION).coerceIn(0.0, 1.0)
        return (MAX_BONUS * frequency * decay).coerceIn(0.0, MAX_BONUS)
    }

    fun bonuses(
        data: UsageData,
        nowMillis: Long,
        normalizedQuery: String = "",
    ): Map<String, Double> {
        val result = mutableMapOf<String, Double>()
        for ((key, usage) in data.usage) {
            val value = bonus(usage, nowMillis)
            if (value > 0.0) result[key] = value
        }

        if (normalizedQuery.isNotBlank()) {
            val pickBonuses = mutableMapOf<String, Double>()
            for (pick in data.recentPicks) {
                if (pick.query.length < 2) continue
                val relevant = normalizedQuery.startsWith(pick.query) || pick.query.startsWith(normalizedQuery)
                if (!relevant) continue
                val ageDays = (nowMillis - pick.epochMs).coerceAtLeast(0L) / DAY_MS
                val decay = 0.5.pow(ageDays / PICK_HALF_LIFE_DAYS)
                val contribution = MAX_PICK_BOOST * decay
                pickBonuses[pick.componentKey] = (pickBonuses[pick.componentKey] ?: 0.0) + contribution
            }
            for ((key, extra) in pickBonuses) {
                val combined = (result[key] ?: 0.0) + extra
                result[key] = combined.coerceIn(0.0, MAX_BONUS)
            }
        }
        return result
    }
}

// Dedicated local-only DataStore file for launch usage / frecency.
private val Context.typewayUsageDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "typeway_usage",
)

class UsageRepository(context: Context) {

    private val dataStore = context.applicationContext.typewayUsageDataStore

    val usageData: Flow<UsageData> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences -> UsageCodec.decode(preferences[Keys.USAGE_JSON]) }

    suspend fun recordLaunch(
        componentKey: String,
        query: String?,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        dataStore.edit { preferences ->
            val current = UsageCodec.decode(preferences[Keys.USAGE_JSON])
            val existing = current.usage[componentKey] ?: AppUsage()
            val updatedUsage = current.usage.toMutableMap().apply {
                put(
                    componentKey,
                    existing.copy(
                        launchCount = (existing.launchCount + 1).coerceAtLeast(1),
                        lastLaunchEpochMs = nowMillis,
                    ),
                )
            }

            val normalizedQuery = query?.let { SearchNormalizer.normalize(it) }?.takeIf { it.isNotBlank() }
            val updatedPicks = if (normalizedQuery != null) {
                (listOf(QueryPick(normalizedQuery, componentKey, nowMillis)) +
                    current.recentPicks.filterNot {
                        it.query == normalizedQuery && it.componentKey == componentKey
                    }).take(MAX_RECENT_PICKS)
            } else {
                current.recentPicks
            }

            preferences[Keys.USAGE_JSON] = UsageCodec.encode(
                current.copy(
                    usage = updatedUsage,
                    recentPicks = updatedPicks,
                ),
            )
        }
    }

    suspend fun clearHistory() {
        dataStore.edit { preferences -> preferences.remove(Keys.USAGE_JSON) }
    }

    /** Replaces local usage data (used by Backup & Restore when usage stats are included). */
    suspend fun replaceData(data: UsageData) {
        dataStore.edit { preferences ->
            if (data.usage.isEmpty() && data.recentPicks.isEmpty()) {
                preferences.remove(Keys.USAGE_JSON)
            } else {
                preferences[Keys.USAGE_JSON] = UsageCodec.encode(data)
            }
        }
    }

    private object Keys {
        val USAGE_JSON = stringPreferencesKey("usage_json")
    }

    private companion object {
        const val MAX_RECENT_PICKS = 40
    }
}
