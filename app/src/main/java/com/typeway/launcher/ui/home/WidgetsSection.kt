package com.typeway.launcher.ui.home

import android.appwidget.AppWidgetManager
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.typeway.launcher.R
import com.typeway.launcher.ui.components.rememberLongPressModifier
import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.widget.LauncherWidgetHost
import com.typeway.launcher.widget.WidgetHeight
import com.typeway.launcher.widget.WidgetSlot
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Label string resource for a widget height preset. */
fun WidgetHeight.labelRes(): Int = when (this) {
    WidgetHeight.COMPACT -> R.string.widget_height_compact
    WidgetHeight.MEDIUM -> R.string.widget_height_medium
    WidgetHeight.TALL -> R.string.widget_height_tall
}

/**
 * Top-area widgets: persists bound IDs via the ViewModel/Settings and renders each through
 * [LauncherWidgetHost] using AndroidView + AppWidgetHostView.
 */
@Composable
fun WidgetsTopArea(
    slots: List<WidgetSlot>,
    weatherMode: WeatherMode,
    widgetHost: LauncherWidgetHost,
    onAddWidget: (String?) -> Unit,
    onLongPressWidget: (WidgetSlot) -> Unit,
    onInvalidSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (weatherMode == WeatherMode.WIDGET_ONLY) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.weather_widget_only_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { onAddWidget("mi. Weather") }) {
                        Icon(
                            imageVector = Icons.Filled.Widgets,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.weather_add_mi_weather_widget))
                    }
                }
            }
        }

        slots.forEach { slot ->
            key(slot.appWidgetId) {
                WidgetSlotCard(
                    slot = slot,
                    widgetHost = widgetHost,
                    onLongPress = { onLongPressWidget(slot) },
                    onInvalidSlot = onInvalidSlot,
                )
            }
        }
    }
}

@Composable
fun WidgetSlotCard(
    slot: WidgetSlot,
    widgetHost: LauncherWidgetHost,
    onLongPress: () -> Unit,
    onInvalidSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val manager = remember(context) { AppWidgetManager.getInstance(context) }
    var providerInfo by remember(slot.appWidgetId) {
        mutableStateOf(runCatching { manager.getAppWidgetInfo(slot.appWidgetId) }.getOrNull())
    }

    LaunchedEffect(slot.appWidgetId) {
        if (providerInfo == null) {
            // Give the system a moment after boot/restart before treating the slot as orphaned.
            delay(1_200L)
            val refreshed = runCatching { manager.getAppWidgetInfo(slot.appWidgetId) }.getOrNull()
            providerInfo = refreshed
            if (refreshed == null) {
                // Provider uninstalled or widget ID no longer valid: clean the persisted slot up.
                onInvalidSlot(slot.appWidgetId)
            }
        }
    }

    val currentInfo = providerInfo
    if (currentInfo != null) {
        val shape = RoundedCornerShape(24.dp)
        val longPressModifier = rememberLongPressModifier(onLongPress)

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .then(longPressModifier),
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(slot.height.heightDp.dp)
                    .clip(shape),
                factory = { ctx ->
                    val hostView = widgetHost.createViewSafely(ctx, slot.appWidgetId, currentInfo)
                        ?: FrameLayout(ctx)
                    hostView.layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    hostView
                },
            )
        }
    }
}

/** Compact/Medium/Tall slider used from the Home widget sheet and Settings → Widgets. */
@Composable
fun WidgetHeightControl(
    height: WidgetHeight,
    onHeightChange: (WidgetHeight) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = WidgetHeight.entries
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.widget_height_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    R.string.widget_height_value,
                    stringResource(height.labelRes()),
                    height.heightDp,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Slider(
            value = height.ordinal.toFloat(),
            onValueChange = { raw ->
                val newHeight = entries[raw.roundToInt().coerceIn(0, entries.lastIndex)]
                if (newHeight != height) onHeightChange(newHeight)
            },
            valueRange = 0f..(entries.size - 1).toFloat(),
            steps = entries.size - 2,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            entries.forEach { preset ->
                Text(
                    text = stringResource(preset.labelRes()),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (preset == height) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

/** Long-press menu for a widget on Home: height slider + remove button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetOptionsSheet(
    slot: WidgetSlot,
    onHeightChange: (WidgetHeight) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.widget_options_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(16.dp))
            WidgetHeightControl(
                height = slot.height,
                onHeightChange = onHeightChange,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.widget_home_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(12.dp))
                OutlinedButton(
                    onClick = onRemove,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.widget_remove))
                }
            }
        }
    }
}
