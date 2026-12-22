package com.typeway.launcher.permissions

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings

/** Shared system-status checks and safe deep links for onboarding, Settings and Permissions Hub. */
object DeviceStatus {

    fun isDefaultLauncher(context: Context): Boolean {
        val appContext = context.applicationContext
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = appContext.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == appContext.packageName
    }

    fun openHomeSettings(context: Context): Boolean {
        val appContext = context.applicationContext
        val primary = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { appContext.startActivity(primary) }.isSuccess) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val fallback = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { appContext.startActivity(fallback) }.isSuccess) return true
        }
        return false
    }

    fun openAppDetails(context: Context): Boolean {
        val appContext = context.applicationContext
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", appContext.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { appContext.startActivity(intent) }.isSuccess
    }

    /** Opens the "All files access" screen for Typeway on Android 11+, or app details on older APIs. */
    fun openAllFilesAccessSettings(context: Context): Boolean {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val packageUri = Uri.parse("package:${appContext.packageName}")
            val specific = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, packageUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { appContext.startActivity(specific) }.isSuccess) return true
            val general = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { appContext.startActivity(general) }.isSuccess) return true
        }
        return openAppDetails(appContext)
    }
}
