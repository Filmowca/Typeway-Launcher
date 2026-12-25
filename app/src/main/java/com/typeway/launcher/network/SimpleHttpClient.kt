package com.typeway.launcher.network

import com.typeway.launcher.BuildConfig
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale

/**
 * Minimal HTTPS GET/download helper for the optional weather/update features. Uses
 * HttpURLConnection so no extra networking library is added to the APK. No cookies, no telemetry.
 */
object SimpleHttpClient {

    /**
     * Compliant User-Agent required by MET Norway's terms and also used for Open-Meteo / GitHub.
     * Automatically tracks `versionName` from `app/build.gradle.kts` via [BuildConfig.VERSION_NAME].
     */
    const val USER_AGENT =
        "TypewayLauncher/${BuildConfig.VERSION_NAME} (https://github.com/Filmowca/typeway-launcher)"

    private const val MAX_REDIRECTS = 5
    private const val BUFFER_SIZE = 64 * 1024
    private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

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

    /**
     * Streams an HTTPS file (used for in-app update APKs) to [destination].
     *
     * Only GitHub download hosts are accepted, redirects are followed manually and validated,
     * the transfer is capped at [maxBytes], and the result must look like a ZIP/APK archive.
     * A partial/HTML file is deleted before throwing.
     */
    fun download(
        url: String,
        destination: File,
        accept: String = "application/octet-stream",
        headers: Map<String, String> = emptyMap(),
        timeoutMillis: Int = 30_000,
        maxBytes: Long = 150L * 1024 * 1024,
    ): File {
        var currentUrl = url
        var redirects = 0
        while (true) {
            if (!isAllowedDownloadUrl(currentUrl)) {
                throw IOException("Blocked or insecure download URL: $currentUrl")
            }
            val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMillis
                readTimeout = timeoutMillis
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", accept)
                headers.forEach { (name, value) -> setRequestProperty(name, value) }
            }
            try {
                val status = connection.responseCode
                if (status in REDIRECT_CODES) {
                    if (++redirects > MAX_REDIRECTS) {
                        throw IOException("Too many redirects for $url")
                    }
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("HTTP $status without Location for $currentUrl")
                    currentUrl = URL(URL(currentUrl), location).toString()
                    continue
                }
                if (status !in 200..299) {
                    throw IOException("HTTP $status for $currentUrl")
                }
                val contentLength = connection.contentLengthLong
                if (contentLength > maxBytes) {
                    throw IOException("Download exceeds size limit ($contentLength bytes)")
                }
                destination.parentFile?.mkdirs()
                try {
                    connection.inputStream.use { input ->
                        destination.outputStream().use { output ->
                            val buffer = ByteArray(BUFFER_SIZE)
                            var total = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                total += read
                                if (total > maxBytes) {
                                    throw IOException("Download exceeds size limit")
                                }
                                output.write(buffer, 0, read)
                            }
                        }
                    }
                    if (destination.length() == 0L || !hasZipHeader(destination)) {
                        throw IOException("Downloaded file is not a valid APK archive")
                    }
                    return destination
                } catch (error: Exception) {
                    runCatching { destination.delete() }
                    throw error
                }
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun isAllowedDownloadUrl(url: String): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        return host == "github.com" ||
            host == "api.github.com" ||
            host.endsWith(".githubusercontent.com")
    }

    private fun hasZipHeader(file: File): Boolean = runCatching {
        file.inputStream().use { input ->
            val header = ByteArray(2)
            input.read(header) == 2 &&
                header[0] == 'P'.code.toByte() &&
                header[1] == 'K'.code.toByte()
        }
    }.getOrDefault(false)
}
