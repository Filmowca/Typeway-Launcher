package com.typeway.launcher.weather

import com.typeway.launcher.network.SimpleHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.util.Locale

/**
 * Clean weather provider abstraction. Built-in providers fetch over HTTPS; a future local
 * broadcast provider can implement the same interface without touching the UI or ViewModel.
 */
interface WeatherProvider {
    val mode: WeatherMode
    suspend fun fetchCurrent(location: WeatherLocation, nowMillis: Long): WeatherSnapshot
}

/** Open-Meteo: free, no API key, same backend family used by mi. Weather. */
class OpenMeteoProvider : WeatherProvider {

    override val mode: WeatherMode = WeatherMode.OPEN_METEO

    override suspend fun fetchCurrent(location: WeatherLocation, nowMillis: Long): WeatherSnapshot =
        withContext(Dispatchers.IO) {
            val url = buildString {
                append("https://api.open-meteo.com/v1/forecast")
                append("?latitude=").append(formatCoordinate(location.latitude))
                append("&longitude=").append(formatCoordinate(location.longitude))
                append("&current=temperature_2m,weather_code,is_day")
                append("&timezone=auto")
            }
            val body = SimpleHttpClient.get(url)
            val parsed = OpenMeteoParser.parseCurrent(body)
            WeatherSnapshot(
                temperatureC = parsed.temperatureC,
                condition = parsed.condition,
                isDay = parsed.isDay,
                source = mode,
                fetchedAtMillis = nowMillis,
                placeName = location.name,
                latitude = location.latitude,
                longitude = location.longitude,
            )
        }
}

/**
 * MET Norway Locationforecast 2.0 compact. Every request sends the compliant
 * `User-Agent: TypewayLauncher/0.11.0 (https://github.com/Filmowca/typeway-launcher)` header via
 * [SimpleHttpClient].
 */
class MetNorwayProvider : WeatherProvider {

    override val mode: WeatherMode = WeatherMode.MET_NORWAY

    override suspend fun fetchCurrent(location: WeatherLocation, nowMillis: Long): WeatherSnapshot =
        withContext(Dispatchers.IO) {
            val url = buildString {
                append("https://api.met.no/weatherapi/locationforecast/2.0/compact")
                append("?lat=").append(formatCoordinate(location.latitude))
                append("&lon=").append(formatCoordinate(location.longitude))
            }
            val headers = mapOf(
                "User-Agent" to SimpleHttpClient.USER_AGENT,
                "Accept" to "application/json",
            )
            val body = SimpleHttpClient.get(url, headers = headers)
            val parsed = MetNorwayParser.parseCurrent(body)
            WeatherSnapshot(
                temperatureC = parsed.temperatureC,
                condition = parsed.condition,
                isDay = parsed.isDay,
                source = mode,
                fetchedAtMillis = nowMillis,
                placeName = location.name,
                latitude = location.latitude,
                longitude = location.longitude,
            )
        }
}

object WeatherProviders {
    fun create(mode: WeatherMode): WeatherProvider? = when (mode) {
        WeatherMode.OPEN_METEO -> OpenMeteoProvider()
        WeatherMode.MET_NORWAY -> MetNorwayProvider()
        WeatherMode.OFF, WeatherMode.WIDGET_ONLY -> null
    }
}

/** Manual city search using the Open-Meteo geocoding API (no location permission required). */
suspend fun geocodeCity(query: String, languageCode: String): List<WeatherPlace> =
    withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        val language = if (languageCode.lowercase(Locale.ROOT).startsWith("pl")) "pl" else "en"
        val encoded = URLEncoder.encode(trimmed, Charsets.UTF_8.name())
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=5&language=$language&format=json"
        val body = SimpleHttpClient.get(url)
        OpenMeteoParser.parseGeocoding(body)
    }

internal fun formatCoordinate(value: Double): String =
    String.format(Locale.US, "%.4f", value)
