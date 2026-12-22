package com.typeway.launcher.weather

import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherParsersTest {

    @Test
    fun `open-meteo response parses temperature code and day flag`() {
        val json = """
            {
              "latitude": 52.23,
              "longitude": 21.01,
              "current_units": {"temperature_2m": "°C"},
              "current": {
                "time": "2026-12-22T16:00",
                "interval": 900,
                "temperature_2m": 3.7,
                "weather_code": 61,
                "is_day": 1
              }
            }
        """.trimIndent()

        val parsed = OpenMeteoParser.parseCurrent(json)
        assertEquals(3.7, parsed.temperatureC, 0.0001)
        assertEquals(61, parsed.weatherCode)
        assertEquals(WeatherCondition.RAIN, parsed.condition)
        assertTrue(parsed.isDay)
    }

    @Test
    fun `open-meteo response parses night flag and ignores unknown fields`() {
        val json = """
            {
              "current": {
                "temperature_2m": -2.5,
                "weather_code": 0,
                "is_day": 0,
                "some_future_field": "ignored"
              },
              "hourly": {"temperature_2m": [1, 2, 3]}
            }
        """.trimIndent()
        val parsed = OpenMeteoParser.parseCurrent(json)
        assertEquals(-2.5, parsed.temperatureC, 0.0001)
        assertEquals(WeatherCondition.CLEAR, parsed.condition)
        assertFalse(parsed.isDay)
    }

    @Test
    fun `open-meteo missing fields throw serialization exception`() {
        val missingCurrent = """{"latitude": 1.0}"""
        try {
            OpenMeteoParser.parseCurrent(missingCurrent)
            throw AssertionError("Expected SerializationException")
        } catch (_: SerializationException) {
        }

        val missingTemperature = """{"current":{"weather_code":1,"is_day":1}}"""
        try {
            OpenMeteoParser.parseCurrent(missingTemperature)
            throw AssertionError("Expected SerializationException")
        } catch (_: SerializationException) {
        }
    }

    @Test
    fun `geocoding response parses places and handles empty results`() {
        val json = """
            {
              "results": [
                {"name":"Warszawa","latitude":52.2297,"longitude":21.0122,"country":"Polska","admin1":"Mazowieckie"},
                {"name":"Kraków","latitude":50.0647,"longitude":19.945,"country":"Polska"}
              ]
            }
        """.trimIndent()
        val places = OpenMeteoParser.parseGeocoding(json)
        assertEquals(2, places.size)
        assertEquals("Warszawa", places[0].name)
        assertEquals("Warszawa, Mazowieckie, Polska", places[0].displayName)
        assertEquals("Kraków, Polska", places[1].displayName)

        assertEquals(emptyList<WeatherPlace>(), OpenMeteoParser.parseGeocoding("""{"generationtime_ms":0.1}"""))
        assertEquals(emptyList<WeatherPlace>(), OpenMeteoParser.parseGeocoding("""{"results":null}"""))
    }

    @Test
    fun `met norway response parses temperature symbol and day-night flag`() {
        val json = """
            {
              "type": "Feature",
              "geometry": {"type":"Point","coordinates":[21.0122,52.2297,100]},
              "properties": {
                "meta": {"updated_at":"2026-12-22T15:00:00Z"},
                "timeseries": [
                  {
                    "time": "2026-12-22T15:00:00Z",
                    "data": {
                      "instant": {"details": {"air_temperature": 4.2, "relative_humidity": 80}},
                      "next_1_hours": {
                        "summary": {"symbol_code": "partlycloudy_night"},
                        "details": {"precipitation_amount": 0.0}
                      }
                    }
                  },
                  {
                    "time": "2026-12-22T16:00:00Z",
                    "data": {"instant": {"details": {"air_temperature": 99.0}}}
                  }
                ]
              }
            }
        """.trimIndent()

        val parsed = MetNorwayParser.parseCurrent(json)
        assertEquals(4.2, parsed.temperatureC, 0.0001)
        assertEquals("partlycloudy_night", parsed.symbolCode)
        assertEquals(WeatherCondition.PARTLY_CLOUDY, parsed.condition)
        assertFalse(parsed.isDay)
    }

    @Test
    fun `met norway falls back to next 6 or 12 hours summary and daytime suffix`() {
        val json = """
            {
              "properties": {
                "timeseries": [
                  {
                    "time": "2026-12-22T12:00:00Z",
                    "data": {
                      "instant": {"details": {"air_temperature": 8.0}},
                      "next_1_hours": {"details": {"precipitation_amount": 0.0}},
                      "next_6_hours": {"summary": {"symbol_code": "rainshowers_day"}}
                    }
                  }
                ]
              }
            }
        """.trimIndent()
        val parsed = MetNorwayParser.parseCurrent(json)
        assertEquals(WeatherCondition.RAIN, parsed.condition)
        assertTrue(parsed.isDay)

        val next12 = """
            {"properties":{"timeseries":[{"data":{"instant":{"details":{"air_temperature":0.0}},"next_12_hours":{"summary":{"symbol_code":"snow"}}}}]}}
        """.trimIndent()
        val parsed12 = MetNorwayParser.parseCurrent(next12)
        assertEquals(WeatherCondition.SNOW, parsed12.condition)
    }

    @Test
    fun `met norway malformed responses throw serialization exception`() {
        for (bad in listOf("""{"properties":{}}""", """{"properties":{"timeseries":[{"data":{}}]}}""")) {
            try {
                MetNorwayParser.parseCurrent(bad)
                throw AssertionError("Expected SerializationException for $bad")
            } catch (_: SerializationException) {
            }
        }
    }

    @Test
    fun `open-meteo wmo codes map to unified weather conditions`() {
        assertEquals(WeatherCondition.CLEAR, WeatherCodeMapper.fromOpenMeteo(0))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCodeMapper.fromOpenMeteo(1))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCodeMapper.fromOpenMeteo(2))
        assertEquals(WeatherCondition.CLOUDY, WeatherCodeMapper.fromOpenMeteo(3))
        assertEquals(WeatherCondition.FOG, WeatherCodeMapper.fromOpenMeteo(45))
        assertEquals(WeatherCondition.FOG, WeatherCodeMapper.fromOpenMeteo(48))
        for (code in listOf(51, 53, 55, 56, 57)) {
            assertEquals(WeatherCondition.DRIZZLE, WeatherCodeMapper.fromOpenMeteo(code))
        }
        for (code in listOf(61, 63, 66, 80, 81)) {
            assertEquals(WeatherCondition.RAIN, WeatherCodeMapper.fromOpenMeteo(code))
        }
        for (code in listOf(65, 67, 82)) {
            assertEquals(WeatherCondition.HEAVY_RAIN, WeatherCodeMapper.fromOpenMeteo(code))
        }
        for (code in listOf(71, 73, 75, 77, 85, 86)) {
            assertEquals(WeatherCondition.SNOW, WeatherCodeMapper.fromOpenMeteo(code))
        }
        for (code in listOf(95, 96, 99)) {
            assertEquals(WeatherCondition.THUNDERSTORM, WeatherCodeMapper.fromOpenMeteo(code))
        }
        assertEquals(WeatherCondition.UNKNOWN, WeatherCodeMapper.fromOpenMeteo(123))
        assertEquals(WeatherCondition.UNKNOWN, WeatherCodeMapper.fromOpenMeteo(-1))
    }

    @Test
    fun `met norway symbol codes map to unified weather conditions`() {
        assertEquals(WeatherCondition.CLEAR, WeatherCodeMapper.fromMetNorway("clearsky_day"))
        assertEquals(WeatherCondition.CLEAR, WeatherCodeMapper.fromMetNorway("clearsky_night"))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCodeMapper.fromMetNorway("fair_day"))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCodeMapper.fromMetNorway("partlycloudy_day"))
        assertEquals(WeatherCondition.CLOUDY, WeatherCodeMapper.fromMetNorway("cloudy"))
        assertEquals(WeatherCondition.FOG, WeatherCodeMapper.fromMetNorway("fog"))
        assertEquals(WeatherCondition.RAIN, WeatherCodeMapper.fromMetNorway("lightrain"))
        assertEquals(WeatherCondition.RAIN, WeatherCodeMapper.fromMetNorway("rainshowers_night"))
        assertEquals(WeatherCondition.HEAVY_RAIN, WeatherCodeMapper.fromMetNorway("heavyrain"))
        assertEquals(WeatherCondition.HEAVY_RAIN, WeatherCodeMapper.fromMetNorway("heavyrainshowers_day"))
        assertEquals(WeatherCondition.THUNDERSTORM, WeatherCodeMapper.fromMetNorway("rainshowersandthunder_day"))
        assertEquals(WeatherCondition.THUNDERSTORM, WeatherCodeMapper.fromMetNorway("snowandthunder"))
        assertEquals(WeatherCondition.SLEET, WeatherCodeMapper.fromMetNorway("lightsleet"))
        assertEquals(WeatherCondition.SNOW, WeatherCodeMapper.fromMetNorway("lightsnow"))
        assertEquals(WeatherCondition.SNOW, WeatherCodeMapper.fromMetNorway("heavysnowshowers_night"))
        assertEquals(WeatherCondition.UNKNOWN, WeatherCodeMapper.fromMetNorway("somethingelse_day"))
        assertEquals(WeatherCondition.UNKNOWN, WeatherCodeMapper.fromMetNorway(""))
    }
}
