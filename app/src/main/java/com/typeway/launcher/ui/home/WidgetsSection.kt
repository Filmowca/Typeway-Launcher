package com.typeway.launcher.ui.home

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.view.ViewGroup
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.style.TextOverflow
import com.typeway.launcher.data.QuickNote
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.typeway.launcher.R
import com.typeway.launcher.ui.components.rememberLongPressModifier
import com.typeway.launcher.ui.settings.SettingsChoiceChip
import com.typeway.launcher.ui.theme.LocalHomeOverlayPalette
import com.typeway.launcher.widget.LauncherWidgetHost
import com.typeway.launcher.widget.WidgetSlot
import com.typeway.launcher.widget.WidgetStackHeight
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Label string resource for a widget stack height preset. */
fun WidgetStackHeight.labelRes(): Int = when (this) {
    WidgetStackHeight.COMPACT -> R.string.widget_stack_height_compact
    WidgetStackHeight.MEDIUM -> R.string.widget_stack_height_medium
    WidgetStackHeight.LARGE -> R.string.widget_stack_height_large
}

/**
 * Unified, transparent, left-right swipeable Home panel. Media Player (when enabled and playing/
 * paused) and hosted AppWidget pages share ONE HorizontalPager; there is no vertical widget list
 * and no reserved space when no pages are available. Each page animates smoothly to its own
 * desired height (dedicated ~104 dp media card / per-widget heights), always clamped to the
 * available vertical budget measured here with BoxWithConstraints so Favorites and the Search Bar
 * can never clip, even with the IME open. Widget pages get exact dp bounds pushed into the hosted
 * AppWidgetHostView so internal layouts are re-rendered cleanly.
 */
@Composable
fun HomeWidgetStackPanel(
    items: List<StackItem>,
    availableHeight: Dp,
    defaultWidgetHeightDp: Int,
    widgetHost: LauncherWidgetHost,
    onLongPressWidget: (WidgetSlot) -> Unit,
    onInvalidSlot: (Int) -> Unit,
    onOpenMediaPlayer: () -> Unit,
    onNowPlayingPrevious: () -> Unit,
    onNowPlayingToggle: () -> Unit,
    onNowPlayingNext: () -> Unit,
    onCopyQuickNote: (QuickNote) -> Unit = {},
    onDeleteQuickNote: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return
    val showDots = items.size >= 2
    val dotsSpace = if (showDots) WIDGET_STACK_INDICATOR_SPACE else 0.dp
    val palette = LocalHomeOverlayPalette.current

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val constrainedAvailable = if (maxHeight.value.isFinite() && maxHeight < availableHeight) {
            maxHeight
        } else {
            availableHeight
        }
        val maxPagerHeight = (constrainedAvailable - dotsSpace).coerceAtLeast(0.dp)
        if (maxPagerHeight <= 0.dp) return@BoxWithConstraints

        val pagerState = rememberPagerState(initialPage = 0, pageCount = { items.size })
        val itemKeys = remember(items) { items.map { it.key } }
        val previousKeys = remember { mutableStateOf(itemKeys) }
        LaunchedEffect(itemKeys) {
            if (items.isEmpty()) {
                previousKeys.value = itemKeys
                return@LaunchedEffect
            }
            val oldKeys = previousKeys.value
            val oldKey = oldKeys.getOrNull(pagerState.currentPage)
            val preservedIndex = if (oldKey != null) itemKeys.indexOf(oldKey) else -1
            val targetPage = if (preservedIndex >= 0) {
                preservedIndex
            } else {
                pagerState.currentPage.coerceIn(0, items.lastIndex)
            }
            if (pagerState.currentPage != targetPage) {
                pagerState.scrollToPage(targetPage)
            }
            previousKeys.value = itemKeys
        }

        val pageHeights = remember(items, defaultWidgetHeightDp) {
            resolveHomeStackPageHeights(items, defaultWidgetHeightDp)
        }
        val currentPage = pagerState.currentPage.coerceIn(0, items.lastIndex)
        val targetPagerHeight = pageHeights.getOrElse(currentPage) { pageHeights.first() }.dp
            .coerceAtMost(maxPagerHeight)
        // Smoothly animate between per-widget target heights as pages change, then clamp the
        // rendered height (including mid-animation frames) to the measured vertical budget.
        val animatedPagerHeight by animateDpAsState(
            targetValue = targetPagerHeight,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "homePanelHeight",
        )
        val renderedPagerHeight = animatedPagerHeight.coerceIn(0.dp, maxPagerHeight)
        val totalHeight = renderedPagerHeight + dotsSpace

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(renderedPagerHeight),
                pageSpacing = 12.dp,
                beyondViewportPageCount = 1,
                key = { page -> items[page].key },
            ) { page ->
                when (val item = items[page]) {
                    is StackItem.MediaPlayer -> {
                        NowPlayingWidgetCard(
                            state = item.state,
                            onOpen = onOpenMediaPlayer,
                            onPrevious = onNowPlayingPrevious,
                            onTogglePlayPause = onNowPlayingToggle,
                            onNext = onNowPlayingNext,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    is StackItem.QuickNotes -> {
                        QuickNotesWidgetCard(
                            notes = item.notes,
                            onCopy = onCopyQuickNote,
                            onDelete = onDeleteQuickNote,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    is StackItem.AppWidget -> {
                        key(item.widgetId) {
                            WidgetSlotPage(
                                slot = item.slot,
                                widgetHost = widgetHost,
                                onLongPress = { onLongPressWidget(item.slot) },
                                onInvalidSlot = onInvalidSlot,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
            if (showDots) {
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(items.size) { index ->
                        val selected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(width = if (selected) 16.dp else 6.dp, height = 6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    palette.textColor.copy(alpha = if (selected) 0.9f else 0.42f),
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetSlotPage(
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
                onInvalidSlot(slot.appWidgetId)
            }
        }
    }

    val currentInfo = providerInfo ?: return
    val shape = RoundedCornerShape(20.dp)
    val longPressModifier = rememberLongPressModifier(onLongPress)
    val appliedBounds = remember(slot.appWidgetId) { intArrayOf(-1, -1) }

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .then(longPressModifier),
    ) {
        val widthDp = maxWidth.value.roundToInt().coerceAtLeast(1)
        val heightDp = maxHeight.value.roundToInt().coerceAtLeast(1)
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape),
            factory = { ctx ->
                val hostView = widgetHost.createViewSafely(ctx, slot.appWidgetId, currentInfo)
                    ?: AppWidgetHostView(ctx)
                hostView.layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                configureTransparentHostView(hostView, widthDp, heightDp)
                appliedBounds[0] = widthDp
                appliedBounds[1] = heightDp
                hostView
            },
            update = { hostView ->
                if (appliedBounds[0] != widthDp || appliedBounds[1] != heightDp) {
                    configureTransparentHostView(hostView, widthDp, heightDp)
                    appliedBounds[0] = widthDp
                    appliedBounds[1] = heightDp
                }
            },
        )
    }
}

@Suppress("DEPRECATION")
private fun configureTransparentHostView(
    hostView: AppWidgetHostView,
    widthDp: Int,
    heightDp: Int,
) {
    hostView.setPadding(0, 0, 0, 0)
    hostView.setBackgroundColor(android.graphics.Color.TRANSPARENT)
    val bounds = Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
    }
    runCatching {
        hostView.updateAppWidgetSize(Bundle(), widthDp, heightDp, widthDp, heightDp)
    }
    runCatching { hostView.updateAppWidgetOptions(bounds) }
}

/** Small prompt used only when the user selected the "mi. Weather widget only" mode. */
@Composable
fun WeatherWidgetOnlyPrompt(
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (compact) 6.dp else 10.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 12.dp else 14.dp),
        ) {
            Text(
                text = stringResource(R.string.weather_widget_only_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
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

/** Compact/Medium/Large selector for the global widget stack height. */
@Composable
fun WidgetStackHeightControl(
    height: WidgetStackHeight,
    onHeightChange: (WidgetStackHeight) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_widget_stack_height_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.settings_widget_stack_height_summary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WidgetStackHeight.entries.forEach { option ->
                SettingsChoiceChip(
                    label = stringResource(option.labelRes()),
                    selected = option == height,
                    onClick = { onHeightChange(option) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Compact translucent Quick Notes page inside the unified Home panel. */
@Composable
private fun QuickNotesWidgetCard(
    notes: List<QuickNote>,
    onCopy: (QuickNote) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.StickyNote2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.search_group_quick_notes),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            notes.take(2).forEach { note ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onCopy(note) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "• ${note.text}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { onDelete(note.id) },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.quick_note_delete_action),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Long-press menu for a widget on Home: guidance + remove button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetOptionsSheet(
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
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.widget_home_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(20.dp))
            OutlinedButton(
                onClick = onRemove,
                modifier = Modifier.fillMaxWidth(),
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
