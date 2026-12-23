package com.typeway.launcher.update

import com.typeway.launcher.network.SimpleHttpClient
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateState
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseUrl: String,
        val apkName: String? = null,
        val apkDownloadUrl: String? = null,
    ) : UpdateState
    data object Failed : UpdateState
}

/** State of the optional in-app download + install flow on top of [UpdateState]. */
sealed interface UpdateInstallState {
    data object Idle : UpdateInstallState
    data object Downloading : UpdateInstallState

    /** Android requires the user to allow "Install unknown apps" for Typeway first. */
    data object PermissionRequired : UpdateInstallState
    data object InstallerLaunched : UpdateInstallState

    /** The latest release has no installable APK asset; the release page is the fallback. */
    data object NoApkAsset : UpdateInstallState
    data object Failed : UpdateInstallState
}

/** A downloadable release asset from the GitHub Releases API. */
data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
)

data class LatestRelease(
    val tagName: String,
    val releaseUrl: String,
    val apkAsset: ReleaseAsset? = null,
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
        val assets = dto.assets.mapNotNull { asset ->
            val name = asset.name?.trim().orEmpty()
            val downloadUrl = asset.browserDownloadUrl?.trim().orEmpty()
            if (name.isNotEmpty() && downloadUrl.startsWith("https://")) {
                ReleaseAsset(name = name, downloadUrl = downloadUrl)
            } else {
                null
            }
        }
        return LatestRelease(
            tagName = tag,
            releaseUrl = url,
            apkAsset = selectBestApkAsset(assets),
        )
    }

    /**
     * Picks the best installable APK asset from a release for the GitHub edition.
     *
     * Strict priority:
     * 1. Signed GitHub release asset named `*-github-release.apk`
     *    (e.g. `typeway-v1.0.0-github-release.apk`)
     * 2. Legacy signed release asset named `*-release.apk` (excluding Galaxy Store builds)
     * 3. Legacy signed asset (plain `*.apk` without debug/unsigned/galaxy suffix)
     * 4. Debug fallback asset named `*-debug.apk` (only when signing secrets are absent)
     *
     * Galaxy Store builds (`*-galaxy-*` / `*-galaxy-release.apk`) and any `unsigned` asset are
     * always ignored so the GitHub edition never downloads the wrong distribution variant or an
     * APK the package manager will reject. Ties break deterministically by lowercase asset name.
     */
    fun selectBestApkAsset(assets: List<ReleaseAsset>): ReleaseAsset? = assets
        .asSequence()
        .filter { it.downloadUrl.startsWith("https://", ignoreCase = true) }
        .mapNotNull { asset ->
            val tier = apkAssetTier(asset.name) ?: return@mapNotNull null
            tier to asset
        }
        .sortedWith(
            compareBy<Pair<Int, ReleaseAsset>> { it.first }
                .thenBy { it.second.name.lowercase(Locale.ROOT) },
        )
        .firstOrNull()
        ?.second

    private fun apkAssetTier(name: String): Int? {
        val lower = name.trim().lowercase(Locale.ROOT)
        if (!lower.endsWith(".apk")) return null
        if (lower.contains("unsigned")) return null
        if (lower.contains("-galaxy")) return null
        return when {
            lower.endsWith("-github-release.apk") -> 0
            lower.endsWith("-release.apk") -> 1
            lower.endsWith("-debug.apk") -> 3
            else -> 2
        }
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
        val latestVersion = latest.tagName.removePrefix("v").removePrefix("V")
        return if (isNewerVersion(latest.tagName, currentVersion)) {
            UpdateState.UpdateAvailable(
                currentVersion = currentVersion,
                latestVersion = latestVersion,
                releaseUrl = latest.releaseUrl,
                apkName = latest.apkAsset?.name,
                apkDownloadUrl = latest.apkAsset?.downloadUrl,
            )
        } else {
            UpdateState.UpToDate(
                currentVersion = currentVersion,
                latestVersion = latestVersion,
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
        @SerialName("assets") val assets: List<GithubAssetDto> = emptyList(),
    )

    @Serializable
    private data class GithubAssetDto(
        @SerialName("name") val name: String? = null,
        @SerialName("browser_download_url") val browserDownloadUrl: String? = null,
    )
}
