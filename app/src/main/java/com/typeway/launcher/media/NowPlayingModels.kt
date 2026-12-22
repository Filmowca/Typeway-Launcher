package com.typeway.launcher.media

/** Current media session snapshot shown in At a Glance (no permissions beyond Notification Access). */
data class NowPlayingState(
    val title: String,
    val artist: String,
    val sourcePackage: String?,
    val isPlaying: Boolean,
)

/** Pure formatting helpers for media metadata; kept Android-free for JVM unit tests. */
object NowPlayingFormat {
    private const val MAX_METADATA_LENGTH = 160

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
}
