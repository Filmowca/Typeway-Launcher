package com.typeway.launcher.usage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageTimeReminderLogicTest {

    private val launcherPkg = "com.typeway.launcher"
    private val socialPkg = "com.instagram.android"
    private val videoPkg = "com.google.android.youtube"
    private val monitored = setOf(socialPkg, videoPkg)

    private fun minutes(min: Long): Long = min * 60_000L

    @Test
    fun `fires notifications sequentially at 5, 15, 30 and 60 minutes without duplicates`() {
        var state = UsageTimeReminderLogic.UsageTrackerState()

        // Enter Instagram at t = 0
        val start = UsageTimeReminderLogic.onForegroundUpdate(
            state = state,
            foregroundPackage = socialPkg,
            nowElapsedMs = 0L,
            isScreenInteractive = true,
            monitoredPackages = monitored,
            launcherPackage = launcherPkg,
        )
        state = start.state
        assertTrue(start.alerts.isEmpty())
        assertEquals(minutes(5), UsageTimeReminderLogic.msUntilNextThreshold(state, 0L))

        // At 4 min 59 s -> no alert yet
        val before5 = UsageTimeReminderLogic.evaluateThresholds(state, minutes(5) - 1_000L, monitored)
        assertTrue(before5.alerts.isEmpty())

        // At 5 min -> 5 min alert
        val at5 = UsageTimeReminderLogic.evaluateThresholds(state, minutes(5), monitored)
        state = at5.state
        assertEquals(1, at5.alerts.size)
        assertEquals(5, at5.alerts.single().thresholdMinutes)
        assertEquals(socialPkg, at5.alerts.single().packageName)
        assertEquals(minutes(10), UsageTimeReminderLogic.msUntilNextThreshold(state, minutes(5)))

        // Re-evaluating at 5 min 30 s -> no duplicate 5 min alert
        val at5Half = UsageTimeReminderLogic.evaluateThresholds(state, minutes(5) + 30_000L, monitored)
        assertTrue(at5Half.alerts.isEmpty())

        // At 15 min -> 15 min alert
        val at15 = UsageTimeReminderLogic.evaluateThresholds(state, minutes(15), monitored)
        state = at15.state
        assertEquals(1, at15.alerts.size)
        assertEquals(15, at15.alerts.single().thresholdMinutes)
        assertEquals(minutes(15), UsageTimeReminderLogic.msUntilNextThreshold(state, minutes(15)))

        // At 30 min -> 30 min alert
        val at30 = UsageTimeReminderLogic.evaluateThresholds(state, minutes(30), monitored)
        state = at30.state
        assertEquals(1, at30.alerts.size)
        assertEquals(30, at30.alerts.single().thresholdMinutes)
        assertEquals(minutes(30), UsageTimeReminderLogic.msUntilNextThreshold(state, minutes(30)))

        // At 60 min (1 hour) -> 60 min alert
        val at60 = UsageTimeReminderLogic.evaluateThresholds(state, minutes(60), monitored)
        state = at60.state
        assertEquals(1, at60.alerts.size)
        assertEquals(60, at60.alerts.single().thresholdMinutes)

        // After 60 min -> all thresholds notified, no further threshold timer needed
        assertNull(UsageTimeReminderLogic.msUntilNextThreshold(state, minutes(61)))
        val at75 = UsageTimeReminderLogic.evaluateThresholds(state, minutes(75), monitored)
        assertTrue(at75.alerts.isEmpty())
    }

    @Test
    fun `brief interruption under 3 minutes pauses without resetting session`() {
        var state = UsageTimeReminderLogic.onForegroundUpdate(
            state = UsageTimeReminderLogic.UsageTrackerState(),
            foregroundPackage = socialPkg,
            nowElapsedMs = 0L,
            isScreenInteractive = true,
            monitoredPackages = monitored,
            launcherPackage = launcherPkg,
        ).state

        // Leave to launcher Home after 4 minutes
        state = UsageTimeReminderLogic.onForegroundUpdate(
            state = state,
            foregroundPackage = launcherPkg,
            nowElapsedMs = minutes(4),
            isScreenInteractive = true,
            monitoredPackages = monitored,
            launcherPackage = launcherPkg,
        ).state
        assertNull(state.activePackage)

        // Spend 2 minutes on Home (total wall time 6 min, but app time still 4 min) -> no alert!
        val whilePaused = UsageTimeReminderLogic.evaluateThresholds(state, minutes(6), monitored)
        assertTrue(whilePaused.alerts.isEmpty())

        // Return to Instagram within 2 minutes (inside 3-min grace period)
        state = UsageTimeReminderLogic.onForegroundUpdate(
            state = state,
            foregroundPackage = socialPkg,
            nowElapsedMs = minutes(6),
            isScreenInteractive = true,
            monitoredPackages = monitored,
            launcherPackage = launcherPkg,
        ).state
        assertEquals(minutes(1), UsageTimeReminderLogic.msUntilNextThreshold(state, minutes(6)))

        // 1 minute later (total active time = 4 + 1 = 5 min) -> 5 min alert fires!
        val at5Active = UsageTimeReminderLogic.evaluateThresholds(state, minutes(7), monitored)
        assertEquals(5, at5Active.alerts.single().thresholdMinutes)
    }

    @Test
    fun `staying away longer than grace period resets session for a fresh start later`() {
        var state = UsageTimeReminderLogic.onForegroundUpdate(
            state = UsageTimeReminderLogic.UsageTrackerState(),
            foregroundPackage = socialPkg,
            nowElapsedMs = 0L,
            isScreenInteractive = true,
            monitoredPackages = monitored,
            launcherPackage = launcherPkg,
        ).state

        // Reach 5 min alert, then exit at 6 min
        state = UsageTimeReminderLogic.evaluateThresholds(state, minutes(5), monitored).state
        state = UsageTimeReminderLogic.onForegroundUpdate(
            state = state,
            foregroundPackage = launcherPkg,
            nowElapsedMs = minutes(6),
            isScreenInteractive = true,
            monitoredPackages = monitored,
            launcherPackage = launcherPkg,
        ).state

        // Re-open 10 minutes later (> 3 min grace period) -> fresh session!
        state = UsageTimeReminderLogic.onForegroundUpdate(
            state = state,
            foregroundPackage = socialPkg,
            nowElapsedMs = minutes(16),
            isScreenInteractive = true,
            monitoredPackages = monitored,
            launcherPackage = launcherPkg,
        ).state
        assertEquals(minutes(5), UsageTimeReminderLogic.msUntilNextThreshold(state, minutes(16)))

        val fresh5 = UsageTimeReminderLogic.evaluateThresholds(state, minutes(21), monitored)
        assertEquals(5, fresh5.alerts.single().thresholdMinutes)
    }

    @Test
    fun `screen off pauses active session and stops background timer`() {
        var state = UsageTimeReminderLogic.onForegroundUpdate(
            state = UsageTimeReminderLogic.UsageTrackerState(),
            foregroundPackage = videoPkg,
            nowElapsedMs = 0L,
            isScreenInteractive = true,
            monitoredPackages = monitored,
            launcherPackage = launcherPkg,
        ).state

        // Screen locks at 3 min
        state = UsageTimeReminderLogic.onForegroundUpdate(
            state = state,
            foregroundPackage = videoPkg,
            nowElapsedMs = minutes(3),
            isScreenInteractive = false,
            monitoredPackages = monitored,
            launcherPackage = launcherPkg,
        ).state

        assertNull(state.activePackage)
        assertNull(
            UsageTimeReminderLogic.nextTimerDelayMs(
                state = state,
                nowElapsedMs = minutes(3),
                isScreenInteractive = false,
                isLauncherInForeground = false,
                hasRealtimeAccessibility = false,
                hasUsageStatsPermission = true,
                monitoredPackages = monitored,
            ),
        )
    }

    @Test
    fun `transient keyboard and systemui overlays do not interrupt active session`() {
        val imePkg = "com.samsung.android.honeyboard"
        val transients = UsageTimeReminderLogic.DEFAULT_TRANSIENT_PACKAGES + imePkg

        var state = UsageTimeReminderLogic.onForegroundUpdate(
            state = UsageTimeReminderLogic.UsageTrackerState(),
            foregroundPackage = socialPkg,
            nowElapsedMs = 0L,
            isScreenInteractive = true,
            monitoredPackages = monitored,
            launcherPackage = launcherPkg,
            transientOverlayPackages = transients,
        ).state

        // Keyboard opens at 2 min -> session keeps running uninterrupted
        state = UsageTimeReminderLogic.onForegroundUpdate(
            state = state,
            foregroundPackage = imePkg,
            nowElapsedMs = minutes(2),
            isScreenInteractive = true,
            monitoredPackages = monitored,
            launcherPackage = launcherPkg,
            transientOverlayPackages = transients,
        ).state
        assertEquals(socialPkg, state.activePackage)

        // SystemUI volume overlay at 4 min -> session keeps running uninterrupted
        state = UsageTimeReminderLogic.onForegroundUpdate(
            state = state,
            foregroundPackage = "com.android.systemui",
            nowElapsedMs = minutes(4),
            isScreenInteractive = true,
            monitoredPackages = monitored,
            launcherPackage = launcherPkg,
            transientOverlayPackages = transients,
        ).state
        assertEquals(socialPkg, state.activePackage)

        // At 5 min -> 5 min alert fires right on schedule
        val at5 = UsageTimeReminderLogic.evaluateThresholds(state, minutes(5), monitored)
        assertEquals(5, at5.alerts.single().thresholdMinutes)
    }
}
