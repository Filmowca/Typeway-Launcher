package com.typeway.launcher.update

import com.typeway.launcher.network.SimpleHttpClient
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateState
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseUrl: String,
    ) : UpdateState
    data object Failed : UpdateState
}

data class LatestRelease(
    val tagName: String,
    val releaseUrl: String,
)

/** Manual GitHub release checker. Only runs when the user taps "Check for updates". */
object UpdateChecker {

    const val RELEASES_API_URL = "https://api.github.com/repos/Filmowca/Typeway-Launcher/releases/latest"
    const val FALLBACK_RELEASES_URL = "https://github.com/Filmowca/Typeway-Launcher/releases/latest"

    private val json = Json { ignoreUnknownKeys = true }

    fun parseLatestRelease(responseBody: String): LatestRelease {
        val dto = json.decodeFromString<GithubReleaseDto>(responseBody)
        val tag = dto.tagName?.trim().orEmpty()
        require(tag.isNotEmpty()) { "Missing tag_name" }
        val url = dto.htmlUrl?.trim()?.takeIf { it.startsWith("https://") } ?: FALLBACK_RELEASES_URL
        return LatestRelease(tagName = tag, releaseUrl = url)
    }

    fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
        val latest = parseVersion(latestTag)
        val current = parseVersion(currentVersion)
        val length = maxOf(latest.size, current.size)
        for (index in 0 until length) {
            val latestPart = latest.getOrElse(index) { 0 }
            val currentPart = current.getOrElse(index) { 0 }
            if (latestPart != currentPart) return latestPart > currentPart
        }
        return false
    }

    fun check(currentVersion: String): UpdateState {
        val body = SimpleHttpClient.get(RELEASES_API_URL)
        val latest = parseLatestRelease(body)
        return if (isNewerVersion(latest.tagName, currentVersion)) {
            UpdateState.UpdateAvailable(
                currentVersion = currentVersion,
                latestVersion = latest.tagName.removePrefix("v").removePrefix("V"),
                releaseUrl = latest.releaseUrl,
            )
        } else {
            UpdateState.UpToDate(
                currentVersion = currentVersion,
                latestVersion = latest.tagName.removePrefix("v").removePrefix("V"),
            )
        }
    }

    private fun parseVersion(raw: String): List<Int> =
        raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .split('.')
            .map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }

    @Serializable
    private data class GithubReleaseDto(
        @SerialName("tag_name") val tagName: String? = null,
        @SerialName("html_url") val htmlUrl: String? = null,
    )
}
