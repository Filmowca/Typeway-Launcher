package com.typeway.launcher.ui.theme

import android.app.WallpaperManager
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.typeway.launcher.data.HomeTextColor

/** Resolved Home overlay text palette (wallpaper-first surfaces only). */
data class HomeOverlayPalette(
    val textColor: Color,
    val secondaryTextColor: Color,
    val shadow: Shadow,
)

val LightHomeOverlayPalette = HomeOverlayPalette(
    textColor = Color.White,
    secondaryTextColor = Color.White.copy(alpha = 0.88f),
    shadow = Shadow(
        color = Color.Black.copy(alpha = 0.55f),
        offset = androidx.compose.ui.geometry.Offset(0f, 2f),
        blurRadius = 8f,
    ),
)

val DarkHomeOverlayPalette = HomeOverlayPalette(
    textColor = Color(0xFF1E1B16),
    secondaryTextColor = Color(0xFF3B352B),
    shadow = Shadow(
        color = Color.White.copy(alpha = 0.55f),
        offset = androidx.compose.ui.geometry.Offset(0f, 1.5f),
        blurRadius = 6f,
    ),
)

val LocalHomeOverlayPalette = compositionLocalOf { LightHomeOverlayPalette }

/**
 * Pure resolution for the Home Text Color setting:
 * - LIGHT: crisp white with subtle shadow (dark wallpapers)
 * - DARK: charcoal text with soft light halo (bright pastel wallpapers)
 * - AUTO: adapts from live wallpaper luminance when available, otherwise light/white
 */
fun resolveHomeOverlayPalette(
    homeTextColor: HomeTextColor,
    wallpaperLuminance: Float? = null,
): HomeOverlayPalette = when (homeTextColor) {
    HomeTextColor.LIGHT -> LightHomeOverlayPalette
    HomeTextColor.DARK -> DarkHomeOverlayPalette
    HomeTextColor.AUTO -> if (wallpaperLuminance != null && wallpaperLuminance > AUTO_DARK_TEXT_LUMINANCE_THRESHOLD) {
        DarkHomeOverlayPalette
    } else {
        LightHomeOverlayPalette
    }
}

private const val AUTO_DARK_TEXT_LUMINANCE_THRESHOLD = 0.58f

/** Reads live system wallpaper primary-color luminance for AUTO text contrast (no permission). */
private fun sampleWallpaperLuminance(context: android.content.Context): Float? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
    return runCatching {
        val manager = context.applicationContext.getSystemService(WallpaperManager::class.java)
        val colors = manager?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return@runCatching null
        Color(colors.primaryColor.toArgb()).luminance()
    }.getOrNull()
}

@Composable
fun rememberHomeOverlayPalette(homeTextColor: HomeTextColor): HomeOverlayPalette {
    val context = LocalContext.current
    val luminance = remember(homeTextColor) {
        if (homeTextColor == HomeTextColor.AUTO) sampleWallpaperLuminance(context) else null
    }
    return remember(homeTextColor, luminance) {
        resolveHomeOverlayPalette(homeTextColor, luminance)
    }
}
