package com.typeway.launcher.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeway.launcher.R
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.FavoriteFolder
import com.typeway.launcher.data.FavoritesDisplayMode
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.components.LocalFrostedGlassEnabled
import com.typeway.launcher.ui.components.LocalHapticsEnabled
import com.typeway.launcher.ui.components.LocalIconShapeOption
import com.typeway.launcher.ui.components.LocalTextOnlyMode
import com.typeway.launcher.ui.components.NotificationBadge
import com.typeway.launcher.ui.components.toComposeShape
import com.typeway.launcher.ui.theme.LocalHomeOverlayPalette
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Resolved pinned item ready for display (missing/uninstalled apps are omitted). */
sealed interface FavoriteDisplayItem {
    val itemId: String

    data class App(
        override val itemId: String,
        val app: AppEntry,
    ) : FavoriteDisplayItem

    data class Folder(
        override val itemId: String,
        val folder: FavoriteFolder,
        val apps: List<AppEntry>,
    ) : FavoriteDisplayItem
}

/**
 * Exact layout metrics shared by HomeScreen's height budget and [FavoritesIdleZone].
 * Every visible row has a fixed, intact height (icon + optional single-line label + padding) so
 * favorites can never be clipped behind the search bar.
 */
data class FavoritesLayoutMetrics(
    val rows: Int,
    val visibleColumns: Int,
    val cellWidth: Dp,
    val cellHeight: Dp,
    val horizontalSpacing: Dp,
    val verticalSpacing: Dp,
    val gridHeight: Dp,
    val hasOverflow: Boolean,
    val indicatorSpace: Dp,
    val totalHeight: Dp,
)

fun computeFavoritesLayoutMetrics(
    displayMode: FavoritesDisplayMode,
    iconSize: Dp,
    columns: Int,
    showLabels: Boolean,
    rowCount: Int,
    itemCount: Int,
    availableWidth: Dp,
    labelLineHeight: Dp,
): FavoritesLayoutMetrics {
    val rows = rowCount.coerceIn(UserSettings.MIN_FAVORITE_ROWS, UserSettings.MAX_FAVORITE_ROWS)
    val visibleColumns = when (displayMode) {
        FavoritesDisplayMode.ICONS_WITH_LABELS -> columns.coerceIn(
            UserSettings.MIN_FAVORITE_COLUMNS,
            UserSettings.MAX_FAVORITE_COLUMNS,
        )
        FavoritesDisplayMode.COMPACT_PILLS -> 2
    }
    val horizontalSpacing = when (displayMode) {
        FavoritesDisplayMode.ICONS_WITH_LABELS -> 2.dp
        FavoritesDisplayMode.COMPACT_PILLS -> 8.dp
    }
    val verticalSpacing = when (displayMode) {
        FavoritesDisplayMode.ICONS_WITH_LABELS -> 4.dp
        FavoritesDisplayMode.COMPACT_PILLS -> 8.dp
    }
    val cellHeight = when (displayMode) {
        FavoritesDisplayMode.ICONS_WITH_LABELS -> {
            // 6 dp top + 6 dp bottom padding + icon (+ 4 dp spacer + label line height).
            val base = iconSize + 12.dp
            if (showLabels) base + 4.dp + labelLineHeight else base
        }
        FavoritesDisplayMode.COMPACT_PILLS -> 48.dp
    }
    val cellWidth = ((availableWidth - horizontalSpacing * (visibleColumns - 1)) / visibleColumns)
        .coerceAtLeast(44.dp)
    val gridHeight = cellHeight * rows + verticalSpacing * (rows - 1)
    val hasOverflow = itemCount > visibleColumns * rows
    // Indicator = 4 dp top gap + 2 dp track; 4 dp bottom padding is added separately below.
    val indicatorSpace = if (hasOverflow) 6.dp else 0.dp
    return FavoritesLayoutMetrics(
        rows = rows,
        visibleColumns = visibleColumns,
        cellWidth = cellWidth,
        cellHeight = cellHeight,
        horizontalSpacing = horizontalSpacing,
        verticalSpacing = verticalSpacing,
        gridHeight = gridHeight,
        hasOverflow = hasOverflow,
        indicatorSpace = indicatorSpace,
        totalHeight = gridHeight + 4.dp + indicatorSpace,
    )
}

/**
 * Idle thumb zone: frameless Favorites & Folders floating directly over the wallpaper above the
 * search bar. Only folders use a subtle translucent badge around their mini icon grid.
 * Items scroll horizontally in 1 or 2 fully visible rows; a tiny indicator appears when more
 * favorites exist than fit on one screen width.
 */
@Composable
fun FavoritesIdleZone(
    items: List<FavoriteDisplayItem>,
    displayMode: FavoritesDisplayMode,
    iconSize: Dp,
    columns: Int,
    rowCount: Int,
    showLabels: Boolean,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenFolder: (FavoriteDisplayItem.Folder) -> Unit,
    onLongPressApp: (FavoriteDisplayItem.App) -> Unit,
    onLongPressFolder: (FavoriteDisplayItem.Folder) -> Unit,
    modifier: Modifier = Modifier,
    resetTick: Long = 0L,
    notificationCounts: Map<String, Int> = emptyMap(),
    favoriteSwipeEnabled: Boolean = false,
    favoriteSwipeActions: Map<String, String> = emptyMap(),
    onSwipeUpFavorite: (FavoriteDisplayItem) -> Unit = {},
) {
    val textOnly = LocalTextOnlyMode.current
    val effectiveDisplayMode = if (textOnly) FavoritesDisplayMode.COMPACT_PILLS else displayMode
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (items.isEmpty()) {
            EmptyFavoritesHint(modifier = Modifier.align(Alignment.Center))
        } else {
            val density = LocalDensity.current
            val metrics = remember(
                effectiveDisplayMode,
                iconSize,
                columns,
                showLabels,
                rowCount,
                items.size,
                maxWidth,
                density,
            ) {
                computeFavoritesLayoutMetrics(
                    displayMode = effectiveDisplayMode,
                    iconSize = iconSize,
                    columns = columns,
                    showLabels = showLabels,
                    rowCount = rowCount,
                    itemCount = items.size,
                    availableWidth = (maxWidth - 24.dp).coerceAtLeast(1.dp),
                    labelLineHeight = with(density) { 13.sp.toDp() },
                )
            }
            val gridState = rememberLazyGridState()
            LaunchedEffect(resetTick) {
                if (resetTick > 0L) {
                    gridState.scrollToItem(0)
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (effectiveDisplayMode) {
                    FavoritesDisplayMode.ICONS_WITH_LABELS -> FavoritesIconGrid(
                        items = items,
                        metrics = metrics,
                        iconSize = iconSize,
                        showLabels = showLabels,
                        gridState = gridState,
                        notificationCounts = notificationCounts,
                        favoriteSwipeEnabled = favoriteSwipeEnabled,
                        favoriteSwipeActions = favoriteSwipeActions,
                        onSwipeUpFavorite = onSwipeUpFavorite,
                        onLaunchApp = onLaunchApp,
                        onOpenFolder = onOpenFolder,
                        onLongPressApp = onLongPressApp,
                        onLongPressFolder = onLongPressFolder,
                    )

                    FavoritesDisplayMode.COMPACT_PILLS -> FavoritesPillGrid(
                        items = items,
                        metrics = metrics,
                        gridState = gridState,
                        notificationCounts = notificationCounts,
                        favoriteSwipeEnabled = favoriteSwipeEnabled,
                        favoriteSwipeActions = favoriteSwipeActions,
                        onSwipeUpFavorite = onSwipeUpFavorite,
                        onLaunchApp = onLaunchApp,
                        onOpenFolder = onOpenFolder,
                        onLongPressApp = onLongPressApp,
                        onLongPressFolder = onLongPressFolder,
                    )
                }

                if (metrics.hasOverflow) {
                    FavoritesScrollIndicator(
                        itemsCount = items.size,
                        metrics = metrics,
                        gridState = gridState,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun EmptyFavoritesHint(modifier: Modifier = Modifier) {
    val palette = LocalHomeOverlayPalette.current
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.idle_hint),
            style = MaterialTheme.typography.bodyLarge.copy(
                color = palette.textColor.copy(alpha = 0.92f),
                shadow = palette.shadow,
            ),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.favorites_empty_hint),
            style = MaterialTheme.typography.bodySmall.copy(
                color = palette.textColor.copy(alpha = 0.75f),
                shadow = palette.shadow,
            ),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FavoritesScrollIndicator(
    itemsCount: Int,
    metrics: FavoritesLayoutMetrics,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
) {
    val palette = LocalHomeOverlayPalette.current
    val density = LocalDensity.current
    val totalColumns = ceil(itemsCount / metrics.rows.toFloat()).toInt().coerceAtLeast(1)
    val visibleColumns = metrics.visibleColumns.coerceAtLeast(1)
    val cellStepPx = with(density) {
        (metrics.cellWidth + metrics.horizontalSpacing).coerceAtLeast(1.dp).toPx()
    }
    val maxFirstColumn = (totalColumns - visibleColumns).coerceAtLeast(1)
    val trackWidth = 64.dp
    val thumbFraction = (visibleColumns.toFloat() / totalColumns).coerceIn(0.18f, 1f)
    val thumbWidth = trackWidth * thumbFraction
    val trackWidthPx = with(density) { trackWidth.toPx() }
    val thumbWidthPx = with(density) { thumbWidth.toPx() }
    val maxThumbOffsetPx = (trackWidthPx - thumbWidthPx).coerceAtLeast(0f)

    Box(
        modifier = Modifier
            .padding(top = 4.dp)
            .size(width = trackWidth, height = 2.dp)
            .clip(RoundedCornerShape(50))
            .background(palette.textColor.copy(alpha = 0.25f)),
    ) {
        Box(
            modifier = Modifier
                // Scroll position is read in the layout phase so scrolling never recomposes the dock.
                .offset {
                    val firstColumn = gridState.firstVisibleItemIndex / metrics.rows
                    val partial = (gridState.firstVisibleItemScrollOffset / cellStepPx).coerceIn(0f, 1f)
                    val progress = ((firstColumn + partial) / maxFirstColumn).coerceIn(0f, 1f)
                    IntOffset((maxThumbOffsetPx * progress).roundToInt(), 0)
                }
                .size(width = thumbWidth, height = 2.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.textColor.copy(alpha = 0.78f)),
        )
    }
}

@Composable
private fun FavoritesIconGrid(
    items: List<FavoriteDisplayItem>,
    metrics: FavoritesLayoutMetrics,
    iconSize: Dp,
    showLabels: Boolean,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    notificationCounts: Map<String, Int>,
    favoriteSwipeEnabled: Boolean,
    favoriteSwipeActions: Map<String, String>,
    onSwipeUpFavorite: (FavoriteDisplayItem) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenFolder: (FavoriteDisplayItem.Folder) -> Unit,
    onLongPressApp: (FavoriteDisplayItem.App) -> Unit,
    onLongPressFolder: (FavoriteDisplayItem.Folder) -> Unit,
) {
    LazyHorizontalGrid(
        rows = GridCells.Fixed(metrics.rows),
        state = gridState,
        modifier = Modifier
            .fillMaxWidth()
            .height(metrics.gridHeight)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(metrics.verticalSpacing),
        horizontalArrangement = Arrangement.spacedBy(metrics.horizontalSpacing),
    ) {
        items(items = items, key = { it.itemId }) { item ->
            val hasSwipeUp = favoriteSwipeEnabled && !favoriteSwipeActions[item.itemId].isNullOrBlank()
            when (item) {
                is FavoriteDisplayItem.App -> FavoriteAppCell(
                    item = item,
                    iconSize = iconSize,
                    cellWidth = metrics.cellWidth,
                    cellHeight = metrics.cellHeight,
                    showLabel = showLabels,
                    notificationCount = notificationCounts[item.app.packageName] ?: 0,
                    hasSwipeUpAction = hasSwipeUp,
                    onSwipeUp = { onSwipeUpFavorite(item) },
                    onClick = { onLaunchApp(item.app) },
                    onLongClick = { onLongPressApp(item) },
                )

                is FavoriteDisplayItem.Folder -> FavoriteFolderCell(
                    item = item,
                    iconSize = iconSize,
                    cellWidth = metrics.cellWidth,
                    cellHeight = metrics.cellHeight,
                    showLabel = showLabels,
                    notificationCount = item.apps.sumOf { notificationCounts[it.packageName] ?: 0 },
                    hasSwipeUpAction = hasSwipeUp,
                    onSwipeUp = { onSwipeUpFavorite(item) },
                    onClick = { onOpenFolder(item) },
                    onLongClick = { onLongPressFolder(item) },
                )
            }
        }
    }
}

private fun Modifier.favoriteSwipeUpGesture(
    enabled: Boolean,
    onSwipeUp: () -> Unit,
): Modifier {
    if (!enabled) return this
    return this.pointerInput(enabled) {
        val thresholdPx = 32.dp.toPx()
        val touchSlopPx = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
            val pointerId = down.id
            val startX = down.position.x
            val startY = down.position.y
            var triggered = false

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (!change.pressed) break

                val dx = change.position.x - startX
                val dy = change.position.y - startY

                if (triggered) {
                    change.consume()
                    continue
                }

                // Yield immediately to horizontal Favorites grid scrolling.
                if (abs(dx) > touchSlopPx && abs(dx) > abs(dy)) {
                    break
                }

                if (dy <= -thresholdPx && abs(dy) > abs(dx) * 1.3f) {
                    triggered = true
                    change.consume()
                    onSwipeUp()
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteAppCell(
    item: FavoriteDisplayItem.App,
    iconSize: Dp,
    cellWidth: Dp,
    cellHeight: Dp,
    showLabel: Boolean,
    notificationCount: Int,
    hasSwipeUpAction: Boolean,
    onSwipeUp: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val palette = LocalHomeOverlayPalette.current
    Column(
        modifier = Modifier
            .width(cellWidth)
            .height(cellHeight)
            .clip(RoundedCornerShape(18.dp))
            .favoriteSwipeUpGesture(
                enabled = hasSwipeUpAction,
                onSwipeUp = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwipeUp()
                },
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AppIcon(app = item.app, size = iconSize, notificationCount = notificationCount)
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.app.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    color = palette.textColor,
                    fontWeight = FontWeight.Medium,
                    shadow = palette.shadow,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteFolderCell(
    item: FavoriteDisplayItem.Folder,
    iconSize: Dp,
    cellWidth: Dp,
    cellHeight: Dp,
    showLabel: Boolean,
    notificationCount: Int,
    hasSwipeUpAction: Boolean,
    onSwipeUp: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val palette = LocalHomeOverlayPalette.current
    Column(
        modifier = Modifier
            .width(cellWidth)
            .height(cellHeight)
            .clip(RoundedCornerShape(18.dp))
            .favoriteSwipeUpGesture(
                enabled = hasSwipeUpAction,
                onSwipeUp = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwipeUp()
                },
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FolderPreview(apps = item.apps, size = iconSize, notificationCount = notificationCount)
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.folder.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    color = palette.textColor,
                    fontWeight = FontWeight.Medium,
                    shadow = palette.shadow,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Subtle translucent badge around a folder's compact mini icon grid. */
@Composable
private fun FolderPreview(
    apps: List<AppEntry>,
    size: Dp,
    notificationCount: Int = 0,
    modifier: Modifier = Modifier,
) {
    val palette = LocalHomeOverlayPalette.current
    val frosted = LocalFrostedGlassEnabled.current
    val shape = LocalIconShapeOption.current.toComposeShape()
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    if (frosted) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.56f)
                    else Color.Black.copy(alpha = 0.30f),
                )
                .border(
                    BorderStroke(1.dp, palette.textColor.copy(alpha = if (frosted) 0.30f else 0.18f)),
                    shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (apps.isEmpty()) {
                Icon(
                    imageVector = Icons.Filled.Folder,
                    contentDescription = null,
                    tint = palette.textColor,
                    modifier = Modifier.size(size * 0.5f),
                )
            } else {
                val gap = size * 0.06f
                val miniSize = size * 0.41f
                val previewApps = apps.take(4)
                Column(
                    verticalArrangement = Arrangement.spacedBy(gap),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    previewApps.chunked(2).forEach { rowApps ->
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            rowApps.forEach { app ->
                                AppIcon(
                                    app = app,
                                    size = miniSize,
                                    cornerPercent = 30,
                                    fallbackTextSize = (miniSize.value * 0.42f).sp,
                                )
                            }
                        }
                    }
                }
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
private fun FavoritesPillGrid(
    items: List<FavoriteDisplayItem>,
    metrics: FavoritesLayoutMetrics,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    notificationCounts: Map<String, Int>,
    favoriteSwipeEnabled: Boolean,
    favoriteSwipeActions: Map<String, String>,
    onSwipeUpFavorite: (FavoriteDisplayItem) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenFolder: (FavoriteDisplayItem.Folder) -> Unit,
    onLongPressApp: (FavoriteDisplayItem.App) -> Unit,
    onLongPressFolder: (FavoriteDisplayItem.Folder) -> Unit,
) {
    val textOnly = LocalTextOnlyMode.current
    LazyHorizontalGrid(
        rows = GridCells.Fixed(metrics.rows),
        state = gridState,
        modifier = Modifier
            .fillMaxWidth()
            .height(metrics.gridHeight)
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(metrics.verticalSpacing),
        horizontalArrangement = Arrangement.spacedBy(metrics.horizontalSpacing),
    ) {
        items(items = items, key = { it.itemId }) { item ->
            val hasSwipeUp = favoriteSwipeEnabled && !favoriteSwipeActions[item.itemId].isNullOrBlank()
            when (item) {
                is FavoriteDisplayItem.App -> {
                    val count = notificationCounts[item.app.packageName] ?: 0
                    FavoritePill(
                        modifier = Modifier
                            .width(metrics.cellWidth)
                            .favoriteSwipeUpGesture(enabled = hasSwipeUp) { onSwipeUpFavorite(item) },
                        label = item.app.label,
                        notificationCount = if (textOnly) count else 0,
                        onClick = { onLaunchApp(item.app) },
                        onLongClick = { onLongPressApp(item) },
                        leading = if (textOnly) null else {
                            {
                                AppIcon(
                                    app = item.app,
                                    size = 28.dp,
                                    cornerPercent = 30,
                                    fallbackTextSize = 10.sp,
                                    notificationCount = count,
                                )
                            }
                        },
                    )
                }

                is FavoriteDisplayItem.Folder -> {
                    val count = item.apps.sumOf { notificationCounts[it.packageName] ?: 0 }
                    FavoritePill(
                        modifier = Modifier
                            .width(metrics.cellWidth)
                            .favoriteSwipeUpGesture(enabled = hasSwipeUp) { onSwipeUpFavorite(item) },
                        label = item.folder.name,
                        notificationCount = count,
                        onClick = { onOpenFolder(item) },
                        onLongClick = { onLongPressFolder(item) },
                        leading = if (textOnly) null else {
                            {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(LocalIconShapeOption.current.toComposeShape())
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Folder,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoritePill(
    label: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    leading: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    notificationCount: Int = 0,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val frosted = LocalFrostedGlassEnabled.current
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (frosted) 0.72f else 0.92f),
        border = if (frosted) BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f)) else null,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (notificationCount > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                NotificationBadge(count = notificationCount)
            }
        }
    }
}
