package com.typeway.launcher.weather

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.util.Locale

/** Maps Open-Meteo WMO weather codes and MET Norway symbol codes to unified conditions. */
object WeatherCodeMapper {

    fun fromOpenMeteo(code: Int): WeatherCondition = when (code) {
        0 -> WeatherCondition.CLEAR
        1, 2 -> WeatherCondition.PARTLY_CLOUDY
        3 -> WeatherCondition.CLOUDY
        45, 48 -> WeatherCondition.FOG
        51, 53, 55, 56, 57 -> WeatherCondition.DRIZZLE
        61, 63, 66, 80, 81 -> WeatherCondition.RAIN
        65, 67, 82 -> WeatherCondition.HEAVY_RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95, 96, 99 -> WeatherCondition.THUNDERSTORM
        else -> WeatherCondition.UNKNOWN
    }

    fun fromMetNorway(symbolCode: String): WeatherCondition {
        // Symbols look like "partlycloudy_day", "lightrainshowers_night", "clearsky_day", ...
        val base = symbolCode.trim().lowercase(Locale.ROOT).substringBefore('_')
        return when {
            base.contains("thunder") -> WeatherCondition.THUNDERSTORM
            base.contains("sleet") -> WeatherCondition.SLEET
            base.contains("snow") -> WeatherCondition.SNOW
            base.contains("drizzle") -> WeatherCondition.DRIZZLE
            base.contains("partlycloudy") || base.contains("fair") -> WeatherCondition.PARTLY_CLOUDY
            base.contains("heavyrain") -> WeatherCondition.HEAVY_RAIN
            base.contains("rain") -> WeatherCondition.RAIN
            base.contains("fog") -> WeatherCondition.FOG
            base.contains("cloudy") -> WeatherCondition.CLOUDY
            base.contains("clear") -> WeatherCondition.CLEAR
            else -> WeatherCondition.UNKNOWN
        }
    }
}

data class OpenMeteoCurrent(
    val temperatureC: Double,
    val weatherCode: Int,
    val condition: WeatherCondition,
    val isDay: Boolean,
)

object OpenMeteoParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun parseCurrent(responseBody: String): OpenMeteoCurrent {
        val response = json.decodeFromString(OpenMeteoResponse.serializer(), responseBody)
        val current = response.current ?: throw SerializationException("Missing current weather")
        val temperature = current.temperature ?: throw SerializationException("Missing temperature_2m")
        val code = current.weatherCode ?: throw SerializationException("Missing weather_code")
        return OpenMeteoCurrent(
            temperatureC = temperature,
            weatherCode = code,
            condition = WeatherCodeMapper.fromOpenMeteo(code),
            // Open-Meteo sends 1 for daytime, 0 for night; default to day if omitted.
            isDay = (current.isDay ?: 1) != 0,
        )
    }

    fun parseGeocoding(responseBody: String): List<WeatherPlace> {
        val response = json.decodeFromString(GeocodingResponse.serializer(), responseBody)
        return response.results.orEmpty().map { result ->
            WeatherPlace(
                name = result.name,
                latitude = result.latitude,
                longitude = result.longitude,
                country = result.country?.takeIf { it.isNotBlank() },
                admin1 = result.admin1?.takeIf { it.isNotBlank() },
            )
        }
    }

    @Serializable
    private data class OpenMeteoResponse(
        val current: OpenMeteoCurrentDto? = null,
    )

    @Serializable
    private data class OpenMeteoCurrentDto(
        @SerialName("temperature_2m") val temperature: Double? = null,
        @SerialName("weather_code") val weatherCode: Int? = null,
        @SerialName("is_day") val isDay: Int? = null,
    )

    @Serializable
    private data class GeocodingResponse(
        val results: List<GeocodingResultDto>? = null,
    )

    @Serializable
    private data class GeocodingResultDto(
        val name: String,
        val latitude: Double,
        val longitude: Double,
        val country: String? = null,
        val admin1: String? = null,
    )
}

data class MetNorwayCurrent(
    val temperatureC: Double,
    val symbolCode: String,
    val condition: WeatherCondition,
    val isDay: Boolean,
)

object MetNorwayParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun parseCurrent(responseBody: String): MetNorwayCurrent {
        val response = json.decodeFromString(MetNorwayResponse.serializer(), responseBody)
        val first = response.properties?.timeseries?.firstOrNull()
            ?: throw SerializationException("Missing timeseries")
        val temperature = first.data?.instant?.details?.airTemperature
            ?: throw SerializationException("Missing air_temperature")
        val symbolCode = first.data?.next1Hours?.summary?.symbolCode
            ?: first.data?.next6Hours?.summary?.symbolCode
            ?: first.data?.next12Hours?.summary?.symbolCode
            ?: throw SerializationException("Missing symbol_code")

        val lower = symbolCode.lowercase(Locale.ROOT)
        val isDay = when {
            lower.endsWith("_night") -> false
            lower.endsWith("_day") || lower.endsWith("_polartwilight") -> true
            else -> true
        }

        return MetNorwayCurrent(
            temperatureC = temperature,
            symbolCode = symbolCode,
            condition = WeatherCodeMapper.fromMetNorway(symbolCode),
            isDay = isDay,
        )
    }

    @Serializable
    private data class MetNorwayResponse(
        val properties: MetNorwayPropertiesDto? = null,
    )

    @Serializable
    private data class MetNorwayPropertiesDto(
        val timeseries: List<MetNorwayTimeseriesDto>? = null,
    )

    @Serializable
    private data class MetNorwayTimeseriesDto(
        val time: String? = null,
        val data: MetNorwayDataDto? = null,
    )

    @Serializable
    private data class MetNorwayDataDto(
        val instant: MetNorwayInstantDto? = null,
        @SerialName("next_1_hours") val next1Hours: MetNorwayPeriodDto? = null,
        @SerialName("next_6_hours") val next6Hours: MetNorwayPeriodDto? = null,
        @SerialName("next_12_hours") val next12Hours: MetNorwayPeriodDto? = null,
    )

    @Serializable
    private data class MetNorwayInstantDto(
        val details: MetNorwayInstantDetailsDto? = null,
    )

    @Serializable
    private data class MetNorwayInstantDetailsDto(
        @SerialName("air_temperature") val airTemperature: Double? = null,
    )

    @Serializable
    private data class MetNorwayPeriodDto(
        val summary: MetNorwaySummaryDto? = null,
    )

    @Serializable
    private data class MetNorwaySummaryDto(
        @SerialName("symbol_code") val symbolCode: String? = null,
    )
}
