package com.typeway.launcher.weather

import kotlinx.serialization.Serializable

/** Weather source selected in Settings. OFF makes zero network calls. */
@Serializable
enum class WeatherMode {
    OFF,
    OPEN_METEO,
    MET_NORWAY,
    WIDGET_ONLY,
}

/** Unified weather condition used for icons and localized descriptions. */
@Serializable
enum class WeatherCondition {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    HEAVY_RAIN,
    SLEET,
    SNOW,
    THUNDERSTORM,
    WINDY,
    UNKNOWN,
}

/** A manually selected city resolved through Open-Meteo geocoding. */
@Serializable
data class WeatherPlace(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null,
) {
    val displayName: String
        get() = listOfNotNull(
            name,
            admin1?.takeIf { it.isNotBlank() && it != name },
            country?.takeIf { it.isNotBlank() && it != name },
        ).distinct().joinToString(", ")
}

/** Unified current weather snapshot, also used as the cached DataStore payload. */
@Serializable
data class WeatherSnapshot(
    val temperatureC: Double,
    val condition: WeatherCondition,
    val isDay: Boolean,
    val source: WeatherMode,
    val fetchedAtMillis: Long,
    val placeName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

/** Coordinates used to query a provider. A null [name] means automatic (coarse) location. */
data class WeatherLocation(
    val name: String?,
    val latitude: Double,
    val longitude: Double,
)

/** Localized in the UI from string resources. */
enum class WeatherError {
    NOT_CONFIGURED,
    PERMISSION_REQUIRED,
    LOCATION_UNAVAILABLE,
    OFFLINE,
    PROVIDER_ERROR,
}
