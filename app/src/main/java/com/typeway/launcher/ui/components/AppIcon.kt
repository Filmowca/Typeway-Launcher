package com.typeway.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.typeway.launcher.data.AppEntry
import java.util.Locale

/** Provided at the app root; mirrors the user's "Material You themed icons" setting (API 33+). */
val LocalThemedIconsEnabled = compositionLocalOf { false }

/** Rounded launcher icon with a tonal initial fallback when a bitmap is unavailable. */
@Composable
fun AppIcon(
    bitmap: ImageBitmap?,
    label: String,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerPercent: Int = 26,
    fallbackTextSize: TextUnit = (size.value * 0.36f).sp,
) {
    val shape = RoundedCornerShape(percent = cornerPercent)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape),
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.trim().take(1).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = fallbackTextSize),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * App icon that renders the Material You themed variant (monochrome layer tinted with
 * primaryContainer / onPrimaryContainer) when enabled via [LocalThemedIconsEnabled] and the app
 * actually provides a monochrome layer; otherwise falls back to the standard icon.
 */
@Composable
fun AppIcon(
    app: AppEntry,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerPercent: Int = 26,
    fallbackTextSize: TextUnit = (size.value * 0.36f).sp,
) {
    val themedEnabled = LocalThemedIconsEnabled.current
    val monochrome = app.monochromeIcon
    // External icon pack icons take precedence; Material You themed rendering applies as the
    // fallback for apps the selected pack does not cover (or when no pack is selected).
    if (app.iconFromPack && app.icon != null) {
        AppIcon(
            bitmap = app.icon,
            label = app.label,
            size = size,
            modifier = modifier,
            cornerPercent = cornerPercent,
            fallbackTextSize = fallbackTextSize,
        )
    } else if (themedEnabled && monochrome != null) {
        ThemedAppIcon(
            monochrome = monochrome,
            size = size,
            modifier = modifier,
            cornerPercent = cornerPercent,
        )
    } else {
        AppIcon(
            bitmap = app.icon,
            label = app.label,
            size = size,
            modifier = modifier,
            cornerPercent = cornerPercent,
            fallbackTextSize = fallbackTextSize,
        )
    }
}

@Composable
private fun ThemedAppIcon(
    monochrome: ImageBitmap,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerPercent: Int = 26,
) {
    val shape = RoundedCornerShape(percent = cornerPercent)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = monochrome,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimaryContainer),
            modifier = Modifier.fillMaxSize(),
        )
    }
}
