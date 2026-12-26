package com.typeway.launcher.data

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.typeway.launcher.R
import com.typeway.launcher.SettingsActivity
import com.typeway.launcher.iconpack.IconPackManager
import com.typeway.launcher.usage.AppUsageReminderMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/** Lightweight model for an installed web browser selectable in custom web shortcuts. */
@Immutable
data class BrowserAppInfo(
    val packageName: String,
    val label: String,
)

/**
 * Loads all launchable apps and OS-pinned shortcuts (such as browser "Add to Home screen" web
 * shortcuts) across every user profile via [LauncherApps], keeping them fresh through
 * [LauncherApps.Callback] when packages or pinned shortcuts change. Supports external icon packs
 * and keeps the standalone Typeway Settings launcher entry visible (while skipping MainActivity).
 */
class AppRepository(context: Context) {

    private val appContext = context.applicationContext
    private val launcherApps: LauncherApps? = appContext.getSystemService(LauncherApps::class.java)
    private val userManager: UserManager? = appContext.getSystemService(UserManager::class.java)
    private val iconPackManager = IconPackManager(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    @Volatile
    private var activeIconPack: String? = null

    @Volatile
    private var customIconOverrides: Map<String, String> = emptyMap()

    /** Invoked when the selected icon pack can no longer be loaded (e.g. uninstalled). */
    var onActiveIconPackUnavailable: ((String) -> Unit)? = null

    private var refreshJob: Job? = null
    private var callbackRegistered = false

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            val removedActivePack = packageName == activeIconPack
            if (removedActivePack) {
                activeIconPack = null
                iconPackManager.invalidate(packageName)
                onActiveIconPackUnavailable?.invoke(packageName)
            }
            AppUsageReminderMonitor.getInstance(appContext).onPackageRemoved(packageName)
            refresh()
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) = refresh()

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            if (packageName == activeIconPack) iconPackManager.invalidate(packageName)
            refresh()
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) {
            if (activeIconPack != null && activeIconPack in packageNames) {
                iconPackManager.invalidate(activeIconPack)
            }
            refresh()
        }

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) {
            if (activeIconPack != null && activeIconPack in packageNames) {
                iconPackManager.invalidate(activeIconPack)
            }
            refresh()
        }

        override fun onShortcutsChanged(
            packageName: String,
            shortcuts: MutableList<ShortcutInfo>,
            user: UserHandle,
        ) {
            refresh()
        }
    }

    init {
        val service = launcherApps
        if (service != null) {
            runCatching {
                service.registerCallback(callback, Handler(Looper.getMainLooper()))
                callbackRegistered = true
            }
            refresh()
        }
        scope.launch {
            externalRefreshSignals.collect { refresh() }
        }
    }

    /** Selects an external icon pack (or null for system/default icons) and reloads app icons. */
    fun setActiveIconPack(packageName: String?) {
        val normalized = packageName?.trim()?.takeIf { it.isNotEmpty() }
        if (normalized == activeIconPack) return
        activeIconPack = normalized
        iconPackManager.invalidate()
        refresh()
    }

    /** Updates per-app custom icon overrides (`componentKey -> "$packPackage/$drawableName"`). */
    fun setCustomIcons(overrides: Map<String, String>) {
        if (overrides == customIconOverrides) return
        customIconOverrides = overrides
        refresh()
    }

    suspend fun listIconPackDrawables(packPackage: String): List<String> =
        withContext(Dispatchers.IO) { iconPackManager.listDrawableNames(packPackage) }

    suspend fun loadIconPackDrawable(packPackage: String, drawableName: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val sizePx = (ICON_SIZE_DP * appContext.resources.displayMetrics.density)
                .roundToInt()
                .coerceAtLeast(1)
            iconPackManager.loadDrawableByName(packPackage, drawableName, null, sizePx)
        }

    /** Re-reads launchable activities and pinned shortcuts across all profiles. */
    fun refresh() {
        if (launcherApps == null) return
        refreshJob?.cancel()
        refreshJob = scope.launch {
            val loaded = runCatching { loadApps() }.getOrNull() ?: return@launch
            if (!isActive) return@launch
            _apps.value = loaded
        }
    }

    /** Launches a regular app's main activity on its exact user profile. */
    fun launch(app: AppEntry): Boolean {
        val service = launcherApps ?: return false
        val user = app.userHandle ?: Process.myUserHandle()
        return runCatching {
            service.startMainActivity(app.componentName, user, null, null)
        }.isSuccess
    }

    /**
     * True only for removable (non-system, non-Typeway) installed app packages on [app]'s profile.
     * Pinned shortcuts and custom web shortcuts use "Remove shortcut" instead of package uninstall.
     */
    fun canUninstall(app: AppEntry): Boolean {
        if (app.kind != AppEntryKind.APP) return false
        if (app.packageName == appContext.packageName) return false
        val user = app.userHandle ?: Process.myUserHandle()
        val info: ApplicationInfo = runCatching {
            launcherApps?.getApplicationInfo(app.packageName, 0, user)
        }.getOrNull()
            ?: runCatching {
                appContext.packageManager.getApplicationInfo(app.packageName, 0)
            }.getOrNull()
            ?: return false
        return (info.flags and ApplicationInfo.FLAG_SYSTEM) == 0
    }

    /**
     * Invokes Android's system package uninstaller dialog (`ACTION_DELETE` with `EXTRA_USER` for
     * work profiles / Samsung Dual Messenger) using the foreground [context] when available.
     */
    @Suppress("DEPRECATION")
    fun requestUninstall(context: Context, app: AppEntry): Boolean {
        if (!canUninstall(app)) return false
        val user = app.userHandle ?: Process.myUserHandle()
        val packageUri = Uri.fromParts("package", app.packageName, null)
        val useNewTask = context !is Activity

        val deleteIntent = Intent(Intent.ACTION_DELETE, packageUri).apply {
            putExtra(Intent.EXTRA_USER, user)
            if (useNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(deleteIntent) }.isSuccess) return true

        val fallbackUninstall = Intent(Intent.ACTION_UNINSTALL_PACKAGE, packageUri).apply {
            putExtra(Intent.EXTRA_USER, user)
            if (useNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(fallbackUninstall) }.isSuccess) return true

        // Final safety net: open App Details on the exact profile so the user is never stuck.
        openAppDetails(context, app)
        return false
    }

    /** Opens system App Info on the exact [UserHandle] profile when possible. */
    fun openAppDetails(context: Context, app: AppEntry) {
        val user = app.userHandle ?: Process.myUserHandle()
        if (app.kind == AppEntryKind.APP) {
            val openedViaLauncherApps = runCatching {
                launcherApps?.startAppDetailsActivity(app.componentName, user, null, null)
                launcherApps != null
            }.getOrDefault(false)
            if (openedViaLauncherApps) return
        }
        if (app.packageName.isBlank()) return
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", app.packageName, null),
        ).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /** Enumerates installed web browsers capable of opening HTTPS links. */
    suspend fun discoverInstalledBrowsers(): List<BrowserAppInfo> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val resolved = runCatching {
            pm.queryIntentActivities(probe, PackageManager.MATCH_ALL)
        }.getOrNull().orEmpty()

        resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName?.takeIf {
                    it.isNotBlank() && it != appContext.packageName && it != "android"
                } ?: return@mapNotNull null
                val label = runCatching {
                    val appInfo = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(appInfo)?.toString()?.trim()
                }.getOrNull()?.takeIf { it.isNotEmpty() }
                    ?: runCatching { info.loadLabel(pm)?.toString()?.trim() }.getOrNull()
                    ?: pkg
                BrowserAppInfo(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    /** Unregisters the package callback and cancels in-flight work. Called from ViewModel.onCleared. */
    fun close() {
        refreshJob?.cancel()
        val service = launcherApps
        if (service != null && callbackRegistered) {
            runCatching { service.unregisterCallback(callback) }
        }
        callbackRegistered = false
        scope.cancel()
    }

    private fun loadApps(): List<AppEntry> {
        val service = launcherApps ?: return emptyList()
        val packageManager = appContext.packageManager
        val primaryUser = Process.myUserHandle()
        val profiles = runCatching { userManager?.userProfiles }
            .getOrNull()
            ?.filterNotNull()
            .orEmpty()
            .ifEmpty { listOf(primaryUser) }

        val metrics = appContext.resources.displayMetrics
        val densityDpi = metrics.densityDpi
        val iconSizePx = (ICON_SIZE_DP * metrics.density).roundToInt().coerceAtLeast(1)
        val extractMonochrome = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

        val activePack = activeIconPack
        val packAvailable = if (activePack != null) {
            iconPackManager.preparePack(activePack)
        } else {
            iconPackManager.preparePack(null)
            false
        }
        if (activePack != null && !packAvailable) {
            activeIconPack = null
            iconPackManager.invalidate(activePack)
            onActiveIconPackUnavailable?.invoke(activePack)
        }

        val entries = ArrayList<AppEntry>()
        val seenIds = HashSet<String>()
        val firstInstallTimes = HashMap<String, Long>()
        val archivedFlags = HashMap<String, Boolean>()
        fun loadPkgMeta(packageName: String) {
            if (packageName in firstInstallTimes) return
            val pkgInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    packageManager.getPackageInfo(
                        packageName,
                        PackageManager.PackageInfoFlags.of(PackageManager.MATCH_ARCHIVED_PACKAGES),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageInfo(packageName, 0)
                }
            }.getOrNull()
            firstInstallTimes[packageName] = pkgInfo?.firstInstallTime ?: 0L
            archivedFlags[packageName] = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                (pkgInfo?.archiveTimeMillis ?: 0L) > 0L
            } else {
                false
            }
        }
        fun installTimeFor(packageName: String): Long {
            loadPkgMeta(packageName)
            return firstInstallTimes[packageName] ?: 0L
        }
        fun isArchivedFor(packageName: String): Boolean {
            loadPkgMeta(packageName)
            return archivedFlags[packageName] == true
        }
        val customIconsSnapshot = customIconOverrides

        val canReadShortcuts = runCatching { service.hasShortcutHostPermission() }.getOrDefault(false)

        for (user in profiles) {
            val userSerial = runCatching { userManager?.getSerialNumberForUser(user) }.getOrNull()
                ?: ComponentKeys.PRIMARY_USER_SERIAL_NUMBER
            val activities = runCatching { service.getActivityList(null, user) }.getOrNull().orEmpty()
            for (info in activities) {
                val component = info.componentName
                if (component.packageName == appContext.packageName &&
                    component.className != SettingsActivity::class.java.name
                ) {
                    continue
                }

                val id = ComponentKeys.forComponent(component.flattenToString(), userSerial)
                if (!seenIds.add(id)) continue

                val label = info.label?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                    ?: component.packageName
                val customSpec = customIconsSnapshot[id]
                val customIcon = if (customSpec != null) {
                    loadCustomIconSpec(
                        spec = customSpec,
                        user = user,
                        packageManager = packageManager,
                        iconSizePx = iconSizePx,
                    )
                } else {
                    null
                }
                val packIcon = customIcon ?: if (packAvailable) {
                    iconPackManager.getIconBitmap(
                        packageName = component.packageName,
                        className = component.className,
                        userHandle = user,
                        userSerialNumber = userSerial,
                        sizePx = iconSizePx,
                    )
                } else {
                    null
                }
                // Single-pass drawable load: avoids decoding the same APK adaptive icon 3x on startup.
                val rawDrawable = if (packIcon == null || extractMonochrome) {
                    loadRawActivityDrawable(info, component, packageManager, densityDpi)
                } else {
                    null
                }
                val systemIcon = if (packIcon == null) {
                    rasterizeBadgedIcon(rawDrawable, user, packageManager, iconSizePx)
                } else {
                    null
                }
                val monochromeIcon = if (extractMonochrome) {
                    extractMonochromeIcon(rawDrawable, component, packageManager, iconSizePx)
                } else {
                    null
                }

                val appInfo = info.applicationInfo
                val isSuspended = (appInfo.flags and ApplicationInfo.FLAG_SUSPENDED) != 0
                val isArchived = isArchivedFor(component.packageName)
                val category = AppCategoryClassifier.classify(
                    androidCategory = appInfo.category,
                    isShortcut = false,
                    packageName = component.packageName,
                )

                entries += AppEntry(
                    id = id,
                    label = label,
                    componentName = component,
                    packageName = component.packageName,
                    activityName = component.className,
                    icon = packIcon ?: systemIcon,
                    monochromeIcon = monochromeIcon,
                    userSerialNumber = userSerial,
                    userHandle = user,
                    iconFromPack = packIcon != null,
                    firstInstallTime = installTimeFor(component.packageName),
                    originalLabel = label,
                    isSuspended = isSuspended,
                    isArchived = isArchived,
                    category = category,
                )
            }

            // Include OS-pinned shortcuts (such as Chrome / Samsung Internet / Firefox "Add to Home
            // screen" web shortcuts) whenever Typeway is the active default Home host.
            if (canReadShortcuts) {
                val pinnedShortcuts = runCatching {
                    val query = LauncherApps.ShortcutQuery()
                        .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
                    service.getShortcuts(query, user).orEmpty()
                }.getOrElse { emptyList() }

                for (shortcut in pinnedShortcuts) {
                    if (!shortcut.isEnabled) continue
                    val pkg = shortcut.`package`
                    val shortcutId = shortcut.id
                    if (pkg.isNullOrBlank() || shortcutId.isNullOrBlank()) continue
                    val id = WebShortcutUrlUtils.pinnedComponentKey(pkg, shortcutId, userSerial)
                    if (!seenIds.add(id)) continue

                    val shortLabel = shortcut.shortLabel?.toString()?.trim().orEmpty()
                    val longLabel = shortcut.longLabel?.toString()?.trim().orEmpty()
                    val label = shortLabel.ifEmpty { longLabel.ifEmpty { shortcutId } }
                    val shortcutDrawable = runCatching {
                        service.getShortcutIconDrawable(shortcut, densityDpi)
                    }.getOrNull()
                    val iconBitmap = rasterizeBadgedIcon(shortcutDrawable, user, packageManager, iconSizePx)
                    val activityComponent = shortcut.activity ?: ComponentName(pkg, shortcutId)

                    entries += AppEntry(
                        id = id,
                        label = label,
                        componentName = activityComponent,
                        packageName = pkg,
                        activityName = activityComponent.className,
                        icon = iconBitmap,
                        monochromeIcon = null,
                        userSerialNumber = userSerial,
                        userHandle = user,
                        iconFromPack = false,
                        firstInstallTime = shortcut.lastChangedTimestamp,
                        kind = AppEntryKind.PINNED_SHORTCUT,
                        pinnedShortcutId = shortcutId,
                        originalLabel = label,
                        category = AppCategory.SHORTCUTS,
                    )
                }
            }
        }

        // Guarantee the standalone Settings launcher entry is present in Typeway's own search/A–Z
        // even on OEM launchers/profiles where LauncherApps does not surface it.
        val primarySerial = runCatching { userManager?.getSerialNumberForUser(primaryUser) }.getOrNull()
            ?: ComponentKeys.PRIMARY_USER_SERIAL_NUMBER
        val settingsClassName = SettingsActivity::class.java.name
        val settingsPresent = entries.any {
            it.kind == AppEntryKind.APP &&
                it.packageName == appContext.packageName &&
                it.activityName == settingsClassName &&
                it.userSerialNumber == primarySerial
        }
        if (!settingsPresent) {
            val component = ComponentName(appContext, SettingsActivity::class.java)
            val activityInfo = runCatching { packageManager.getActivityInfo(component, 0) }.getOrNull()
            if (activityInfo != null) {
                val label = runCatching { activityInfo.loadLabel(packageManager)?.toString() }
                    .getOrNull()
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: appContext.getString(R.string.settings_app_label)
                val rawDrawable = runCatching { activityInfo.loadIcon(packageManager) }.getOrNull()
                val packIcon = if (packAvailable) {
                    iconPackManager.getIconBitmap(
                        packageName = component.packageName,
                        className = component.className,
                        userHandle = primaryUser,
                        userSerialNumber = primarySerial,
                        sizePx = iconSizePx,
                    )
                } else {
                    null
                }
                val systemIcon = if (packIcon == null) {
                    rasterizeBadgedIcon(rawDrawable, primaryUser, packageManager, iconSizePx)
                } else {
                    null
                }
                val id = ComponentKeys.forComponent(component.flattenToString(), primarySerial)
                if (seenIds.add(id)) {
                    entries += AppEntry(
                        id = id,
                        label = label,
                        componentName = component,
                        packageName = component.packageName,
                        activityName = component.className,
                        icon = packIcon ?: systemIcon,
                        monochromeIcon = if (extractMonochrome) {
                            extractMonochromeFromDrawable(rawDrawable, iconSizePx)
                        } else {
                            null
                        },
                        userSerialNumber = primarySerial,
                        userHandle = primaryUser,
                        iconFromPack = packIcon != null,
                        firstInstallTime = installTimeFor(component.packageName),
                    )
                }
            }
        }

        return entries.sortedWith(
            compareBy<AppEntry> { it.label.lowercase(Locale.getDefault()) }
                .thenBy { it.packageName }
                .thenBy { it.activityName }
                .thenBy { it.userSerialNumber },
        )
    }

    private fun loadRawActivityDrawable(
        info: LauncherActivityInfo,
        component: ComponentName,
        packageManager: PackageManager,
        densityDpi: Int,
    ): Drawable? =
        runCatching { info.getIcon(densityDpi) }.getOrNull()
            ?: runCatching { packageManager.getActivityIcon(component) }.getOrNull()

    private fun loadCustomIconSpec(
        spec: String,
        user: UserHandle,
        packageManager: PackageManager,
        iconSizePx: Int,
    ): ImageBitmap? {
        if (spec.startsWith("app:")) {
            val flattened = spec.removePrefix("app:")
            val comp = ComponentName.unflattenFromString(flattened) ?: return null
            val raw = runCatching { packageManager.getActivityIcon(comp) }.getOrNull() ?: return null
            return rasterizeBadgedIcon(raw, user, packageManager, iconSizePx)
        }
        val slash = spec.indexOf('/')
        if (slash <= 0 || slash >= spec.lastIndex) return null
        return iconPackManager.loadDrawableByName(
            packPackage = spec.substring(0, slash),
            drawableName = spec.substring(slash + 1),
            userHandle = user,
            sizePx = iconSizePx,
        )
    }

    private fun rasterizeBadgedIcon(
        drawable: Drawable?,
        user: UserHandle,
        packageManager: PackageManager,
        iconSizePx: Int,
    ): ImageBitmap? {
        if (drawable == null) return null
        val isPrimaryUser = user == Process.myUserHandle()
        val unmaskedAdaptive = if (isPrimaryUser && drawable is AdaptiveIconDrawable) {
            renderFullBleedAdaptiveIcon(drawable, iconSizePx)
        } else {
            null
        }
        if (unmaskedAdaptive != null) return unmaskedAdaptive

        val badged = if (isPrimaryUser) {
            drawable
        } else {
            runCatching { packageManager.getUserBadgedIcon(drawable, user) }.getOrDefault(drawable)
        }
        return runCatching {
            badged.toBitmap(
                width = iconSizePx,
                height = iconSizePx,
                config = Bitmap.Config.ARGB_8888,
            ).asImageBitmap()
        }.getOrNull()
    }

    /**
     * Renders an [AdaptiveIconDrawable]'s background + foreground edge-to-edge without Android's
     * OEM mask (e.g. Samsung squircle), so Typeway's own icon shapes (Squircle, Circle, Teardrop,
     * Hexagon, Rounded Square) clip cleanly with zero pre-baked transparent corners.
     */
    private fun renderFullBleedAdaptiveIcon(
        adaptive: AdaptiveIconDrawable,
        sizePx: Int,
    ): ImageBitmap? = runCatching {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // Adaptive icon layers are 108dp with a 72dp viewport (extra inset = 18/72 = 0.25 on each side).
        val inset = (sizePx * AdaptiveIconDrawable.getExtraInsetFraction()).roundToInt()
        val left = -inset
        val top = -inset
        val right = sizePx + inset
        val bottom = sizePx + inset
        adaptive.background?.let { bg ->
            bg.setBounds(left, top, right, bottom)
            bg.draw(canvas)
        }
        adaptive.foreground?.let { fg ->
            fg.setBounds(left, top, right, bottom)
            fg.draw(canvas)
        }
        bitmap.asImageBitmap()
    }.getOrNull()

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun extractMonochromeIcon(
        primaryDrawable: Drawable?,
        component: ComponentName,
        packageManager: PackageManager,
        iconSizePx: Int,
    ): ImageBitmap? {
        extractMonochromeFromDrawable(primaryDrawable, iconSizePx)?.let { return it }
        // Only fall back to unbadged PackageManager icon if LauncherActivityInfo returned a
        // flattened non-adaptive wrapper (e.g. work-profile badge wrapper).
        if (primaryDrawable !is AdaptiveIconDrawable) {
            val unbadged = runCatching { packageManager.getActivityIcon(component) }.getOrNull()
            extractMonochromeFromDrawable(unbadged, iconSizePx)?.let { return it }
        }
        return null
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun extractMonochromeFromDrawable(
        drawable: Drawable?,
        iconSizePx: Int,
    ): ImageBitmap? {
        val adaptive = drawable as? AdaptiveIconDrawable ?: return null
        val monochrome = adaptive.monochrome ?: return null
        return runCatching {
            monochrome.toBitmap(
                width = iconSizePx,
                height = iconSizePx,
                config = Bitmap.Config.ARGB_8888,
            ).asImageBitmap()
        }.getOrNull()
    }

    companion object {
        private const val ICON_SIZE_DP = 48f
        private val externalRefreshSignals = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

        /** Triggers an immediate catalog refresh across live AppRepository instances in-process. */
        fun notifyShortcutsChanged() {
            externalRefreshSignals.tryEmit(Unit)
        }
    }
}
