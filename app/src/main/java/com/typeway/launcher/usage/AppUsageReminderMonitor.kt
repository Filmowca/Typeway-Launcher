package com.typeway.launcher.usage

import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.os.SystemClock
import com.typeway.launcher.data.SettingsRepository
import com.typeway.launcher.service.TypewayAccessibilityService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Battery-conscious hybrid coordinator for opt-in app usage time notifications (5/15/30/60 min).
 *
 * - Completely dormant (zero receivers, zero timers, zero alarms) when disabled or when no apps
 *   have usage reminders enabled.
 * - Combines instant signals from launcher app launches, launcher Home resumes, screen lock/off
 *   events, and optional [TypewayAccessibilityService] window transitions with
 *   `UsageStatsManager` (`PACKAGE_USAGE_STATS`) verification and non-wakeup `AlarmManager`
 *   checkpoints so notifications fire reliably at 5m, 15m, 30m, and 60m without a ForegroundService.
 */
class AppUsageReminderMonitor private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val settingsRepository = SettingsRepository(appContext)
    private val powerManager = appContext.getSystemService(PowerManager::class.java)
    private val keyguardManager = appContext.getSystemService(KeyguardManager::class.java)
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val lock = Any()
    private var trackerState = UsageTimeReminderLogic.UsageTrackerState()
    private var enabled: Boolean = true
    private var monitoredPackages: Set<String> = emptySet()
    private var launcherInForeground: Boolean = false
    private var timerJob: Job? = null
    private var screenReceiverRegistered: Boolean = false
    private var cachedImePackages: Set<String> = emptySet()
    private var lastImeRefreshElapsedMs: Long = 0L

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> handleScreenInteractiveChanged(interactive = false)
                Intent.ACTION_SCREEN_ON,
                Intent.ACTION_USER_PRESENT,
                -> handleScreenInteractiveChanged(interactive = isDeviceInteractiveAndUnlocked())
            }
        }
    }

    init {
        scope.launch {
            settingsRepository.settings
                .map { it.usageRemindersEnabled to it.usageReminderPackages }
                .distinctUntilChanged()
                .collect { (isEnabled, packages) ->
                    updateConfiguration(isEnabled, packages)
                }
        }
    }

    private fun updateConfiguration(isEnabled: Boolean, packages: Set<String>) {
        val activePackages = if (isEnabled) packages else emptySet()
        var alerts = emptyList<UsageTimeReminderLogic.UsageThresholdAlert>()
        synchronized(lock) {
            enabled = isEnabled
            monitoredPackages = activePackages
            if (activePackages.isEmpty()) {
                trackerState = UsageTimeReminderLogic.UsageTrackerState()
                timerJob?.cancel()
                timerJob = null
                cancelBackupAlarmLocked()
                unregisterScreenReceiverLocked()
                return
            }
            registerScreenReceiverLocked()
            val outcome = UsageTimeReminderLogic.evaluateThresholds(
                state = trackerState,
                nowElapsedMs = SystemClock.elapsedRealtime(),
                monitoredPackages = activePackages,
            )
            trackerState = outcome.state
            alerts = outcome.alerts
            rescheduleLocked()
        }
        dispatchAlerts(alerts)
    }

    /** Called immediately when Typeway launches an app from Search, Favorites, Folder, or A–Z. */
    fun onAppLaunchedFromLauncher(packageName: String) {
        if (packageName.isBlank()) return
        val alerts: List<UsageTimeReminderLogic.UsageThresholdAlert>
        synchronized(lock) {
            launcherInForeground = false
            if (!enabled || monitoredPackages.isEmpty()) return
            val now = SystemClock.elapsedRealtime()
            val outcome = UsageTimeReminderLogic.onForegroundUpdate(
                state = trackerState,
                foregroundPackage = packageName,
                nowElapsedMs = now,
                isScreenInteractive = isDeviceInteractiveAndUnlocked(),
                monitoredPackages = monitoredPackages,
                launcherPackage = appContext.packageName,
                transientOverlayPackages = transientPackagesLocked(now),
            )
            trackerState = outcome.state
            alerts = outcome.alerts
            rescheduleLocked()
        }
        dispatchAlerts(alerts)
    }

    /** Called when Typeway Home or Settings resumes in the foreground (pauses active app timers). */
    fun onLauncherResumed() {
        val alerts: List<UsageTimeReminderLogic.UsageThresholdAlert>
        synchronized(lock) {
            launcherInForeground = true
            if (!enabled || monitoredPackages.isEmpty()) return
            val now = SystemClock.elapsedRealtime()
            val outcome = UsageTimeReminderLogic.onForegroundUpdate(
                state = trackerState,
                foregroundPackage = appContext.packageName,
                nowElapsedMs = now,
                isScreenInteractive = true,
                monitoredPackages = monitoredPackages,
                launcherPackage = appContext.packageName,
                transientOverlayPackages = transientPackagesLocked(now),
            )
            trackerState = outcome.state
            alerts = outcome.alerts
            rescheduleLocked()
        }
        dispatchAlerts(alerts)
    }

    /** Called when Typeway leaves the foreground (user opened an app or switched via Recents). */
    fun onLauncherStopped() {
        synchronized(lock) {
            launcherInForeground = false
            if (!enabled || monitoredPackages.isEmpty()) return
            rescheduleLocked()
        }
    }

    /** Called in realtime by [TypewayAccessibilityService] when enabled (`TYPE_WINDOW_STATE_CHANGED`). */
    fun onAccessibilityWindowChanged(packageName: String?) {
        if (packageName.isNullOrBlank()) return
        val alerts: List<UsageTimeReminderLogic.UsageThresholdAlert>
        synchronized(lock) {
            if (!enabled || monitoredPackages.isEmpty()) return
            if (packageName == appContext.packageName) {
                launcherInForeground = true
            }
            val now = SystemClock.elapsedRealtime()
            val outcome = UsageTimeReminderLogic.onForegroundUpdate(
                state = trackerState,
                foregroundPackage = packageName,
                nowElapsedMs = now,
                isScreenInteractive = isDeviceInteractiveAndUnlocked(),
                monitoredPackages = monitoredPackages,
                launcherPackage = appContext.packageName,
                transientOverlayPackages = transientPackagesLocked(now),
            )
            trackerState = outcome.state
            alerts = outcome.alerts
            rescheduleLocked()
        }
        dispatchAlerts(alerts)
    }

    /** Called when a package is uninstalled so any active session for it is discarded cleanly. */
    fun onPackageRemoved(packageName: String) {
        synchronized(lock) {
            if (packageName !in trackerState.sessions && trackerState.activePackage != packageName) return
            trackerState = UsageTimeReminderLogic.UsageTrackerState(
                sessions = trackerState.sessions - packageName,
                activePackage = trackerState.activePackage?.takeUnless { it == packageName },
            )
            rescheduleLocked()
        }
    }

    /** Periodic or alarm-driven checkpoint. */
    fun onCheckpoint() {
        scope.launch { runCheckpoint() }
    }

    private fun handleScreenInteractiveChanged(interactive: Boolean) {
        val alerts: List<UsageTimeReminderLogic.UsageThresholdAlert>
        synchronized(lock) {
            if (!enabled || monitoredPackages.isEmpty()) return
            val now = SystemClock.elapsedRealtime()
            val currentForeground = if (interactive && UsageStatsAccess.isUsageAccessGranted(appContext)) {
                UsageStatsAccess.queryCurrentForegroundPackage(
                    context = appContext,
                    ignoredPackages = transientPackagesLocked(now),
                )
            } else {
                trackerState.activePackage
            }
            val outcome = UsageTimeReminderLogic.onForegroundUpdate(
                state = trackerState,
                foregroundPackage = currentForeground,
                nowElapsedMs = now,
                isScreenInteractive = interactive,
                monitoredPackages = monitoredPackages,
                launcherPackage = appContext.packageName,
                transientOverlayPackages = transientPackagesLocked(now),
            )
            trackerState = outcome.state
            alerts = outcome.alerts
            rescheduleLocked()
        }
        dispatchAlerts(alerts)
    }

    private fun runCheckpoint() {
        val alerts: List<UsageTimeReminderLogic.UsageThresholdAlert>
        synchronized(lock) {
            if (!enabled || monitoredPackages.isEmpty()) return
            val now = SystemClock.elapsedRealtime()
            val interactive = isDeviceInteractiveAndUnlocked()
            val transients = transientPackagesLocked(now)
            val hasUsageStats = UsageStatsAccess.isUsageAccessGranted(appContext)
            val queriedPkg = if (interactive && hasUsageStats) {
                UsageStatsAccess.queryCurrentForegroundPackage(
                    context = appContext,
                    ignoredPackages = transients,
                )
            } else {
                null
            }
            val effectiveForeground = when {
                !interactive -> null
                launcherInForeground -> appContext.packageName
                queriedPkg != null -> queriedPkg
                else -> trackerState.activePackage
            }
            val outcome = UsageTimeReminderLogic.onForegroundUpdate(
                state = trackerState,
                foregroundPackage = effectiveForeground,
                nowElapsedMs = now,
                isScreenInteractive = interactive,
                monitoredPackages = monitoredPackages,
                launcherPackage = appContext.packageName,
                transientOverlayPackages = transients,
            )
            val evaluated = UsageTimeReminderLogic.evaluateThresholds(
                state = outcome.state,
                nowElapsedMs = now,
                monitoredPackages = monitoredPackages,
            )
            trackerState = evaluated.state
            alerts = outcome.alerts + evaluated.alerts
            rescheduleLocked()
        }
        dispatchAlerts(alerts)
    }

    private fun rescheduleLocked() {
        timerJob?.cancel()
        timerJob = null
        val now = SystemClock.elapsedRealtime()
        val interactive = isDeviceInteractiveAndUnlocked()
        val hasRealtimeA11y = TypewayAccessibilityService.isRunning()
        val hasUsageStats = UsageStatsAccess.isUsageAccessGranted(appContext)

        val delayMs = UsageTimeReminderLogic.nextTimerDelayMs(
            state = trackerState,
            nowElapsedMs = now,
            isScreenInteractive = interactive,
            isLauncherInForeground = launcherInForeground,
            hasRealtimeAccessibility = hasRealtimeA11y,
            hasUsageStatsPermission = hasUsageStats,
            monitoredPackages = monitoredPackages,
        )

        if (delayMs != null) {
            timerJob = scope.launch {
                delay(delayMs)
                runCheckpoint()
            }
        }

        val thresholdDelay = if (interactive) {
            UsageTimeReminderLogic.msUntilNextThreshold(trackerState, now)
        } else {
            null
        }
        if (thresholdDelay != null) {
            scheduleBackupAlarmLocked(now + thresholdDelay)
        } else {
            cancelBackupAlarmLocked()
        }
    }

    private fun scheduleBackupAlarmLocked(triggerAtElapsedMs: Long) {
        val am = alarmManager ?: return
        val pending = alarmPendingIntent(PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            ?: return
        runCatching {
            am.setWindow(
                AlarmManager.ELAPSED_REALTIME,
                triggerAtElapsedMs,
                ALARM_WINDOW_LENGTH_MS,
                pending,
            )
        }
    }

    private fun cancelBackupAlarmLocked() {
        val am = alarmManager ?: return
        val pending = alarmPendingIntent(PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            ?: return
        runCatching {
            am.cancel(pending)
            pending.cancel()
        }
    }

    private fun alarmPendingIntent(flags: Int): PendingIntent? = runCatching {
        val intent = Intent(appContext, UsageReminderAlarmReceiver::class.java).apply {
            action = ACTION_USAGE_CHECKPOINT
        }
        PendingIntent.getBroadcast(appContext, ALARM_REQUEST_CODE, intent, flags)
    }.getOrNull()

    private fun registerScreenReceiverLocked() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        runCatching {
            appContext.registerReceiver(screenReceiver, filter)
            screenReceiverRegistered = true
        }
    }

    private fun unregisterScreenReceiverLocked() {
        if (!screenReceiverRegistered) return
        runCatching { appContext.unregisterReceiver(screenReceiver) }
        screenReceiverRegistered = false
    }

    private fun isDeviceInteractiveAndUnlocked(): Boolean {
        val interactive = runCatching { powerManager?.isInteractive != false }.getOrDefault(true)
        if (!interactive) return false
        val locked = runCatching { keyguardManager?.isKeyguardLocked == true }.getOrDefault(false)
        return !locked
    }

    private fun transientPackagesLocked(nowElapsedMs: Long): Set<String> {
        if (cachedImePackages.isEmpty() || nowElapsedMs - lastImeRefreshElapsedMs > IME_CACHE_TTL_MS) {
            cachedImePackages = UsageStatsAccess.enabledImePackages(appContext)
            lastImeRefreshElapsedMs = nowElapsedMs
        }
        return UsageTimeReminderLogic.DEFAULT_TRANSIENT_PACKAGES + cachedImePackages
    }

    private fun dispatchAlerts(alerts: List<UsageTimeReminderLogic.UsageThresholdAlert>) {
        if (alerts.isEmpty()) return
        for (alert in alerts.distinctBy { it.packageName to it.thresholdMinutes }) {
            val todayMinutes = UsageStatsAccess.queryTodayUsageMinutes(appContext, alert.packageName)
            UsageReminderNotifier.showThresholdNotification(
                context = appContext,
                packageName = alert.packageName,
                thresholdMinutes = alert.thresholdMinutes,
                todayTotalMinutes = todayMinutes,
            )
        }
    }

    companion object {
        const val ACTION_USAGE_CHECKPOINT = "com.typeway.launcher.action.USAGE_REMINDER_CHECKPOINT"
        private const val ALARM_REQUEST_CODE = 7401
        private const val ALARM_WINDOW_LENGTH_MS = 10_000L
        private const val IME_CACHE_TTL_MS = 5L * 60_000L

        @Volatile
        private var instance: AppUsageReminderMonitor? = null

        fun getInstance(context: Context): AppUsageReminderMonitor {
            val existing = instance
            if (existing != null) return existing
            return synchronized(this) {
                instance ?: AppUsageReminderMonitor(context.applicationContext).also { instance = it }
            }
        }
    }
}
