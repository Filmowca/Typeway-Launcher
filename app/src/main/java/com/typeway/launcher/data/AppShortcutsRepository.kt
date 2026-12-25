package com.typeway.launcher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** UI model for one static/dynamic app shortcut. */
@Immutable
data class AppShortcut(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val longLabel: String? = null,
    val icon: ImageBitmap? = null,
    val userSerialNumber: Long = 0L,
)

@Immutable
data class ShortcutsUiState(
    val appId: String,
    val shortcuts: List<AppShortcut> = emptyList(),
    val loading: Boolean = false,
)

/**
 * Queries static (manifest), dynamic, and pinned shortcuts through LauncherApps, guarded by
 * [LauncherApps.hasShortcutHostPermission] so it never throws SecurityException while Typeway is
 * not the default Home app.
 */
class AppShortcutsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val launcherApps: LauncherApps? = appContext.getSystemService(LauncherApps::class.java)
    private val densityDpi = appContext.resources.displayMetrics.densityDpi
    private val iconSizePx = (36f * appContext.resources.displayMetrics.density).roundToInt().coerceAtLeast(1)

    fun canQueryShortcuts(): Boolean = runCatching {
        launcherApps?.hasShortcutHostPermission() == true
    }.getOrDefault(false)

    suspend fun loadShortcuts(app: AppEntry): List<AppShortcut> = withContext(Dispatchers.IO) {
        if (app.kind != AppEntryKind.APP) return@withContext emptyList()
        val service = launcherApps ?: return@withContext emptyList()
        if (!canQueryShortcuts()) return@withContext emptyList()
        val userHandle = app.userHandle ?: Process.myUserHandle()

        val shortcuts: List<ShortcutInfo> = runCatching {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(app.packageName)
                .setActivity(app.componentName)
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST,
                )
            service.getShortcuts(query, userHandle).orEmpty()
        }.getOrElse { emptyList() }

        shortcuts
            .sortedWith(
                compareByDescending<ShortcutInfo> { it.rank }
                    .thenBy { it.shortLabel?.toString().orEmpty().lowercase() }
                    .thenBy { it.id },
            )
            .take(MAX_SHORTCUTS)
            .map { info ->
                val shortLabel = info.shortLabel?.toString()?.trim().orEmpty()
                val longLabel = info.longLabel?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                val label = shortLabel.ifEmpty { longLabel ?: info.id }
                val icon = runCatching { service.getShortcutIconDrawable(info, densityDpi) }.getOrNull()?.let { drawable ->
                    runCatching {
                        drawable.toBitmap(
                            width = iconSizePx,
                            height = iconSizePx,
                            config = Bitmap.Config.ARGB_8888,
                        ).asImageBitmap()
                    }.getOrNull()
                }
                AppShortcut(
                    id = info.id,
                    packageName = app.packageName,
                    shortLabel = label,
                    longLabel = longLabel?.takeIf { it != label },
                    icon = icon,
                    userSerialNumber = app.userSerialNumber,
                )
            }
    }

    fun launchShortcut(
        shortcut: AppShortcut,
        userHandle: UserHandle = Process.myUserHandle(),
    ): Boolean = launchShortcutById(shortcut.packageName, shortcut.id, userHandle)

    fun launchShortcutById(
        packageName: String,
        shortcutId: String,
        userHandle: UserHandle = Process.myUserHandle(),
    ): Boolean {
        val service = launcherApps ?: return false
        if (!canQueryShortcuts()) return false
        return runCatching {
            service.startShortcut(
                packageName,
                shortcutId,
                null as Rect?,
                null as Bundle?,
                userHandle,
            )
        }.isSuccess
    }

    /** Pins a static/dynamic shortcut into the OS pinned-shortcut set for [packageName]. */
    suspend fun pinShortcut(
        packageName: String,
        shortcutId: String,
        userHandle: UserHandle = Process.myUserHandle(),
    ): Boolean = withContext(Dispatchers.IO) {
        val service = launcherApps ?: return@withContext false
        if (!canQueryShortcuts()) return@withContext false
        runCatching {
            val existingIds = service.getShortcuts(
                LauncherApps.ShortcutQuery()
                    .setPackage(packageName)
                    .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED),
                userHandle,
            ).orEmpty().map { it.id }
            if (shortcutId !in existingIds) {
                service.pinShortcuts(packageName, (existingIds + shortcutId).distinct(), userHandle)
            }
            true
        }.getOrDefault(false)
    }

    /** Unpins an OS-pinned shortcut (e.g. browser "Add to Home screen" shortcut) for [packageName]. */
    suspend fun unpinShortcut(
        packageName: String,
        shortcutId: String,
        userHandle: UserHandle = Process.myUserHandle(),
    ): Boolean = withContext(Dispatchers.IO) {
        val service = launcherApps ?: return@withContext false
        if (!canQueryShortcuts()) return@withContext false
        runCatching {
            val remainingIds = service.getShortcuts(
                LauncherApps.ShortcutQuery()
                    .setPackage(packageName)
                    .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED),
                userHandle,
            ).orEmpty().map { it.id }.filterNot { it == shortcutId }
            service.pinShortcuts(packageName, remainingIds, userHandle)
            true
        }.getOrDefault(false)
    }

    private companion object {
        const val MAX_SHORTCUTS = 4
    }
}
