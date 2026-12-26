package com.typeway.launcher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.typeway.launcher.search.SearchableAppShortcut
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

    /**
     * Bulk-loads static (manifest) and dynamic shortcuts across all profiles present in [apps] so
     * Universal Search can match deep app shortcuts (e.g. "New note", "Direct message") instantly.
     */
    suspend fun loadAllSearchableShortcuts(apps: List<AppEntry>): List<SearchableAppShortcut> =
        withContext(Dispatchers.IO) {
            val service = launcherApps ?: return@withContext emptyList()
            if (!canQueryShortcuts() || apps.isEmpty()) return@withContext emptyList()

            val regularApps = apps.filter { it.kind == AppEntryKind.APP }
            val appsByPkgAndSerial = HashMap<Pair<String, Long>, AppEntry>(regularApps.size)
            val handlesBySerial = LinkedHashMap<Long, UserHandle>()
            for (app in regularApps) {
                appsByPkgAndSerial.putIfAbsent(app.packageName to app.userSerialNumber, app)
                handlesBySerial.putIfAbsent(app.userSerialNumber, app.userHandle ?: Process.myUserHandle())
            }

            val results = ArrayList<SearchableAppShortcut>()
            val seenKeys = HashSet<String>()
            val baseFlags = LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    LauncherApps.ShortcutQuery.FLAG_MATCH_CACHED
                } else {
                    0
                }
            for ((serial, userHandle) in handlesBySerial) {
                var shortcuts = runCatching {
                    val query = LauncherApps.ShortcutQuery().setQueryFlags(baseFlags)
                    service.getShortcuts(query, userHandle).orEmpty()
                }.getOrElse { emptyList() }

                // OEM fallback: some Android builds return empty for wildcard setPackage(null),
                // so fall back to per-package queries on IO when bulk query yields nothing.
                if (shortcuts.isEmpty()) {
                    val perPkg = ArrayList<ShortcutInfo>()
                    val packages = regularApps
                        .asSequence()
                        .filter { it.userSerialNumber == serial }
                        .map { it.packageName }
                        .distinct()
                        .take(120)
                        .toList()
                    for (pkg in packages) {
                        val pkgShortcuts = runCatching {
                            val q = LauncherApps.ShortcutQuery()
                                .setPackage(pkg)
                                .setQueryFlags(baseFlags)
                            service.getShortcuts(q, userHandle).orEmpty()
                        }.getOrElse { emptyList() }
                        perPkg.addAll(pkgShortcuts)
                        if (perPkg.size >= MAX_SEARCHABLE_SHORTCUTS) break
                    }
                    shortcuts = perPkg
                }

                for (info in shortcuts) {
                    if (!info.isEnabled) continue
                    val pkg = info.`package` ?: continue
                    val parentApp = appsByPkgAndSerial[pkg to serial] ?: continue
                    val shortLabel = info.shortLabel?.toString()?.trim().orEmpty()
                    val longLabel = info.longLabel?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                    val label = shortLabel.ifEmpty { longLabel.orEmpty() }
                    if (label.isEmpty()) continue
                    val key = "${parentApp.id}::${info.id}"
                    if (!seenKeys.add(key)) continue

                    results += SearchableAppShortcut(
                        key = key,
                        appId = parentApp.id,
                        appLabel = parentApp.label,
                        shortcut = AppShortcut(
                            id = info.id,
                            packageName = pkg,
                            shortLabel = label,
                            longLabel = longLabel?.takeIf { it != label },
                            icon = parentApp.icon,
                            userSerialNumber = serial,
                        ),
                    )
                    if (results.size >= MAX_SEARCHABLE_SHORTCUTS) return@withContext results
                }
            }
            results
        }

    private companion object {
        const val MAX_SHORTCUTS = 4
        const val MAX_SEARCHABLE_SHORTCUTS = 400
    }
}
