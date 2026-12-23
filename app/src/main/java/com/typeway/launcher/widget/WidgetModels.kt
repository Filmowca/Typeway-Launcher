package com.typeway.launcher.widget

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.serialization.Serializable

/** Legacy per-slot height presets retained for backup/serialization compatibility. */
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

/** Global height of the swipeable media & widget panel on Home (compact / medium / large). */
@Serializable
enum class WidgetStackHeight(val heightDp: Int) {
    COMPACT(84),
    MEDIUM(124),
    LARGE(164),
}

/** Vertical placement of the unified media & widget panel relative to Favorites on Home. */
@Serializable
enum class WidgetStackPlacement {
    ABOVE_FAVORITES,
    BELOW_FAVORITES,
}

/** Persisted binding of an allocated AppWidgetHost ID to its own height (plus legacy preset). */
@Serializable
data class WidgetSlot(
    val appWidgetId: Int,
    val height: WidgetHeight = WidgetHeight.MEDIUM,
    /** Fine-grained per-widget height in dp (76..260); null falls back to the global height. */
    val heightDp: Int? = null,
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
