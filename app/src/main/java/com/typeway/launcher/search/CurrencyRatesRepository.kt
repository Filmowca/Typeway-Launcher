package com.typeway.launcher.search

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.typeway.launcher.network.SimpleHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException

/** Cached ECB reference exchange rates (via Frankfurter API, base EUR). Stored locally only. */
@Serializable
data class CurrencyRatesSnapshot(
    val base: String = "EUR",
    val rates: Map<String, Double> = emptyMap(),
    val fetchedAtEpochMs: Long = 0L,
)

/** Pure JVM-testable parser and currency converter using EUR-based rate maps. */
object CurrencyRatesParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parseFrankfurterJson(raw: String, fetchedAtEpochMs: Long): CurrencyRatesSnapshot? {
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return null
        val base = root["base"]?.jsonPrimitive?.content?.uppercase() ?: "EUR"
        val ratesObj = root["rates"] as? JsonObject ?: return null
        val map = LinkedHashMap<String, Double>()
        map[base] = 1.0
        for ((code, value) in ratesObj) {
            val rate = value.jsonPrimitive.doubleOrNull ?: continue
            if (rate > 0.0 && rate.isFinite()) {
                map[code.uppercase()] = rate
            }
        }
        return if (map.size > 1) {
            CurrencyRatesSnapshot(base = base, rates = map, fetchedAtEpochMs = fetchedAtEpochMs)
        } else {
            null
        }
    }

    /** Maps common currency symbols and colloquial abbreviations to ISO-4217 3-letter codes. */
    fun normalizeCurrencyCode(token: String): String? {
        val clean = token.trim().lowercase()
        return when (clean) {
            "pln", "zł", "zl", "zloty", "złoty" -> "PLN"
            "eur", "€", "euro" -> "EUR"
            "usd", "$", "dolar", "dolary", "dollar", "dollars" -> "USD"
            "gbp", "£", "funt", "funty", "pound", "pounds" -> "GBP"
            "chf", "frank", "franki", "franc" -> "CHF"
            "jpy", "¥", "jen", "yen" -> "JPY"
            "czk", "korona", "kc", "kč" -> "CZK"
            "nok", "sek", "dkk", "cad", "aud", "nzd", "huf", "ron", "bgn", "try", "inr", "cny", "krw", "brl", "mxn", "sgd", "hkd", "ils", "zar", "thb", "php", "myr", "idr", "isk" ->
                clean.uppercase()
            else -> null
        }
    }

    fun convert(
        amount: Double,
        fromCode: String,
        toCode: String,
        snapshot: CurrencyRatesSnapshot,
    ): Double? {
        if (!amount.isFinite()) return null
        if (fromCode == toCode) return amount
        val fromRate = if (fromCode == snapshot.base) 1.0 else snapshot.rates[fromCode] ?: return null
        val toRate = if (toCode == snapshot.base) 1.0 else snapshot.rates[toCode] ?: return null
        if (fromRate <= 0.0 || toRate <= 0.0) return null
        return (amount / fromRate) * toRate
    }
}

private val Context.typewayCurrencyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "typeway_currency_rates",
)

/**
 * Opt-in, 12-hour cached ECB currency rates repository.
 * Makes ZERO network calls unless [refreshIfStale] is explicitly invoked while the user has
 * enabled `currencyConversionEnabled` in Settings.
 */
class CurrencyRatesRepository(context: Context) {

    private val dataStore = context.applicationContext.typewayCurrencyDataStore
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val snapshot: Flow<CurrencyRatesSnapshot?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            prefs[Keys.RATES_JSON]?.let { raw ->
                runCatching { json.decodeFromString(CurrencyRatesSnapshot.serializer(), raw) }.getOrNull()
            }
        }

    suspend fun refreshIfStale(force: Boolean = false, nowMs: Long = System.currentTimeMillis()): CurrencyRatesSnapshot? {
        val cached = snapshot.first()
        if (!force && cached != null && cached.rates.size > 1 && (nowMs - cached.fetchedAtEpochMs) < REFRESH_TTL_MS) {
            return cached
        }
        val body = withContext(Dispatchers.IO) {
            FRANKFURTER_ENDPOINTS.firstNotNullOfOrNull { url ->
                runCatching { SimpleHttpClient.get(url) }.getOrNull()
            }
        } ?: return cached
        val parsed = CurrencyRatesParser.parseFrankfurterJson(body, nowMs) ?: return cached
        dataStore.edit { prefs ->
            prefs[Keys.RATES_JSON] = json.encodeToString(CurrencyRatesSnapshot.serializer(), parsed)
        }
        return parsed
    }

    private object Keys {
        val RATES_JSON = stringPreferencesKey("currency_rates_json")
    }

    companion object {
        private val FRANKFURTER_ENDPOINTS = listOf(
            "https://api.frankfurter.dev/v1/latest?base=EUR",
            "https://api.frankfurter.app/latest?from=EUR",
        )
        private const val REFRESH_TTL_MS = 12L * 60L * 60L * 1000L
    }
}
