package com.typeway.launcher.iconpack

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import org.xmlpull.v1.XmlPullParser
import java.util.Locale
import kotlin.math.roundToInt

/** Installed third-party icon pack shown in the picker. */
data class IconPackInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

/**
 * Discovers installed Android icon packs (ADW/Nova/Go/LauncherPro/TeslaUnread theme intents),
 * parses their `appfilter.xml` from `res/xml` or `assets/` on IO, and resolves themed icons with
 * an in-memory LRU bitmap cache. Failures always return null so callers fall back to system icons.
 */
class IconPackManager(context: Context) {

    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val displayMetrics = appContext.resources.displayMetrics
    private val densityDpi = displayMetrics.densityDpi
    private val pickerIconSizePx = (40f * displayMetrics.density).roundToInt().coerceAtLeast(1)
    private val iconCache = LruCache<String, ImageBitmap>(CACHE_MAX_ENTRIES)

    private var loadedPackageName: String? = null
    private var loadedResources: Resources? = null
    private var loadedFilter: AppFilter? = null

    /** Queries all standard launcher theme intents and deduplicates icon packs by package name. */
    @Suppress("DEPRECATION")
    fun discoverIconPacks(): List<IconPackInfo> {
        val found = LinkedHashMap<String, IconPackInfo>()
        for (action in ICON_PACK_INTENT_ACTIONS) {
            val intent = Intent(action).addCategory(Intent.CATEGORY_DEFAULT)
            val resolved = runCatching { packageManager.queryIntentActivities(intent, 0) }.getOrNull().orEmpty()
            for (resolveInfo in resolved) {
                val activityInfo = resolveInfo.activityInfo ?: continue
                val packageName = activityInfo.packageName
                if (packageName.isNullOrEmpty() || packageName == appContext.packageName || found.containsKey(packageName)) continue
                val label = runCatching { activityInfo.loadLabel(packageManager)?.toString() }
                    .getOrNull()
                    ?.trim()
                    .orEmpty()
                    .ifEmpty { packageName }
                val icon = runCatching { activityInfo.loadIcon(packageManager) }.getOrNull()?.let { drawable ->
                    runCatching {
                        drawable.toBitmap(
                            width = pickerIconSizePx,
                            height = pickerIconSizePx,
                            config = Bitmap.Config.ARGB_8888,
                        ).asImageBitmap()
                    }.getOrNull()
                }
                found[packageName] = IconPackInfo(
                    packageName = packageName,
                    label = label,
                    icon = icon,
                )
            }
        }
        return found.values.sortedWith(
            compareBy<IconPackInfo> { it.label.lowercase(Locale.getDefault()) }
                .thenBy { it.packageName },
        )
    }

    /**
     * Loads and caches the selected pack's appfilter (or resets to system icons when null/missing).
     * Returns true only when the pack is installed and its resources are available.
     */
    fun preparePack(packageName: String?): Boolean {
        val pkg = packageName?.trim()?.takeIf { it.isNotEmpty() }
        if (pkg == null) {
            resetLoadedPack()
            return false
        }
        if (pkg == loadedPackageName && loadedResources != null && loadedFilter != null) {
            val stillInstalled = runCatching { packageManager.getApplicationInfo(pkg, 0) }.isSuccess
            if (stillInstalled) return true
            invalidate(pkg)
            return false
        }
        val resources = runCatching { packageManager.getResourcesForApplication(pkg) }.getOrNull()
        if (resources == null) {
            invalidate(pkg)
            return false
        }
        val filter = parseAppFilter(pkg, resources)
        loadedPackageName = pkg
        loadedResources = resources
        loadedFilter = filter
        return true
    }

    /** Resolves a pack drawable for an app (with user badging) and caches the rendered bitmap. */
    fun getIconBitmap(
        packageName: String,
        className: String,
        userHandle: UserHandle,
        userSerialNumber: Long,
        sizePx: Int,
    ): ImageBitmap? {
        val packPkg = loadedPackageName ?: return null
        val resources = loadedResources ?: return null
        val filter = loadedFilter ?: return null
        val drawableName = filter.findDrawable(packageName, className) ?: return null
        if (drawableName.isBlank()) return null

        val cacheKey = "$packPkg|$packageName/$className|$userSerialNumber|$sizePx"
        iconCache.get(cacheKey)?.let { return it }

        val resourceId = resources.getIdentifier(drawableName, "drawable", packPkg)
            .takeIf { it != 0 }
            ?: resources.getIdentifier(drawableName, "mipmap", packPkg)
        if (resourceId == 0) return null
        val drawable = runCatching {
            resources.getDrawableForDensity(resourceId, densityDpi, null)
        }.getOrNull() ?: return null
        val badged = runCatching {
            packageManager.getUserBadgedIcon(drawable, userHandle)
        }.getOrNull() ?: drawable
        val bitmap = runCatching {
            badged.toBitmap(
                width = sizePx,
                height = sizePx,
                config = Bitmap.Config.ARGB_8888,
            ).asImageBitmap()
        }.getOrNull() ?: return null
        iconCache.put(cacheKey, bitmap)
        return bitmap
    }

    /** Lists unique sorted drawable names declared in [packPackage]'s `appfilter.xml`. */
    fun listDrawableNames(packPackage: String): List<String> {
        val pkg = packPackage.trim().takeIf { it.isNotEmpty() } ?: return emptyList()
        val resources = runCatching { packageManager.getResourcesForApplication(pkg) }.getOrNull()
            ?: return emptyList()
        val filter = if (pkg == loadedPackageName && loadedFilter != null) {
            loadedFilter!!
        } else {
            parseAppFilter(pkg, resources)
        }
        return (filter.components.values.asSequence() + filter.packages.values.asSequence())
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
            .toList()
    }

    /** Loads a single named drawable from [packPackage] (for per-app custom icon overrides). */
    fun loadDrawableByName(
        packPackage: String,
        drawableName: String,
        userHandle: UserHandle?,
        sizePx: Int,
    ): ImageBitmap? {
        val pkg = packPackage.trim().takeIf { it.isNotEmpty() } ?: return null
        val name = drawableName.trim().takeIf { it.isNotEmpty() } ?: return null
        val cacheKey = "custom|$pkg|$name|${userHandle?.hashCode() ?: 0}|$sizePx"
        iconCache.get(cacheKey)?.let { return it }

        val resources = runCatching { packageManager.getResourcesForApplication(pkg) }.getOrNull()
            ?: return null
        val resourceId = resources.getIdentifier(name, "drawable", pkg)
            .takeIf { it != 0 }
            ?: resources.getIdentifier(name, "mipmap", pkg)
        if (resourceId == 0) return null
        val drawable = runCatching {
            resources.getDrawableForDensity(resourceId, densityDpi, null)
        }.getOrNull() ?: return null
        val badged = if (userHandle != null) {
            runCatching { packageManager.getUserBadgedIcon(drawable, userHandle) }.getOrNull() ?: drawable
        } else {
            drawable
        }
        val bitmap = runCatching {
            badged.toBitmap(
                width = sizePx,
                height = sizePx,
                config = Bitmap.Config.ARGB_8888,
            ).asImageBitmap()
        }.getOrNull() ?: return null
        iconCache.put(cacheKey, bitmap)
        return bitmap
    }

    /** Clears cached pack/filter data, e.g. when the active pack is uninstalled or updated. */
    fun invalidate(packageName: String? = null) {
        if (packageName == null || packageName == loadedPackageName) {
            resetLoadedPack()
        }
        iconCache.evictAll()
    }

    private fun resetLoadedPack() {
        loadedPackageName = null
        loadedResources = null
        loadedFilter = null
    }

    private fun parseAppFilter(packageName: String, resources: Resources): AppFilter {
        val xmlResourceId = runCatching {
            resources.getIdentifier("appfilter", "xml", packageName)
        }.getOrDefault(0)

        if (xmlResourceId != 0) {
            // Standard case: res/xml/appfilter.xml compiled to binary XML -> XmlPullParser.
            val fromCompiledXml = runCatching {
                val parser = resources.getXml(xmlResourceId)
                val builder = AppFilterBuilder()
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "item") {
                        builder.addEntry(
                            component = parser.getAttributeValue(null, "component"),
                            drawable = parser.getAttributeValue(null, "drawable"),
                        )
                    }
                    event = parser.next()
                }
                builder.build()
            }.getOrNull()
            if (fromCompiledXml?.hasEntries() == true) return fromCompiledXml

            // Fallback: some packs ship plain text XML in res/xml.
            val fromRawXml = runCatching {
                resources.openRawResource(xmlResourceId).bufferedReader(Charsets.UTF_8).use { reader ->
                    IconPackParser.parse(reader.readText())
                }
            }.getOrNull()
            if (fromRawXml?.hasEntries() == true) return fromRawXml
        }

        // Second standard location: assets/appfilter.xml.
        val fromAssets = runCatching {
            resources.assets.open("appfilter.xml").bufferedReader(Charsets.UTF_8).use { reader ->
                IconPackParser.parse(reader.readText())
            }
        }.getOrNull()
        return fromAssets ?: AppFilter(emptyMap(), emptyMap())
    }

    private fun AppFilter.hasEntries(): Boolean = components.isNotEmpty() || packages.isNotEmpty()

    private companion object {
        const val CACHE_MAX_ENTRIES = 256
        val ICON_PACK_INTENT_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.anddoes.launcher.THEME",
            "com.gau.go.launcherex.theme",
            "com.teslacoilsw.launcher.THEME",
        )
    }
}
