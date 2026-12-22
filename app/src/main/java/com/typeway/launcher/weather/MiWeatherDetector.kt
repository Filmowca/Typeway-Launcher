package com.typeway.launcher.weather

import com.typeway.launcher.data.AppEntry
import java.util.Locale

/**
 * Detects the mi. Weather app (https://github.com/mi-app-hub/mi-weather) among installed
 * launchable apps so it can be offered as the preferred weather target automatically.
 */
object MiWeatherDetector {

    fun isMiWeather(packageName: String, label: String): Boolean {
        val normalizedPackage = packageName.lowercase(Locale.ROOT)
        if (normalizedPackage.contains("miweather") || normalizedPackage.contains("mi.weather")) return true
        val normalizedLabel = label.lowercase(Locale.ROOT)
            .replace(" ", "")
            .replace("\u00A0", "")
        return normalizedLabel == "mi.weather" || normalizedLabel == "miweather"
    }

    fun find(apps: List<AppEntry>): AppEntry? =
        apps.asSequence()
            .filter { isMiWeather(it.packageName, it.label) }
            .sortedWith(
                compareBy<AppEntry> { if (it.packageName.lowercase(Locale.ROOT).contains("mi.weather")) 0 else 1 }
                    .thenBy { it.label.lowercase(Locale.ROOT) }
                    .thenBy { it.packageName },
            )
            .firstOrNull()
}
