package com.typeway.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.typeway.launcher.R
import com.typeway.launcher.SettingsActivity
import com.typeway.launcher.iconpack.IconPackManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Loads all launchable apps across every user profile via [LauncherApps] and keeps them fresh
 * through [LauncherApps.Callback] when packages are installed, removed, changed or made
 * unavailable. Supports external icon packs and keeps the standalone Typeway Settings launcher
 * entry visible (while skipping MainActivity).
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
    }

    /** Selects an external icon pack (or null for system/default icons) and reloads app icons. */
    fun setActiveIconPack(packageName: String?) {
        val normalized = packageName?.trim()?.takeIf { it.isNotEmpty() }
        if (normalized == activeIconPack) return
        activeIconPack = normalized
        iconPackManager.invalidate()
        refresh()
    }

    /** Re-reads launchable activities across all profiles. Safe to call repeatedly; newer win. */
    fun refresh() {
        if (launcherApps == null) return
        refreshJob?.cancel()
        refreshJob = scope.launch {
            val loaded = runCatching { loadApps() }.getOrNull() ?: return@launch
            // A newer refresh may have cancelled this one while icons were loading.
            if (!isActive) return@launch
            _apps.value = loaded
        }
    }

    /** Launches the app's main activity on its exact user profile. Returns false instead of crashing. */
    fun launch(app: AppEntry): Boolean {
        val service = launcherApps ?: return false
        val user = app.userHandle ?: Process.myUserHandle()
        return runCatching {
            service.startMainActivity(app.componentName, user, null, null)
        }.isSuccess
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
        fun installTimeFor(packageName: String): Long = firstInstallTimes.getOrPut(packageName) {
            runCatching {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0).firstInstallTime
            }.getOrDefault(0L)
        }

        for (user in profiles) {
            val userSerial = runCatching { userManager?.getSerialNumberForUser(user) }.getOrNull()
                ?: ComponentKeys.PRIMARY_USER_SERIAL_NUMBER
            val activities = runCatching { service.getActivityList(null, user) }.getOrNull().orEmpty()
            for (info in activities) {
                val component = info.componentName
                // Include our standalone SettingsActivity launcher entry; skip MainActivity/others
                // so Typeway Settings appears exactly once and MainActivity never duplicates it.
                if (component.packageName == appContext.packageName &&
                    component.className != SettingsActivity::class.java.name
                ) {
                    continue
                }

                val label = info.label?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                    ?: component.packageName
                val systemIcon = loadSystemIcon(info, component, user, packageManager, densityDpi, iconSizePx)
                val packIcon = if (packAvailable) {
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
                val id = ComponentKeys.forComponent(component.flattenToString(), userSerial)
                if (!seenIds.add(id)) continue

                entries += AppEntry(
                    id = id,
                    label = label,
                    componentName = component,
                    packageName = component.packageName,
                    activityName = component.className,
                    icon = packIcon ?: systemIcon,
                    monochromeIcon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        extractMonochromeIcon(info, component, densityDpi, iconSizePx)
                    } else {
                        null
                    },
                    userSerialNumber = userSerial,
                    userHandle = user,
                    iconFromPack = packIcon != null,
                    firstInstallTime = installTimeFor(component.packageName),
                )
            }
        }

        // Guarantee the standalone Settings launcher entry is present in Typeway's own search/A–Z
        // even on OEM launchers/profiles where LauncherApps does not surface it.
        val primarySerial = runCatching { userManager?.getSerialNumberForUser(primaryUser) }.getOrNull()
            ?: ComponentKeys.PRIMARY_USER_SERIAL_NUMBER
        val settingsClassName = SettingsActivity::class.java.name
        val settingsPresent = entries.any {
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
                val systemIcon = rawDrawable?.let { drawable ->
                    val badged = runCatching { packageManager.getUserBadgedIcon(drawable, primaryUser) }
                        .getOrDefault(drawable)
                    runCatching {
                        badged.toBitmap(
                            width = iconSizePx,
                            height = iconSizePx,
                            config = Bitmap.Config.ARGB_8888,
                        ).asImageBitmap()
                    }.getOrNull()
                }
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
                val id = ComponentKeys.forComponent(component.flattenToString(), primarySerial)
                if (seenIds.add(id)) {
                    entries += AppEntry(
                        id = id,
                        label = label,
                        componentName = component,
                        packageName = component.packageName,
                        activityName = component.className,
                        icon = packIcon ?: systemIcon,
                        monochromeIcon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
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

    /** Loads the system activity icon and applies the profile badge (work profile / Dual Messenger). */
    private fun loadSystemIcon(
        info: LauncherActivityInfo,
        component: ComponentName,
        user: UserHandle,
        packageManager: PackageManager,
        densityDpi: Int,
        iconSizePx: Int,
    ): ImageBitmap? {
        val drawable = runCatching { info.getIcon(densityDpi) }.getOrNull()
            ?: runCatching { packageManager.getActivityIcon(component) }.getOrNull()
            ?: return null
        val badged = runCatching { packageManager.getUserBadgedIcon(drawable, user) }.getOrDefault(drawable)
        return runCatching {
            badged.toBitmap(
                width = iconSizePx,
                height = iconSizePx,
                config = Bitmap.Config.ARGB_8888,
            ).asImageBitmap()
        }.getOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun extractMonochromeIcon(
        info: LauncherActivityInfo,
        component: ComponentName,
        densityDpi: Int,
        iconSizePx: Int,
    ): ImageBitmap? {
        val candidates = listOfNotNull(
            runCatching { info.getIcon(densityDpi) }.getOrNull(),
            runCatching { appContext.packageManager.getActivityIcon(component) }.getOrNull(),
        )
        for (drawable in candidates) {
            val adaptive = drawable as? AdaptiveIconDrawable ?: continue
            val monochrome = adaptive.monochrome ?: continue
            val bitmap = runCatching {
                monochrome.toBitmap(
                    width = iconSizePx,
                    height = iconSizePx,
                    config = Bitmap.Config.ARGB_8888,
                ).asImageBitmap()
            }.getOrNull()
            if (bitmap != null) return bitmap
        }
        return null
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun extractMonochromeFromDrawable(
        drawable: android.graphics.drawable.Drawable?,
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

    private companion object {
        const val ICON_SIZE_DP = 48f
    }
}
