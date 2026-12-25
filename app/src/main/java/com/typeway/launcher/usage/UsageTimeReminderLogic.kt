package com.typeway.launcher.usage

/**
 * Pure, deterministic session tracker for opt-in app usage time reminders.
 *
 * Fires notifications at exact session milestones: **5 min, 15 min, 30 min, and 60 min (1 hour)**.
 *
 * Design guarantees:
 * - Time only accumulates while the monitored app is actively in the foreground AND the screen is
 *   interactive (unlocked/on).
 * - Transient system overlays (soft keyboards / IME, SystemUI volume/heads-up popups) do not pause
 *   or reset the underlying app's session.
 * - Brief interruptions (e.g. replying to a message or locking the screen for under
 *   [SESSION_GRACE_PERIOD_MS] = 3 minutes) pause the timer without resetting it, resuming cleanly
 *   when the user returns to the same app.
 * - Staying outside an app for [SESSION_GRACE_PERIOD_MS] or longer resets its session so opening
 *   the app later in the day starts a fresh 5 -> 15 -> 30 -> 60 min sequence.
 */
object UsageTimeReminderLogic {

    /** Fixed milestone thresholds in minutes requested by the user: 5m, 15m, 30m, and 60m (1h). */
    val THRESHOLD_MINUTES: List<Int> = listOf(5, 15, 30, 60)

    private const val MINUTE_MS = 60_000L

    /** Pause tolerance before an inactive app's session resets to zero (3 minutes). */
    const val SESSION_GRACE_PERIOD_MS = 3L * MINUTE_MS

    /** Polling slice when relying on UsageStatsManager without realtime Accessibility callbacks. */
    const val USAGE_STATS_POLL_SLICE_MS = 20_000L

    /** Default transient system packages that overlay apps without replacing the user's session. */
    val DEFAULT_TRANSIENT_PACKAGES: Set<String> = setOf(
        "com.android.systemui",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.samsung.android.permissioncontroller",
    )

    data class AppSession(
        val packageName: String,
        val accumulatedMs: Long = 0L,
        val activeSinceElapsedMs: Long? = null,
        val lastPausedAtElapsedMs: Long? = null,
        val notifiedThresholdsMinutes: Set<Int> = emptySet(),
    ) {
        val isActive: Boolean
            get() = activeSinceElapsedMs != null

        fun totalElapsedMs(nowElapsedMs: Long): Long {
            val activeDelta = activeSinceElapsedMs?.let { start ->
                (nowElapsedMs - start).coerceAtLeast(0L)
            } ?: 0L
            return (accumulatedMs + activeDelta).coerceAtLeast(0L)
        }
    }

    data class UsageTrackerState(
        val sessions: Map<String, AppSession> = emptyMap(),
        val activePackage: String? = null,
    )

    data class UsageThresholdAlert(
        val packageName: String,
        val thresholdMinutes: Int,
        val sessionElapsedMs: Long,
    )

    data class EvaluationOutcome(
        val state: UsageTrackerState,
        val alerts: List<UsageThresholdAlert> = emptyList(),
    )

    /**
     * Updates session state when the foreground package or screen interactive state changes, then
     * evaluates whether any threshold milestone has been reached at [nowElapsedMs].
     */
    fun onForegroundUpdate(
        state: UsageTrackerState,
        foregroundPackage: String?,
        nowElapsedMs: Long,
        isScreenInteractive: Boolean,
        monitoredPackages: Set<String>,
        launcherPackage: String,
        transientOverlayPackages: Set<String> = DEFAULT_TRANSIENT_PACKAGES,
    ): EvaluationOutcome {
        if (monitoredPackages.isEmpty()) {
            return EvaluationOutcome(UsageTrackerState())
        }

        // First settle/advance any currently active session up to nowElapsedMs before transitioning.
        val settled = evaluateThresholds(state, nowElapsedMs, monitoredPackages)
        var sessions = pruneExpiredPausedSessions(
            sessions = settled.state.sessions.filterKeys { it in monitoredPackages },
            nowElapsedMs = nowElapsedMs,
        )
        val currentActive = settled.state.activePackage?.takeIf { it in sessions }

        if (!isScreenInteractive) {
            if (currentActive != null) {
                sessions = pauseSession(sessions, currentActive, nowElapsedMs)
            }
            return EvaluationOutcome(
                state = UsageTrackerState(sessions = sessions, activePackage = null),
                alerts = settled.alerts,
            )
        }

        val pkg = foregroundPackage?.trim()?.takeIf { it.isNotEmpty() }
        // Ignore transient overlays (IME keyboard, SystemUI volume/shade) while screen is on.
        if (pkg != null && pkg != launcherPackage && pkg in transientOverlayPackages && pkg !in monitoredPackages) {
            return EvaluationOutcome(
                state = UsageTrackerState(sessions = sessions, activePackage = currentActive),
                alerts = settled.alerts,
            )
        }

        // Unknown foreground package (e.g. UsageStats had no recent transition): keep current state.
        if (pkg == null) {
            return EvaluationOutcome(
                state = UsageTrackerState(sessions = sessions, activePackage = currentActive),
                alerts = settled.alerts,
            )
        }

        if (pkg == currentActive) {
            return EvaluationOutcome(
                state = UsageTrackerState(sessions = sessions, activePackage = currentActive),
                alerts = settled.alerts,
            )
        }

        // Leaving current monitored app -> pause it.
        if (currentActive != null) {
            sessions = pauseSession(sessions, currentActive, nowElapsedMs)
        }

        // Entering a non-monitored app or returning to Typeway Home.
        if (pkg == launcherPackage || pkg !in monitoredPackages) {
            return EvaluationOutcome(
                state = UsageTrackerState(sessions = sessions, activePackage = null),
                alerts = settled.alerts,
            )
        }

        // Entering a monitored app: resume if paused within grace window, else start fresh.
        val previous = sessions[pkg]
        val nextSession = if (previous != null &&
            previous.lastPausedAtElapsedMs != null &&
            (nowElapsedMs - previous.lastPausedAtElapsedMs).coerceAtLeast(0L) <= SESSION_GRACE_PERIOD_MS
        ) {
            previous.copy(
                activeSinceElapsedMs = nowElapsedMs,
                lastPausedAtElapsedMs = null,
            )
        } else {
            AppSession(
                packageName = pkg,
                accumulatedMs = 0L,
                activeSinceElapsedMs = nowElapsedMs,
                lastPausedAtElapsedMs = null,
                notifiedThresholdsMinutes = emptySet(),
            )
        }

        val updatedSessions = sessions + (pkg to nextSession)
        return EvaluationOutcome(
            state = UsageTrackerState(sessions = updatedSessions, activePackage = pkg),
            alerts = settled.alerts,
        )
    }

    /**
     * Checks the currently active session against [THRESHOLD_MINUTES] (`5, 15, 30, 60`).
     * If multiple thresholds were crossed in a single jump, marks all of them as notified and
     * emits only the highest newly reached milestone so the user never gets duplicate bursts.
     */
    fun evaluateThresholds(
        state: UsageTrackerState,
        nowElapsedMs: Long,
        monitoredPackages: Set<String>,
    ): EvaluationOutcome {
        val activePkg = state.activePackage ?: return EvaluationOutcome(state)
        if (activePkg !in monitoredPackages) {
            val cleaned = state.sessions - activePkg
            return EvaluationOutcome(UsageTrackerState(sessions = cleaned, activePackage = null))
        }
        val session = state.sessions[activePkg] ?: return EvaluationOutcome(
            state.copy(activePackage = null),
        )
        if (!session.isActive) return EvaluationOutcome(state)

        val elapsedMs = session.totalElapsedMs(nowElapsedMs)
        val newlyCrossed = THRESHOLD_MINUTES.filter { minutes ->
            minutes !in session.notifiedThresholdsMinutes && elapsedMs >= minutes * MINUTE_MS
        }
        if (newlyCrossed.isEmpty()) return EvaluationOutcome(state)

        val highest = newlyCrossed.max()
        val updatedSession = session.copy(
            notifiedThresholdsMinutes = session.notifiedThresholdsMinutes + newlyCrossed,
        )
        val alert = UsageThresholdAlert(
            packageName = activePkg,
            thresholdMinutes = highest,
            sessionElapsedMs = elapsedMs,
        )
        return EvaluationOutcome(
            state = state.copy(sessions = state.sessions + (activePkg to updatedSession)),
            alerts = listOf(alert),
        )
    }

    /**
     * Exact milliseconds until the next un-notified milestone for the active session, or null when
     * no monitored app is active or all milestones (up to 60 min) have already been notified.
     */
    fun msUntilNextThreshold(
        state: UsageTrackerState,
        nowElapsedMs: Long,
    ): Long? {
        val activePkg = state.activePackage ?: return null
        val session = state.sessions[activePkg] ?: return null
        if (!session.isActive) return null
        val elapsedMs = session.totalElapsedMs(nowElapsedMs)
        val nextMinutes = THRESHOLD_MINUTES.firstOrNull { minutes ->
            minutes !in session.notifiedThresholdsMinutes
        } ?: return null
        return ((nextMinutes * MINUTE_MS) - elapsedMs).coerceAtLeast(1L)
    }

    /**
     * Computes the next wake/check delay for the in-process timer:
     * - When an active monitored session exists: exact time to the next milestone (or capped to
     *   [USAGE_STATS_POLL_SLICE_MS] when relying on UsageStats polling so app exits are detected).
     * - When no monitored app is active right now, but the user left the launcher while UsageStats
     *   is enabled (and realtime Accessibility callbacks are not active): [USAGE_STATS_POLL_SLICE_MS]
     *   so switching into a monitored app from Recents/notifications is caught promptly.
     * - Otherwise: null (completely idle, zero timers).
     */
    fun nextTimerDelayMs(
        state: UsageTrackerState,
        nowElapsedMs: Long,
        isScreenInteractive: Boolean,
        isLauncherInForeground: Boolean,
        hasRealtimeAccessibility: Boolean,
        hasUsageStatsPermission: Boolean,
        monitoredPackages: Set<String>,
    ): Long? {
        if (!isScreenInteractive || monitoredPackages.isEmpty()) return null

        val untilThreshold = msUntilNextThreshold(state, nowElapsedMs)
        if (untilThreshold != null) {
            return if (hasRealtimeAccessibility || !hasUsageStatsPermission) {
                untilThreshold
            } else {
                minOf(untilThreshold, USAGE_STATS_POLL_SLICE_MS)
            }
        }

        // No active monitored session (or 60m already notified): only poll while outside the
        // launcher if UsageStats is available and Accessibility is not providing push events.
        if (!isLauncherInForeground && hasUsageStatsPermission && !hasRealtimeAccessibility) {
            return USAGE_STATS_POLL_SLICE_MS
        }
        return null
    }

    private fun pauseSession(
        sessions: Map<String, AppSession>,
        packageName: String,
        nowElapsedMs: Long,
    ): Map<String, AppSession> {
        val current = sessions[packageName] ?: return sessions
        if (!current.isActive) return sessions
        val updated = current.copy(
            accumulatedMs = current.totalElapsedMs(nowElapsedMs),
            activeSinceElapsedMs = null,
            lastPausedAtElapsedMs = nowElapsedMs,
        )
        return sessions + (packageName to updated)
    }

    private fun pruneExpiredPausedSessions(
        sessions: Map<String, AppSession>,
        nowElapsedMs: Long,
    ): Map<String, AppSession> = sessions.filterValues { session ->
        session.isActive || (
            session.lastPausedAtElapsedMs != null &&
                (nowElapsedMs - session.lastPausedAtElapsedMs).coerceAtLeast(0L) <= SESSION_GRACE_PERIOD_MS
            )
    }
}
