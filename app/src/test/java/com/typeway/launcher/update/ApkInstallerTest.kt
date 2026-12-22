package com.typeway.launcher.update

import com.typeway.launcher.network.SimpleHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException

class ApkInstallerTest {

    @Test
    fun `installer mime type matches Android package archive`() {
        assertEquals("application/vnd.android.package-archive", ApkInstaller.APK_MIME_TYPE)
    }

    @Test
    fun `safe APK file names strip path traversal and keep apk suffix`() {
        assertEquals("typeway-v0.5.0-release.apk", ApkInstaller.safeApkFileName("typeway-v0.5.0-release.apk"))
        assertEquals("typeway-v0.5.0-release.apk", ApkInstaller.safeApkFileName("../../typeway-v0.5.0-release.apk"))
        assertEquals("typeway-v0.5.0-release.apk", ApkInstaller.safeApkFileName("dir\\typeway-v0.5.0-release.apk"))
        assertEquals("typeway-v0.5.0-release.apk", ApkInstaller.safeApkFileName("  typeway-v0.5.0-release.apk  "))
        assertEquals("update_file.apk", ApkInstaller.safeApkFileName("update file"))
        assertEquals("typeway-update.apk", ApkInstaller.safeApkFileName(""))
        assertEquals("typeway-update.apk", ApkInstaller.safeApkFileName("..."))
        assertEquals("typeway-v0.5.0-release.apk", ApkInstaller.safeApkFileName("typeway-v0.5.0-release.APK"))
    }

    @Test
    fun `downloader rejects non-https and non-github URLs before any network access`() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "typeway-download-test-${System.nanoTime()}")
        val destination = File(tempDir, "update.apk")
        try {
            val httpError = runCatching {
                SimpleHttpClient.download("http://github.com/Filmowca/Typeway-Launcher/release.apk", destination)
            }.exceptionOrNull()
            assertTrue(httpError is IOException)

            val hostError = runCatching {
                SimpleHttpClient.download("https://example.com/typeway-v0.5.0-release.apk", destination)
            }.exceptionOrNull()
            assertTrue(hostError is IOException)
            assertTrue(!destination.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
