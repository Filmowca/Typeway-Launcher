package com.typeway.launcher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.typeway.launcher.data.AppEntry
import java.util.Locale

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

@Composable
fun AppIcon(
    app: AppEntry,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    AppIcon(
        bitmap = app.icon,
        label = app.label,
        size = size,
        modifier = modifier,
    )
}
