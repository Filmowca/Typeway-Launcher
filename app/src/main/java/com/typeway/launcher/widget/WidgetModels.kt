package com.typeway.launcher.widget

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.serialization.Serializable

/** Height presets for hosted widgets (compact / medium / tall). */
@Serializable
enum class WidgetHeight(val heightDp: Int) {
    COMPACT(120),
    MEDIUM(190),
    TALL(270);

    companion object {
        fun fromName(name: String?): WidgetHeight =
            entries.firstOrNull { it.name == name } ?: MEDIUM
    }
}

/** Persisted binding of an allocated AppWidgetHost ID to a chosen height preset. */
@Serializable
data class WidgetSlot(
    val appWidgetId: Int,
    val height: WidgetHeight = WidgetHeight.MEDIUM,
)

/** Installed widget provider shown in the Widget Picker. Not persisted. */
data class WidgetProviderEntry(
    val provider: AppWidgetProviderInfo,
    val appLabel: String,
    val widgetLabel: String,
    val packageName: String,
    val appIcon: ImageBitmap?,
    val gridWidth: Int,
    val gridHeight: Int,
)
