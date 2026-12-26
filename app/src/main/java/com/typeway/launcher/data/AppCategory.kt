package com.typeway.launcher.data

/**
 * 100% local app category classification for the A–Z drawer filter bar.
 * Derived offline from Android's `ApplicationInfo.category` (API 26+) plus simple local heuristics.
 */
enum class AppCategory {
    ALL,
    COMMUNICATION,
    SOCIAL,
    MEDIA,
    PRODUCTIVITY,
    GAMES,
    TOOLS,
    SHORTCUTS,
    OTHER,
}

/**
 * Pure JVM-testable app category classifier using Android `ApplicationInfo.CATEGORY_*` integer
 * constants (copied as plain constants so JVM unit tests need no Android stubbing).
 */
object AppCategoryClassifier {
    // Matches android.content.pm.ApplicationInfo.CATEGORY_* constants (API 26+ / API 31+).
    const val CATEGORY_UNDEFINED = -1
    const val CATEGORY_GAME = 0
    const val CATEGORY_AUDIO = 1
    const val CATEGORY_VIDEO = 2
    const val CATEGORY_IMAGE = 3
    const val CATEGORY_SOCIAL = 4
    const val CATEGORY_NEWS = 5
    const val CATEGORY_MAPS = 6
    const val CATEGORY_PRODUCTIVITY = 7
    const val CATEGORY_ACCESSIBILITY = 8

    fun classify(
        androidCategory: Int,
        isShortcut: Boolean,
        packageName: String,
    ): AppCategory {
        if (isShortcut) return AppCategory.SHORTCUTS
        val pkg = packageName.lowercase()
        if (COMMUNICATION_HINTS.any { it in pkg }) return AppCategory.COMMUNICATION
        return when (androidCategory) {
            CATEGORY_GAME -> AppCategory.GAMES
            CATEGORY_AUDIO, CATEGORY_VIDEO, CATEGORY_IMAGE -> AppCategory.MEDIA
            CATEGORY_SOCIAL -> AppCategory.SOCIAL
            CATEGORY_PRODUCTIVITY, CATEGORY_NEWS -> AppCategory.PRODUCTIVITY
            CATEGORY_MAPS, CATEGORY_ACCESSIBILITY -> AppCategory.TOOLS
            else -> classifyByPackageHint(pkg)
        }
    }

    private fun classifyByPackageHint(pkg: String): AppCategory = when {
        SOCIAL_HINTS.any { it in pkg } -> AppCategory.SOCIAL
        MEDIA_HINTS.any { it in pkg } -> AppCategory.MEDIA
        PRODUCTIVITY_HINTS.any { it in pkg } -> AppCategory.PRODUCTIVITY
        GAME_HINTS.any { it in pkg } -> AppCategory.GAMES
        TOOLS_HINTS.any { it in pkg } -> AppCategory.TOOLS
        else -> AppCategory.OTHER
    }

    private val COMMUNICATION_HINTS = listOf(
        "whatsapp",
        "telegram",
        "signal",
        "messenger",
        "viber",
        "dialer",
        "contacts",
        "messaging",
        ".mms",
        "mail",
        "gmail",
        "outlook",
        "proton",
        "thunderbird",
        "slack",
        "teams",
        "discord",
        "skype",
        "zoom",
        "meet",
    )

    private val SOCIAL_HINTS = listOf(
        "instagram",
        "facebook",
        "reddit",
        "twitter",
        "x.android",
        "threads",
        "bluesky",
        "mastodon",
        "tiktok",
        "snapchat",
        "linkedin",
        "pinterest",
    )

    private val MEDIA_HINTS = listOf(
        "spotify",
        "youtube",
        "netflix",
        "music",
        "podcast",
        "vlc",
        "gallery",
        "photos",
        "camera",
        "plex",
        "twitch",
        "soundcloud",
        "tidal",
        "deezer",
        "audible",
    )

    private val PRODUCTIVITY_HINTS = listOf(
        "calendar",
        "docs",
        "sheets",
        "slides",
        "drive",
        "notion",
        "obsidian",
        "notes",
        "keep",
        "todo",
        "ticktick",
        "trello",
        "evernote",
        "office",
        "acrobat",
        "pdf",
        "browser",
        "chrome",
        "firefox",
        "sbrowser",
        "brave",
        "vivaldi",
        "opera",
        "edge",
    )

    private val GAME_HINTS = listOf(
        "game",
        "supercell",
        "roblox",
        "minecraft",
        "steam",
        "chess",
        "sudoku",
    )

    private val TOOLS_HINTS = listOf(
        "settings",
        "calculator",
        "clock",
        "deskclock",
        "weather",
        "files",
        "myfiles",
        "maps",
        "compass",
        "authenticator",
        "bitwarden",
        "keepass",
        "1password",
        "wallet",
        "bank",
        "vpn",
        "recorder",
    )
}
