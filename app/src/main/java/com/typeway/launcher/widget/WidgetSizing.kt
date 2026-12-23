package com.typeway.launcher.widget

import kotlin.math.abs

/** Allowed per-widget height range in dp on Home. */
const val WIDGET_HEIGHT_MIN_DP = 76
const val WIDGET_HEIGHT_MAX_DP = 260

/** Smart default height range derived from AppWidgetProviderInfo metadata when adding a widget. */
const val SMART_DEFAULT_WIDGET_HEIGHT_MIN_DP = 92
const val SMART_DEFAULT_WIDGET_HEIGHT_MAX_DP = 220

/** Approximate dp per widget grid row used when deriving a height from targetCellHeight. */
const val SMART_DEFAULT_CELL_HEIGHT_DP = 68

/**
 * Curated per-widget height presets shown as quick chips in Settings. Fine-grained dp values
 * (including smart defaults from provider metadata) are still persisted and resolved exactly.
 */
enum class WidgetSizePreset(val heightDp: Int) {
    COMPACT(92),
    MEDIUM(136),
    LARGE(184),
    EXTRA_LARGE(236);

    companion object {
        /** Nearest preset for highlighting the current state of a fine-grained widget height. */
        fun nearestTo(heightDp: Int): WidgetSizePreset = entries.minWith(
            compareBy<WidgetSizePreset> { abs(it.heightDp - heightDp) }
                .thenBy { it.ordinal },
        )
    }
}

fun clampWidgetHeightDp(heightDp: Int): Int =
    heightDp.coerceIn(WIDGET_HEIGHT_MIN_DP, WIDGET_HEIGHT_MAX_DP)

/**
 * Resolves a widget's own height, falling back to the previous global panel height for legacy
 * saved slots that predate per-widget heights.
 */
fun resolveWidgetHeightDp(slot: WidgetSlot, fallbackGlobalHeightDp: Int): Int =
    clampWidgetHeightDp(slot.heightDp ?: fallbackGlobalHeightDp)

/**
 * Smart default height for a newly added widget: `targetCellHeight` (API 31+) wins, otherwise
 * the provider's `minHeight` (dp) is used, clamped neatly to 92..220 dp.
 */
fun computeSmartDefaultWidgetHeightDp(
    targetCellHeight: Int,
    minHeightDp: Int,
): Int {
    val raw = when {
        targetCellHeight > 0 -> targetCellHeight * SMART_DEFAULT_CELL_HEIGHT_DP
        minHeightDp > 0 -> minHeightDp
        else -> WidgetSizePreset.COMPACT.heightDp
    }
    return raw.coerceIn(SMART_DEFAULT_WIDGET_HEIGHT_MIN_DP, SMART_DEFAULT_WIDGET_HEIGHT_MAX_DP)
}
