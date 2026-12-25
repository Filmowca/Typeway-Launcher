package com.typeway.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.AppEntryKind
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
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = fallbackTextSize,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * App icon that renders:
 * - Material You themed variants (monochrome layer tinted with primaryContainer / onPrimaryContainer)
 *   when enabled via [LocalThemedIconsEnabled] and the app provides a monochrome layer;
 * - Tonal browser/globe badged icons for custom [AppEntryKind.WEB_SHORTCUT] entries;
 * - Standard or external-icon-pack bitmaps otherwise.
 */
@Composable
fun AppIcon(
    app: AppEntry,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerPercent: Int = 26,
    fallbackTextSize: TextUnit = (size.value * 0.36f).sp,
) {
    if (app.kind == AppEntryKind.WEB_SHORTCUT) {
        WebShortcutAppIcon(
            app = app,
            size = size,
            modifier = modifier,
            cornerPercent = cornerPercent,
            fallbackTextSize = fallbackTextSize,
        )
        return
    }

    val themedEnabled = LocalThemedIconsEnabled.current
    val monochrome = app.monochromeIcon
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
private fun WebShortcutAppIcon(
    app: AppEntry,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerPercent: Int = 26,
    fallbackTextSize: TextUnit = (size.value * 0.36f).sp,
) {
    val shape = RoundedCornerShape(percent = cornerPercent)
    val showBadge = size >= 34.dp
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            val initial = app.label.trim().firstOrNull { it.isLetterOrDigit() }
                ?.uppercase(Locale.getDefault())
            if (initial != null) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = fallbackTextSize,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    textAlign = TextAlign.Center,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(size * 0.52f),
                )
            }
        }
        if (showBadge) {
            val badgeSize = (size * 0.40f).coerceIn(14.dp, 20.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(badgeSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .padding(1.5.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(badgeSize * 0.72f),
                    )
                }
            }
        }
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
