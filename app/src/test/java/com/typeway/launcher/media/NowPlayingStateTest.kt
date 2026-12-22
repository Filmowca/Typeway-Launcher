package com.typeway.launcher.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NowPlayingStateTest {

    @Test
    fun `clean collapses whitespace control chars and limits metadata length`() {
        assertEquals("", NowPlayingFormat.clean(null))
        assertEquals("", NowPlayingFormat.clean("   \n\t  "))
        assertEquals("Song Title", NowPlayingFormat.clean("  Song\u0000   Title \n"))
        val long = "a".repeat(300)
        assertEquals(160, NowPlayingFormat.clean(long).length)
    }

    @Test
    fun `title and artist fallbacks handle blank metadata`() {
        assertEquals("Track", NowPlayingFormat.displayTitle("  Track  ", "Fallback"))
        assertEquals("Fallback", NowPlayingFormat.displayTitle("   ", "Fallback"))
        assertEquals("", NowPlayingFormat.displayTitle(null, null))
        assertEquals("Artist", NowPlayingFormat.displayArtist(" Artist ", "Spotify"))
        assertEquals("Spotify", NowPlayingFormat.displayArtist(null, "Spotify"))
        assertEquals("", NowPlayingFormat.displayArtist("  ", null))
    }

    @Test
    fun `format line joins title and artist with an em dash and omits empty parts`() {
        assertEquals("Song — Artist", NowPlayingFormat.formatLine("Song", "Artist"))
        assertEquals("Song", NowPlayingFormat.formatLine("Song", ""))
        assertEquals("Artist", NowPlayingFormat.formatLine("", "Artist"))
        assertEquals("", NowPlayingFormat.formatLine("", "   "))
        assertEquals("spaced — name", NowPlayingFormat.formatLine("  spaced  ", "  name "))
    }

    @Test
    fun `optional artwork app label and progress default safely`() {
        val state = NowPlayingState(
            title = "Track",
            artist = "Artist",
            sourcePackage = "com.spotify.music",
            isPlaying = true,
        )
        assertEquals(null, state.albumArt)
        assertEquals(null, state.appLabel)
        assertEquals(0L, state.positionMs)
        assertEquals(0L, state.durationMs)
    }

    @Test
    fun `progress fraction clamps and handles unknown duration`() {
        assertEquals(0f, NowPlayingFormat.progressFraction(10_000L, 0L), 0f)
        assertEquals(0f, NowPlayingFormat.progressFraction(-500L, 10_000L), 0f)
        assertEquals(0.5f, NowPlayingFormat.progressFraction(5_000L, 10_000L), 0.0001f)
        assertEquals(1f, NowPlayingFormat.progressFraction(20_000L, 10_000L), 0f)
    }

    @Test
    fun `advance position extrapolates by speed and clamps to duration`() {
        assertEquals(
            2_000L,
            NowPlayingFormat.advancePosition(
                playbackPositionMs = 1_000L,
                lastPositionUpdateTimeMs = 10_000L,
                playbackSpeed = 1f,
                nowElapsedRealtimeMs = 11_000L,
                durationMs = 30_000L,
            ),
        )
        assertEquals(
            3_000L,
            NowPlayingFormat.advancePosition(
                playbackPositionMs = 1_000L,
                lastPositionUpdateTimeMs = 10_000L,
                playbackSpeed = 2f,
                nowElapsedRealtimeMs = 11_000L,
                durationMs = 30_000L,
            ),
        )
        // Clamped at duration and never goes negative on bad timestamps/speed.
        assertEquals(
            10_000L,
            NowPlayingFormat.advancePosition(9_500L, 0L, 1f, 100_000L, durationMs = 10_000L),
        )
        assertEquals(
            1_500L,
            NowPlayingFormat.advancePosition(1_500L, 20_000L, 0f, 10_000L, durationMs = 0L),
        )
    }

    @Test
    fun `scaled artwork size downsizes longest edge to 128 px preserving ratio`() {
        assertEquals(128 to 128, NowPlayingFormat.scaledArtworkSize(1024, 1024))
        assertEquals(128 to 64, NowPlayingFormat.scaledArtworkSize(1000, 500))
        assertEquals(64 to 128, NowPlayingFormat.scaledArtworkSize(500, 1000))
        assertEquals(96 to 96, NowPlayingFormat.scaledArtworkSize(96, 96))
        assertEquals(null, NowPlayingFormat.scaledArtworkSize(0, 100))
        assertEquals(null, NowPlayingFormat.scaledArtworkSize(100, -1))
    }

    @Test
    fun `displayable state requires a non-blank title`() {
        assertFalse(NowPlayingFormat.isDisplayable(null))
        assertFalse(
            NowPlayingFormat.isDisplayable(
                NowPlayingState(title = "  ", artist = "Artist", sourcePackage = "pkg", isPlaying = true),
            ),
        )
        assertTrue(
            NowPlayingFormat.isDisplayable(
                NowPlayingState(title = "Track", artist = "", sourcePackage = "com.spotify.music", isPlaying = false),
            ),
        )
    }
}
