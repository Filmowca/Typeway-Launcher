package com.typeway.launcher.usage

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.ZoneId

/**
 * Opt-in permission checks, settings deep links, and UsageStatsManager queries for app usage time
 * reminders. Never stores or transmits usage history off-device.
 */
object UsageStatsAccess {

    private const val FOREGROUND_LOOKBACK_MS = 2L * 60L * 60L * 1_000L

    fun isUsageAccessGranted(context: Context): Boolean = runCatching {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        when (mode) {
            AppOpsManager.MODE_ALLOWED -> true
            AppOpsManager.MODE_DEFAULT ->
                context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                    PackageManager.PERMISSION_GRANTED
            else -> false
        }
    }.getOrDefault(false)

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun openUsageAccessSettings(context: Context): Boolean {
        val perPackage = Intent(
            Settings.ACTION_USAGE_ACCESS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(perPackage) }.isSuccess) return true

        val general = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(general) }.isSuccess
    }

    fun openNotificationSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    /** Enabled input-method (IME keyboard) packages so opening a keyboard doesn't pause timers. */
    fun enabledImePackages(context: Context): Set<String> = runCatching {
        val imm = context.getSystemService(InputMethodManager::class.java) ?: return emptySet()
        imm.enabledInputMethodList.mapNotNull { it.packageName?.takeIf(String::isNotBlank) }.toSet()
    }.getOrDefault(emptySet())

    /**
     * Queries UsageStatsManager for the most recent resumed foreground package (ignoring known
     * transient overlay/IME packages). Returns null if Usage Access is not granted or no event is
     * available in the lookback window.
     */
    fun queryCurrentForegroundPackage(
        context: Context,
        ignoredPackages: Set<String>,
        nowWallMs: Long = System.currentTimeMillis(),
    ): String? {
        if (!isUsageAccessGranted(context)) return null
        val manager = context.getSystemService(UsageStatsManager::class.java) ?: return null
        val startWallMs = (nowWallMs - FOREGROUND_LOOKBACK_MS).coerceAtLeast(0L)
        return runCatching {
            val events = manager.queryEvents(startWallMs, nowWallMs) ?: return null
            val event = UsageEvents.Event()
            var latestPkg: String? = null
            var latestTs = Long.MIN_VALUE
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                if (pkg in ignoredPackages) continue
                val type = event.eventType
                @Suppress("DEPRECATION")
                val isResumed = type == UsageEvents.Event.ACTIVITY_RESUMED ||
                    type == UsageEvents.Event.MOVE_TO_FOREGROUND
                if (isResumed && event.timeStamp >= latestTs) {
                    latestTs = event.timeStamp
                    latestPkg = pkg
                }
            }
            latestPkg
        }.getOrNull()
    }

    /** Optional helper returning today's cumulative foreground minutes for [packageName]. */
    fun queryTodayUsageMinutes(
        context: Context,
        packageName: String,
        nowWallMs: Long = System.currentTimeMillis(),
    ): Int? {
        if (!isUsageAccessGranted(context)) return null
        val manager = context.getSystemService(UsageStatsManager::class.java) ?: return null
        return runCatching {
            val startOfDayMs = LocalDate.now()
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
            val stats = manager.queryAndAggregateUsageStats(startOfDayMs, nowWallMs)
            val totalMs = stats[packageName]?.totalTimeInForeground ?: return null
            if (totalMs <= 0L) null else (totalMs / 60_000L).toInt()
        }.getOrNull()
    }
}
