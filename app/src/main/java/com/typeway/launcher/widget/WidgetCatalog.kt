package com.typeway.launcher.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Loads installed AppWidgetProviderInfos with app labels/icons and estimated grid spans. */
object WidgetCatalog {

    fun loadInstalledProviders(context: Context): List<WidgetProviderEntry> {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val packageManager = appContext.packageManager
        val iconSizePx = (36f * appContext.resources.displayMetrics.density).roundToInt().coerceAtLeast(1)

        val providers = runCatching { manager.getInstalledProviders() }.getOrDefault(emptyList())

        return providers.map { info ->
            val packageName = info.provider.packageName
            val appInfo = runCatching { packageManager.getApplicationInfo(packageName, 0) }.getOrNull()
            val appLabel = appInfo?.let { runCatching { packageManager.getApplicationLabel(it).toString() }.getOrNull() }
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: packageName
            val appIcon = appInfo?.let { runCatching { packageManager.getApplicationIcon(it) }.getOrNull() }
                ?.let { drawable ->
                    runCatching {
                        drawable.toBitmap(
                            width = iconSizePx,
                            height = iconSizePx,
                            config = Bitmap.Config.ARGB_8888,
                        ).asImageBitmap()
                    }.getOrNull()
                }
            val widgetLabel = runCatching { info.loadLabel(packageManager) }.getOrNull()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: appLabel
            val (gridWidth, gridHeight) = estimateGridSize(info)

            WidgetProviderEntry(
                provider = info,
                appLabel = appLabel,
                widgetLabel = widgetLabel,
                packageName = packageName,
                appIcon = appIcon,
                gridWidth = gridWidth,
                gridHeight = gridHeight,
            )
        }.sortedWith(
            compareBy<WidgetProviderEntry> { it.appLabel.lowercase(Locale.getDefault()) }
                .thenBy { it.widgetLabel.lowercase(Locale.getDefault()) }
                .thenBy { it.provider.provider.flattenToString() },
        )
    }

    /** Smart initial height for a newly added widget based on provider metadata (92..220 dp). */
    fun smartDefaultHeightDp(provider: AppWidgetProviderInfo): Int {
        val targetCellHeight = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            provider.targetCellHeight
        } else {
            0
        }
        return computeSmartDefaultWidgetHeightDp(
            targetCellHeight = targetCellHeight,
            minHeightDp = provider.minHeight,
        )
    }

    /** Estimates the launcher grid size (in cells) for display in the picker. */
    fun estimateGridSize(provider: AppWidgetProviderInfo): Pair<Int, Int> {
        val targetWidth = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) provider.targetCellWidth else 0
        val targetHeight = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) provider.targetCellHeight else 0
        val width = if (targetWidth > 0) {
            targetWidth
        } else {
            ceil(provider.minWidth / CELL_SIZE_DP).toInt().coerceAtLeast(1)
        }
        val height = if (targetHeight > 0) {
            targetHeight
        } else {
            ceil(provider.minHeight / CELL_SIZE_DP).toInt().coerceAtLeast(1)
        }
        return width.coerceIn(1, 6) to height.coerceIn(1, 6)
    }

    private const val CELL_SIZE_DP = 70.0
}
