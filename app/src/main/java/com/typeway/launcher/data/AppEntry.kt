package com.typeway.launcher.data

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

/** Distinguishes regular installed apps from browser/OS pinned shortcuts and custom web shortcuts. */
enum class AppEntryKind {
    APP,
    PINNED_SHORTCUT,
    WEB_SHORTCUT,
}

/**
 * A launchable app or shortcut shown in search results, favorites, folders and the A–Z drawer.
 *
 * [id] is the profile-aware component key: the legacy flattened component name for the primary
 * user profile, with a `#user:<serial>` suffix for secondary profiles (work profile, Samsung Dual
 * Messenger / cloned apps), `pinned:<pkg>:<shortcutId>` for OS-pinned shortcuts, or `web:<uuid>`
 * for user-created browser URL shortcuts. [iconFromPack] marks icons replaced by an external icon
 * pack so Material You-themed rendering only applies as a fallback when the pack has no icon.
 */
@Immutable
data class AppEntry(
    val id: String,
    val label: String,
    val componentName: ComponentName,
    val packageName: String,
    val activityName: String,
    val icon: ImageBitmap?,
    /** Monochrome adaptive-icon layer (API 33+), used for Material You themed icons when present. */
    val monochromeIcon: ImageBitmap? = null,
    /** Secondary-profile serial number; primary user profile is 0. */
    val userSerialNumber: Long = ComponentKeys.PRIMARY_USER_SERIAL_NUMBER,
    /** Exact profile handle used for launching, shortcuts and badged icons. */
    val userHandle: UserHandle? = null,
    /** True when [icon] was loaded from the selected external icon pack. */
    val iconFromPack: Boolean = false,
    /** Package firstInstallTime (epoch ms) from PackageManager, used by the A–Z bottom section. */
    val firstInstallTime: Long = 0L,
    /** Entry kind: regular app (default), OS pinned shortcut (e.g. browser "Add to Home"), or web URL. */
    val kind: AppEntryKind = AppEntryKind.APP,
    /** Shortcut ID for [AppEntryKind.PINNED_SHORTCUT], launched via LauncherApps.startShortcut. */
    val pinnedShortcutId: String? = null,
    /** Normalized HTTP/HTTPS URL for [AppEntryKind.WEB_SHORTCUT]. */
    val webUrl: String? = null,
    /** Original system label preserved when the user assigns a custom display label. */
    val originalLabel: String = label,
    /** True when paused by Digital Wellbeing / Focus Mode (`ApplicationInfo.FLAG_SUSPENDED`). */
    val isSuspended: Boolean = false,
    /** True when archived on Android 15+ (`ApplicationInfo.isArchived`). */
    val isArchived: Boolean = false,
    /** Local offline category for the A–Z drawer category filter bar. */
    val category: AppCategory = AppCategory.OTHER,
) {
    val isShortcut: Boolean
        get() = kind != AppEntryKind.APP
}
