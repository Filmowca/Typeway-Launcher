package com.typeway.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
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
 * Loads all launchable apps asynchronously via [LauncherApps] and keeps them fresh through
 * [LauncherApps.Callback] when packages are installed, removed, changed, or made unavailable.
 */
class AppRepository(context: Context) {

    private val appContext = context.applicationContext
    private val launcherApps: LauncherApps? = appContext.getSystemService(LauncherApps::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private var refreshJob: Job? = null
    private var callbackRegistered = false

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = refresh()

        override fun onPackageAdded(packageName: String, user: UserHandle) = refresh()

        override fun onPackageChanged(packageName: String, user: UserHandle) = refresh()

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = refresh()

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean,
        ) = refresh()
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

    /** Re-reads the launchable activity list. Safe to call repeatedly; newer refreshes win. */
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

    /** Launches the app's main activity on the current user. Returns false instead of crashing. */
    fun launch(app: AppEntry): Boolean {
        val service = launcherApps ?: return false
        return runCatching {
            service.startMainActivity(app.componentName, Process.myUserHandle(), null, null)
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
        val user = Process.myUserHandle()
        val activities = service.getActivityList(null, user)
        val metrics = appContext.resources.displayMetrics
        val densityDpi = metrics.densityDpi
        val iconSizePx = (ICON_SIZE_DP * metrics.density).roundToInt().coerceAtLeast(1)

        return activities.mapNotNull { info ->
            val component = info.componentName
            // Exclude Typeway itself from the app list.
            if (component.packageName == appContext.packageName) return@mapNotNull null

            val label = info.label?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                ?: component.packageName

            val icon = runCatching { info.getBadgedIcon(densityDpi) }.getOrNull()?.let { drawable ->
                runCatching {
                    drawable.toBitmap(
                        width = iconSizePx,
                        height = iconSizePx,
                        config = Bitmap.Config.ARGB_8888,
                    ).asImageBitmap()
                }.getOrNull()
            }

            AppEntry(
                id = component.flattenToString(),
                label = label,
                componentName = component,
                packageName = component.packageName,
                activityName = component.className,
                icon = icon,
                monochromeIcon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    extractMonochromeIcon(info, component, densityDpi, iconSizePx)
                } else {
                    null
                },
            )
        }.sortedWith(
            compareBy<AppEntry> { it.label.lowercase(Locale.getDefault()) }
                .thenBy { it.packageName }
                .thenBy { it.activityName },
        )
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

    private companion object {
        const val ICON_SIZE_DP = 48f
    }
}
