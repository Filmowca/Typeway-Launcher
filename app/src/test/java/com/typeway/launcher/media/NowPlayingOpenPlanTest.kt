package com.typeway.launcher.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NowPlayingOpenPlanTest {

    @Test
    fun `fallback attempt order is sessionActivity then launch intent then LauncherApps`() {
        assertEquals(
            listOf(
                PlayerOpenAttempt.SESSION_ACTIVITY,
                PlayerOpenAttempt.LAUNCH_INTENT,
                PlayerOpenAttempt.LAUNCHER_APPS,
            ),
            NowPlayingOpenPlan.attemptOrder(),
        )
        assertEquals(
            NowPlayingOpenPlan.attemptOrder(),
            NowPlayingOpenPlan.attempts(hasSessionActivity = true),
        )
        assertEquals(
            listOf(PlayerOpenAttempt.LAUNCH_INTENT, PlayerOpenAttempt.LAUNCHER_APPS),
            NowPlayingOpenPlan.attempts(hasSessionActivity = false),
        )
    }

    @Test
    fun `attemptToOpen walks all fallbacks in order until one succeeds`() {
        val tried = mutableListOf<PlayerOpenAttempt>()
        val result = NowPlayingOpenPlan.attemptToOpen(hasSessionActivity = true) { attempt ->
            tried += attempt
            attempt == PlayerOpenAttempt.LAUNCHER_APPS
        }
        assertEquals(PlayerOpenAttempt.LAUNCHER_APPS, result)
        assertEquals(
            listOf(
                PlayerOpenAttempt.SESSION_ACTIVITY,
                PlayerOpenAttempt.LAUNCH_INTENT,
                PlayerOpenAttempt.LAUNCHER_APPS,
            ),
            tried,
        )

        val triedUntilIntent = mutableListOf<PlayerOpenAttempt>()
        val intentResult = NowPlayingOpenPlan.attemptToOpen(hasSessionActivity = true) { attempt ->
            triedUntilIntent += attempt
            attempt == PlayerOpenAttempt.LAUNCH_INTENT
        }
        assertEquals(PlayerOpenAttempt.LAUNCH_INTENT, intentResult)
        assertEquals(
            listOf(PlayerOpenAttempt.SESSION_ACTIVITY, PlayerOpenAttempt.LAUNCH_INTENT),
            triedUntilIntent,
        )
    }

    @Test
    fun `attemptToOpen skips sessionActivity when null and returns null when all fail`() {
        val tried = mutableListOf<PlayerOpenAttempt>()
        val result = NowPlayingOpenPlan.attemptToOpen(hasSessionActivity = false) { attempt ->
            tried += attempt
            false
        }
        assertNull(result)
        assertEquals(
            listOf(PlayerOpenAttempt.LAUNCH_INTENT, PlayerOpenAttempt.LAUNCHER_APPS),
            tried,
        )
    }

    @Test
    fun `package resolution prefers controller package and falls back to state package`() {
        assertEquals(
            "com.spotify.music",
            NowPlayingOpenPlan.resolvePackage("com.spotify.music", "com.other"),
        )
        assertEquals(
            "com.other",
            NowPlayingOpenPlan.resolvePackage(null, "com.other"),
        )
        assertEquals(
            "com.other",
            NowPlayingOpenPlan.resolvePackage("   ", "com.other"),
        )
        assertEquals("com.other", NowPlayingOpenPlan.resolvePackage("", "com.other"))
        assertNull(NowPlayingOpenPlan.resolvePackage(null, null))
        assertNull(NowPlayingOpenPlan.resolvePackage(" ", " "))
    }
}
