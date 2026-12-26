package com.typeway.launcher.weather

import com.typeway.launcher.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherHelpersTest {

    @Test
    fun `mi weather detection matches package and label patterns`() {
        assertTrue(MiWeatherDetector.isMiWeather("com.example.miweather", "Weather"))
        assertTrue(MiWeatherDetector.isMiWeather("pl.filmowca.mi.weather", "Weather"))
        assertTrue(MiWeatherDetector.isMiWeather("com.example.weather", "mi. Weather"))
        assertTrue(MiWeatherDetector.isMiWeather("com.example.weather", "mi.Weather"))
        assertTrue(MiWeatherDetector.isMiWeather("com.example.weather", "MIWEATHER"))
        assertFalse(MiWeatherDetector.isMiWeather("com.google.android.apps.weather", "Google Weather"))
        assertFalse(MiWeatherDetector.isMiWeather("com.example.notes", "Notes"))
    }

    @Test
    fun `met norway user agent is compliant`() {
        assertTrue(
            com.typeway.launcher.network.SimpleHttpClient.USER_AGENT
                .startsWith(
                    "TypewayLauncher/${com.typeway.launcher.BuildConfig.VERSION_NAME} " +
                        "(https://github.com/Filmowca/typeway-launcher)",
                ),
        )
        assertEquals("1.2.1", com.typeway.launcher.BuildConfig.VERSION_NAME)
        assertEquals(16, com.typeway.launcher.BuildConfig.VERSION_CODE)
    }

    @Test
    fun `update version comparison handles prefixes and multi-digit parts`() {
        assertTrue(UpdateChecker.isNewerVersion("v0.3.0", "0.2.0"))
        assertTrue(UpdateChecker.isNewerVersion("0.2.1", "0.2.0"))
        assertTrue(UpdateChecker.isNewerVersion("V0.10.0", "0.9.9"))
        assertTrue(UpdateChecker.isNewerVersion("1.0", "0.2.0"))
        assertFalse(UpdateChecker.isNewerVersion("v0.2.0", "0.2.0"))
        assertFalse(UpdateChecker.isNewerVersion("0.1.9", "0.2.0"))
        assertFalse(UpdateChecker.isNewerVersion("0.2.0-beta1", "0.2.0"))
        assertTrue(UpdateChecker.isNewerVersion("0.2.1-beta1", "0.2.0"))
    }

    @Test
    fun `github release json parsing returns tag and safe release url`() {
        val parsed = UpdateChecker.parseLatestRelease(
            """{"tag_name":"v0.3.0","html_url":"https://github.com/Filmowca/Typeway-Launcher/releases/tag/v0.3.0"}""",
        )
        assertEquals("v0.3.0", parsed.tagName)
        assertEquals("https://github.com/Filmowca/Typeway-Launcher/releases/tag/v0.3.0", parsed.releaseUrl)

        val fallback = UpdateChecker.parseLatestRelease(
            """{"tag_name":"v0.3.1","html_url":"javascript:alert(1)"}""",
        )
        assertEquals(UpdateChecker.FALLBACK_RELEASES_URL, fallback.releaseUrl)
    }
}
