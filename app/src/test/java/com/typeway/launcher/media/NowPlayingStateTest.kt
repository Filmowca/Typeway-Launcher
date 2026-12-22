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
