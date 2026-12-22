package com.typeway.launcher.data

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

/**
 * A launchable app shown in search results, favorites, folders and the A–Z drawer.
 *
 * [id] is the profile-aware component key: the legacy flattened component name for the primary
 * user profile, with a `#user:<serial>` suffix for secondary profiles (work profile, Samsung Dual
 * Messenger / cloned apps). [iconFromPack] marks icons replaced by an external icon pack so
 * Material You-themed rendering only applies as a fallback when the pack has no icon.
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
    /** Package firstInstallTime (epoch ms) from PackageManager, used by the A–Z top strip. */
    val firstInstallTime: Long = 0L,
)
