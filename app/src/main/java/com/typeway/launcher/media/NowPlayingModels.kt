package com.typeway.launcher.media

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.roundToInt

/** Current media session snapshot shown in the unified Home media & widget panel. */
@Immutable
data class NowPlayingState(
    val title: String,
    val artist: String,
    val sourcePackage: String?,
    val isPlaying: Boolean,
    /** Downsampled album artwork (max ~128 px) or null when the session has no artwork. */
    val albumArt: ImageBitmap? = null,
    /** Optional human-readable label of the playing application. */
    val appLabel: String? = null,
    /** Current playback position in milliseconds (updated while playing). */
    val positionMs: Long = 0L,
    /** Track duration in milliseconds, or 0 when unknown. */
    val durationMs: Long = 0L,
)

/** Pure formatting & playback helpers; kept Android-free for JVM unit tests. */
object NowPlayingFormat {
    private const val MAX_METADATA_LENGTH = 160
    const val MAX_ARTWORK_DIMENSION_PX = 128

    fun clean(raw: CharSequence?): String {
        if (raw == null) return ""
        val cleaned = raw.toString()
            .replace('\u0000', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (cleaned.length > MAX_METADATA_LENGTH) cleaned.take(MAX_METADATA_LENGTH) else cleaned
    }

    fun displayTitle(rawTitle: CharSequence?, fallback: String? = null): String {
        val title = clean(rawTitle)
        if (title.isNotEmpty()) return title
        return clean(fallback)
    }

    fun displayArtist(rawArtist: CharSequence?, fallback: String? = null): String {
        val artist = clean(rawArtist)
        if (artist.isNotEmpty()) return artist
        return clean(fallback)
    }

    /** Single-line "Title — Artist" (em dash), omitting empty parts. */
    fun formatLine(title: String, artist: String): String {
        val cleanTitle = title.trim()
        val cleanArtist = artist.trim()
        return when {
            cleanTitle.isEmpty() -> cleanArtist
            cleanArtist.isEmpty() -> cleanTitle
            else -> "$cleanTitle — $cleanArtist"
        }
    }

    fun isDisplayable(state: NowPlayingState?): Boolean =
        state != null && state.title.isNotBlank()

    /** Clamps a playback position to the track bounds (duration 0 means unknown/unbounded). */
    fun clampPosition(positionMs: Long, durationMs: Long): Long {
        val position = positionMs.coerceAtLeast(0L)
        return if (durationMs > 0L) position.coerceAtMost(durationMs) else position
    }

    /**
     * Extrapolates a playback position from the last PlaybackState snapshot. Used while playing
     * so the card progress bar advances smoothly between media controller callbacks.
     */
    fun advancePosition(
        playbackPositionMs: Long,
        lastPositionUpdateTimeMs: Long,
        playbackSpeed: Float,
        nowElapsedRealtimeMs: Long,
        durationMs: Long,
    ): Long {
        val base = playbackPositionMs.coerceAtLeast(0L)
        val elapsed = (nowElapsedRealtimeMs - lastPositionUpdateTimeMs).coerceAtLeast(0L)
        val speed = playbackSpeed.takeIf { it.isFinite() && it > 0f } ?: 1f
        val advanced = base + (elapsed * speed).toLong()
        return clampPosition(advanced, durationMs)
    }

    /** Linear progress in `0f..1f`; returns 0 when duration is unknown. */
    fun progressFraction(positionMs: Long, durationMs: Long): Float {
        if (durationMs <= 0L) return 0f
        val clamped = clampPosition(positionMs, durationMs)
        return (clamped.toDouble() / durationMs.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Target dimensions for downsizing album artwork to at most [maxDimensionPx] on its longest
     * edge, preserving aspect ratio. Returns null for invalid input.
     */
    fun scaledArtworkSize(
        width: Int,
        height: Int,
        maxDimensionPx: Int = MAX_ARTWORK_DIMENSION_PX,
    ): Pair<Int, Int>? {
        if (width <= 0 || height <= 0 || maxDimensionPx <= 0) return null
        val longest = maxOf(width, height)
        if (longest <= maxDimensionPx) return width to height
        val scale = maxDimensionPx.toDouble() / longest.toDouble()
        val targetWidth = (width * scale).roundToInt().coerceAtLeast(1)
        val targetHeight = (height * scale).roundToInt().coerceAtLeast(1)
        return targetWidth to targetHeight
    }
}


/** Ordered ways to bring the playing media app to the foreground. */
enum class PlayerOpenAttempt {
    SESSION_ACTIVITY,
    LAUNCH_INTENT,
    LAUNCHER_APPS,
}

/**
 * Pure opening strategy for the Now Playing card. The real launch calls are Android-bound, but
 * this ordering (sessionActivity PendingIntent -> package launch intent -> LauncherApps across
 * profiles) keeps the Android 14/15/16 background-activity-launch fallback testable on the JVM.
 */
object NowPlayingOpenPlan {
    fun attemptOrder(): List<PlayerOpenAttempt> = listOf(
        PlayerOpenAttempt.SESSION_ACTIVITY,
        PlayerOpenAttempt.LAUNCH_INTENT,
        PlayerOpenAttempt.LAUNCHER_APPS,
    )

    fun attempts(hasSessionActivity: Boolean): List<PlayerOpenAttempt> =
        if (hasSessionActivity) {
            attemptOrder()
        } else {
            attemptOrder().filterNot { it == PlayerOpenAttempt.SESSION_ACTIVITY }
        }

    /** Runs attempts in fallback order and returns the attempt that succeeded, or null. */
    fun attemptToOpen(
        hasSessionActivity: Boolean,
        open: (PlayerOpenAttempt) -> Boolean,
    ): PlayerOpenAttempt? {
        for (attempt in attempts(hasSessionActivity)) {
            if (open(attempt)) return attempt
        }
        return null
    }

    fun resolvePackage(controllerPackage: String?, statePackage: String?): String? =
        controllerPackage?.trim()?.takeIf { it.isNotEmpty() }
            ?: statePackage?.trim()?.takeIf { it.isNotEmpty() }
}
