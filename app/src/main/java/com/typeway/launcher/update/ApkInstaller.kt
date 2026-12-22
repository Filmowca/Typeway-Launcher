package com.typeway.launcher.update

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

/** Outcome of handing a downloaded update APK to the system package installer. */
sealed interface ApkInstallOutcome {
    data object InstallerLaunched : ApkInstallOutcome
    data object PermissionRequired : ApkInstallOutcome
    data object Failed : ApkInstallOutcome
}

/**
 * Installs downloaded update APKs through Android's system package installer.
 *
 * - Files live in `cacheDir/updates/`, exposed read-only via the app's `FileProvider`
 *   (`${applicationId}.fileprovider`, declared `<cache-path name="updates" path="updates/" />`).
 * - The install intent carries `FLAG_GRANT_READ_URI_PERMISSION | FLAG_ACTIVITY_NEW_TASK` (plus a
 *   ClipData URI for compatibility) so the installer can read the APK on Android 15/16.
 * - On Android 8+ the user must allow "Install unknown apps" for Typeway. If
 *   `canRequestPackageInstalls()` is false we surface [ApkInstallOutcome.PermissionRequired] so
 *   the caller can open `ACTION_MANAGE_UNKNOWN_APP_SOURCES` and retry once granted.
 */
object ApkInstaller {

    const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    private const val UPDATE_DIR_NAME = "updates"

    /** Directory inside the app cache that backs the FileProvider `cache-path` for updates. */
    fun updatesDirectory(context: Context): File =
        File(context.applicationContext.cacheDir, UPDATE_DIR_NAME).apply { mkdirs() }

    /** Sanitizes a GitHub asset name into a safe local filename ending in `.apk`. */
    fun safeApkFileName(assetName: String): String {
        val base = assetName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trimStart('.')
            .ifBlank { "typeway-update.apk" }
        return if (base.endsWith(".apk", ignoreCase = true)) {
            base.dropLast(4) + ".apk"
        } else {
            "$base.apk"
        }
    }

    fun apkFile(context: Context, assetName: String): File =
        File(updatesDirectory(context), safeApkFileName(assetName))

    /** Removes stale downloaded APKs before starting a new download. */
    fun clearCachedApks(context: Context) {
        runCatching {
            updatesDirectory(context).listFiles()?.forEach { file ->
                if (file.isFile) file.delete()
            }
        }
    }

    /** Whether Typeway may currently request package installs ("Install unknown apps"). */
    fun canRequestPackageInstalls(context: Context): Boolean =
        context.applicationContext.packageManager.canRequestPackageInstalls()

    /** Opens the system screen that lets the user allow Typeway to install unknown apps. */
    fun openUnknownSourcesSettings(context: Context): Boolean {
        val appContext = context.applicationContext
        val packageUri = Uri.parse("package:${appContext.packageName}")
        val appSpecific = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { appContext.startActivity(appSpecific) }.isSuccess) return true
        val fallback = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { appContext.startActivity(fallback) }.isSuccess
    }

    /**
     * Builds the package-installer intent for [apkFile] or returns null if the file cannot be
     * exposed through the configured FileProvider.
     */
    fun buildInstallIntent(context: Context, apkFile: File): Intent? {
        val appContext = context.applicationContext
        val uri = runCatching {
            FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apkFile,
            )
        }.getOrNull() ?: return null
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            clipData = ClipData.newRawUri("apk", uri)
        }
    }

    /** Handles [apkFile] only if the user already granted "Install unknown apps". */
    fun install(context: Context, apkFile: File): ApkInstallOutcome {
        val appContext = context.applicationContext
        if (!apkFile.isFile || apkFile.length() == 0L) return ApkInstallOutcome.Failed
        if (!canRequestPackageInstalls(appContext)) return ApkInstallOutcome.PermissionRequired
        val intent = buildInstallIntent(appContext, apkFile) ?: return ApkInstallOutcome.Failed
        return if (runCatching { appContext.startActivity(intent) }.isSuccess) {
            ApkInstallOutcome.InstallerLaunched
        } else {
            ApkInstallOutcome.Failed
        }
    }
}
