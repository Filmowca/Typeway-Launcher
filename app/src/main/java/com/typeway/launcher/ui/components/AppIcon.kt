package com.typeway.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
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

private val GRAYSCALE_FILTER: ColorFilter = ColorFilter.colorMatrix(
    ColorMatrix().apply { setToSaturation(0f) },
)

/** Rounded launcher icon with a tonal initial fallback when a bitmap is unavailable. */
@Composable
fun AppIcon(
    bitmap: ImageBitmap?,
    label: String,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerPercent: Int = 26,
    fallbackTextSize: TextUnit = (size.value * 0.36f).sp,
    shapeOverride: Shape? = null,
    grayscale: Boolean = false,
) {
    val shape = shapeOverride ?: LocalIconShapeOption.current.toComposeShape()
    val alphaModifier = if (grayscale) Modifier.alpha(0.68f) else Modifier
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = if (grayscale) GRAYSCALE_FILTER else null,
            modifier = modifier
                .size(size)
                .then(alphaModifier)
                .clip(shape),
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .then(alphaModifier)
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
 * - User-selected [LocalIconShapeOption] clipping (Squircle, Rounded Square, Circle, Teardrop, Hexagon);
 * - Material You themed variants (monochrome layer tinted with primaryContainer / onPrimaryContainer);
 * - Tonal browser/globe badged icons for custom [AppEntryKind.WEB_SHORTCUT] entries;
 * - Optional Android 15+ Archived cloud badge & Digital Wellbeing Suspended grayscale/hourglass badge;
 * - Optional opt-in in-memory notification dot/count badge.
 */
@Composable
fun AppIcon(
    app: AppEntry,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerPercent: Int = 26,
    fallbackTextSize: TextUnit = (size.value * 0.36f).sp,
    notificationCount: Int = 0,
) {
    val showStatusBadges = LocalShowAppStatusBadges.current
    val showSuspended = showStatusBadges && app.isSuspended
    val showArchived = showStatusBadges && app.isArchived && !showSuspended
    val showBadgeArea = size >= 30.dp && (showSuspended || showArchived || notificationCount > 0)

    if (!showBadgeArea) {
        AppIconCore(
            app = app,
            size = size,
            modifier = modifier,
            cornerPercent = cornerPercent,
            fallbackTextSize = fallbackTextSize,
            grayscale = showSuspended,
        )
        return
    }

    Box(modifier = modifier.size(size)) {
        AppIconCore(
            app = app,
            size = size,
            cornerPercent = cornerPercent,
            fallbackTextSize = fallbackTextSize,
            grayscale = showSuspended,
        )
        if (showSuspended || showArchived) {
            val statusSize = (size * 0.38f).coerceIn(13.dp, 18.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(statusSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (showSuspended) Icons.Filled.HourglassEmpty else Icons.Filled.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(statusSize * 0.68f),
                )
            }
        }
        if (notificationCount > 0) {
            NotificationBadge(
                count = notificationCount,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp),
            )
        }
    }
}

@Composable
private fun AppIconCore(
    app: AppEntry,
    size: Dp,
    modifier: Modifier = Modifier,
    cornerPercent: Int = 26,
    fallbackTextSize: TextUnit = (size.value * 0.36f).sp,
    grayscale: Boolean = false,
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
            grayscale = grayscale,
        )
    } else if (themedEnabled && monochrome != null) {
        ThemedAppIcon(
            monochrome = monochrome,
            size = size,
            modifier = modifier,
            grayscale = grayscale,
        )
    } else {
        AppIcon(
            bitmap = app.icon,
            label = app.label,
            size = size,
            modifier = modifier,
            cornerPercent = cornerPercent,
            fallbackTextSize = fallbackTextSize,
            grayscale = grayscale,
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
    val shape = LocalIconShapeOption.current.toComposeShape()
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
    grayscale: Boolean = false,
) {
    val shape = LocalIconShapeOption.current.toComposeShape()
    Box(
        modifier = modifier
            .size(size)
            .then(if (grayscale) Modifier.alpha(0.68f) else Modifier)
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
