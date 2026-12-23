package com.typeway.launcher.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateCheckerTest {

    private val base = "https://github.com/Filmowca/Typeway-Launcher/releases/download/v0.5.0/"

    private fun asset(name: String) = ReleaseAsset(name = name, downloadUrl = base + name)

    @Test
    fun `asset selector strictly prefers signed release APK over unsigned and debug assets`() {
        val assets = listOf(
            asset("typeway-v0.5.0-unsigned.apk"),
            asset("typeway-v0.5.0-debug.apk"),
            asset("typeway-v0.5.0-release.apk"),
        )
        assertEquals("typeway-v0.5.0-release.apk", UpdateChecker.selectBestApkAsset(assets)?.name)
        assertEquals(
            "typeway-v0.5.0-release.apk",
            UpdateChecker.selectBestApkAsset(assets.reversed())?.name,
        )
    }

    @Test
    fun `github release flavor asset is preferred over legacy release and galaxy assets are ignored`() {
        val assets = listOf(
            asset("typeway-v1.0.0-galaxy-release.apk"),
            asset("typeway-v1.0.0-unsigned.apk"),
            asset("typeway-v1.0.0-debug.apk"),
            asset("typeway-v1.0.0-release.apk"),
            asset("typeway-v1.0.0-github-release.apk"),
        )
        assertEquals(
            "typeway-v1.0.0-github-release.apk",
            UpdateChecker.selectBestApkAsset(assets)?.name,
        )
        assertEquals(
            "typeway-v1.0.0-github-release.apk",
            UpdateChecker.selectBestApkAsset(assets.reversed())?.name,
        )

        val galaxyOnly = listOf(
            asset("typeway-v1.0.0-galaxy-release.apk"),
            asset("typeway-v1.0.0-galaxy-debug.apk"),
        )
        assertNull(UpdateChecker.selectBestApkAsset(galaxyOnly))

        val galaxyAndLegacy = listOf(
            asset("typeway-v1.0.0-galaxy-release.apk"),
            asset("typeway-v1.0.0-release.apk"),
        )
        assertEquals(
            "typeway-v1.0.0-release.apk",
            UpdateChecker.selectBestApkAsset(galaxyAndLegacy)?.name,
        )
    }

    @Test
    fun `parseLatestRelease ignores galaxy assets in favor of the github release APK`() {
        val json = """
            {
              "tag_name": "v1.0.0",
              "html_url": "https://github.com/Filmowca/Typeway-Launcher/releases/tag/v1.0.0",
              "assets": [
                {
                  "name": "typeway-v1.0.0-galaxy-release.apk",
                  "browser_download_url": "${base}typeway-v1.0.0-galaxy-release.apk"
                },
                {
                  "name": "typeway-v1.0.0-github-release.apk",
                  "browser_download_url": "${base}typeway-v1.0.0-github-release.apk"
                }
              ]
            }
        """.trimIndent()
        val parsed = UpdateChecker.parseLatestRelease(json)
        assertEquals("typeway-v1.0.0-github-release.apk", parsed.apkAsset?.name)
    }

    @Test
    fun `unsigned APKs are always ignored`() {
        val unsignedOnly = listOf(
            asset("typeway-v0.5.0-electron-unsigned.apk"),
            asset("typeway-v0.5.0-unsigned.apk"),
            ReleaseAsset("mapping.txt", base + "mapping.txt"),
        )
        assertNull(UpdateChecker.selectBestApkAsset(unsignedOnly))

        val unsignedAndDebug = listOf(
            asset("typeway-v0.5.0-unsigned.apk"),
            asset("typeway-v0.5.0-debug.apk"),
        )
        assertEquals("typeway-v0.5.0-debug.apk", UpdateChecker.selectBestApkAsset(unsignedAndDebug)?.name)

        val unsignedAndRelease = listOf(
            asset("typeway-v0.5.0-release-unsigned.apk"),
            asset("typeway-v0.5.0-release.apk"),
        )
        assertEquals("typeway-v0.5.0-release.apk", UpdateChecker.selectBestApkAsset(unsignedAndRelease)?.name)
    }

    @Test
    fun `debug APK is only used when no signed release APK is present`() {
        val debugOnly = listOf(
            asset("typeway-v0.5.0-debug.apk"),
            asset("checksums.sha256"),
        )
        assertEquals("typeway-v0.5.0-debug.apk", UpdateChecker.selectBestApkAsset(debugOnly)?.name)

        val legacySignedAndDebug = listOf(
            asset("typeway-v0.4.0-debug.apk"),
            asset("typeway-v0.4.0.apk"),
        )
        assertEquals("typeway-v0.4.0.apk", UpdateChecker.selectBestApkAsset(legacySignedAndDebug)?.name)
    }

    @Test
    fun `asset selector ignores non-https and non-apk assets and is deterministic`() {
        val assets = listOf(
            ReleaseAsset("typeway-v0.5.0-release.apk", "http://github.com/Filmowca/Typeway-Launcher/release.apk"),
            ReleaseAsset("notes.apk", "https://example.com/notes.apk"),
            asset("typeway-v0.5.0-release.apk"),
        )
        assertEquals("typeway-v0.5.0-release.apk", UpdateChecker.selectBestApkAsset(assets)?.name)

        val twoReleases = listOf(
            asset("typeway-b-release.apk"),
            asset("typeway-a-release.apk"),
        )
        assertEquals("typeway-a-release.apk", UpdateChecker.selectBestApkAsset(twoReleases)?.name)
        assertEquals("typeway-a-release.apk", UpdateChecker.selectBestApkAsset(twoReleases.reversed())?.name)
    }

    @Test
    fun `parseLatestRelease extracts the best APK asset from GitHub JSON`() {
        val json = """
            {
              "tag_name": "v0.5.0",
              "html_url": "https://github.com/Filmowca/Typeway-Launcher/releases/tag/v0.5.0",
              "assets": [
                {
                  "name": "typeway-v0.5.0-debug.apk",
                  "browser_download_url": "${base}typeway-v0.5.0-debug.apk"
                },
                {
                  "name": "typeway-v0.5.0-unsigned.apk",
                  "browser_download_url": "${base}typeway-v0.5.0-unsigned.apk"
                },
                {
                  "name": "typeway-v0.5.0-release.apk",
                  "browser_download_url": "${base}typeway-v0.5.0-release.apk"
                }
              ]
            }
        """.trimIndent()
        val parsed = UpdateChecker.parseLatestRelease(json)
        assertEquals("v0.5.0", parsed.tagName)
        assertEquals("typeway-v0.5.0-release.apk", parsed.apkAsset?.name)
        assertEquals("${base}typeway-v0.5.0-release.apk", parsed.apkAsset?.downloadUrl)

        val dto = UpdateChecker.parseLatestRelease(
            """{"tag_name":"v0.5.0","html_url":"https://github.com/Filmowca/Typeway-Launcher/releases/tag/v0.5.0"}""",
        )
        assertNull(dto.apkAsset)
    }

    @Test
    fun `parseLatestRelease ignores malformed asset entries`() {
        val json = """
            {
              "tag_name": "v0.5.0",
              "assets": [
                {"name": "", "browser_download_url": "https://github.com/x/y/releases/a.apk"},
                {"name": "typeway-v0.5.0-release.apk", "browser_download_url": "javascript:alert(1)"},
                {"name": "typeway-v0.5.0-debug.apk", "browser_download_url": "${base}typeway-v0.5.0-debug.apk"}
              ]
            }
        """.trimIndent()
        val parsed = UpdateChecker.parseLatestRelease(json)
        assertEquals(UpdateChecker.FALLBACK_RELEASES_URL, parsed.releaseUrl)
        assertEquals("typeway-v0.5.0-debug.apk", parsed.apkAsset?.name)
    }
}
