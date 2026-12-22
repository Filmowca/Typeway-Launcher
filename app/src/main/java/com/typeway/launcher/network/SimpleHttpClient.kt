package com.typeway.launcher.network

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Minimal HTTPS GET helper for the optional weather/update features. Uses HttpURLConnection so no
 * extra networking library is added to the APK. No cookies, no redirects to other hosts beyond
 * what the HTTP stack handles, no telemetry.
 */
object SimpleHttpClient {

    /**
     * Compliant User-Agent required by MET Norway's terms and also used for Open-Meteo / GitHub.
     * Keep the version in sync with `versionName` in app/build.gradle.kts.
     */
    const val USER_AGENT = "TypewayLauncher/0.3.0 (https://github.com/Filmowca/typeway-launcher)"

    fun get(
        url: String,
        accept: String = "application/json",
        headers: Map<String, String> = emptyMap(),
        timeoutMillis: Int = 10_000,
    ): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMillis
            readTimeout = timeoutMillis
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", accept)
            headers.forEach { (name, value) -> setRequestProperty(name, value) }
        }
        return try {
            val status = connection.responseCode
            if (status !in 200..299) {
                throw IOException("HTTP $status for $url")
            }
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader -> reader.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
