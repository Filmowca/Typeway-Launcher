package com.typeway.launcher.data

import android.content.ComponentName
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

/**
 * A launchable app shown in search results.
 *
 * [id] is the flattened component name and is stable for LazyColumn keys and search result mapping.
 */
@Immutable
data class AppEntry(
    val id: String,
    val label: String,
    val componentName: ComponentName,
    val packageName: String,
    val activityName: String,
    val icon: ImageBitmap?,
    /** Monochrome adaptive-icon layer (API 33+), used for Material You themed icons when present. */
    val monochromeIcon: ImageBitmap? = null,
)
