package com.typeway.launcher.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeway.launcher.R
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.FavoriteFolder
import com.typeway.launcher.data.FavoritesDisplayMode
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.components.LocalHapticsEnabled
import com.typeway.launcher.ui.theme.LocalHomeOverlayPalette
import kotlin.math.ceil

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
 * Idle thumb zone: frameless Favorites & Folders floating directly over the wallpaper above the
 * search bar. Only folders use a subtle translucent badge around their mini icon grid.
 * At most two rows are visible; extra items scroll vertically.
 */
@Composable
fun FavoritesIdleZone(
    items: List<FavoriteDisplayItem>,
    displayMode: FavoritesDisplayMode,
    iconSize: Dp,
    columns: Int,
    showLabels: Boolean,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenFolder: (FavoriteDisplayItem.Folder) -> Unit,
    onLongPressApp: (FavoriteDisplayItem.App) -> Unit,
    onLongPressFolder: (FavoriteDisplayItem.Folder) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp)
            .padding(bottom = 4.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (items.isEmpty()) {
            EmptyFavoritesHint(modifier = Modifier.align(Alignment.Center))
        } else {
            when (displayMode) {
                FavoritesDisplayMode.ICONS_WITH_LABELS -> FavoritesIconGrid(
                    items = items,
                    iconSize = iconSize,
                    columns = columns.coerceIn(4, 6),
                    showLabels = showLabels,
                    onLaunchApp = onLaunchApp,
                    onOpenFolder = onOpenFolder,
                    onLongPressApp = onLongPressApp,
                    onLongPressFolder = onLongPressFolder,
                )

                FavoritesDisplayMode.COMPACT_PILLS -> FavoritesPillGrid(
                    items = items,
                    onLaunchApp = onLaunchApp,
                    onOpenFolder = onOpenFolder,
                    onLongPressApp = onLongPressApp,
                    onLongPressFolder = onLongPressFolder,
                )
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
private fun FavoritesIconGrid(
    items: List<FavoriteDisplayItem>,
    iconSize: Dp,
    columns: Int,
    showLabels: Boolean,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenFolder: (FavoriteDisplayItem.Folder) -> Unit,
    onLongPressApp: (FavoriteDisplayItem.App) -> Unit,
    onLongPressFolder: (FavoriteDisplayItem.Folder) -> Unit,
) {
    val spacing = 4.dp
    val cellHeight = if (showLabels) iconSize + 38.dp else iconSize + 16.dp
    val rows = ceil(items.size / columns.toFloat()).toInt().coerceAtLeast(1)
    val visibleRows = rows.coerceAtMost(2)
    val gridHeight = cellHeight * visibleRows.toFloat() + spacing * (visibleRows - 1).toFloat()

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier
            .fillMaxWidth()
            .height(gridHeight),
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        userScrollEnabled = rows > 2,
    ) {
        items(items = items, key = { it.itemId }) { item ->
            when (item) {
                is FavoriteDisplayItem.App -> FavoriteAppCell(
                    item = item,
                    iconSize = iconSize,
                    showLabel = showLabels,
                    cellHeight = cellHeight,
                    onClick = { onLaunchApp(item.app) },
                    onLongClick = { onLongPressApp(item) },
                )

                is FavoriteDisplayItem.Folder -> FavoriteFolderCell(
                    item = item,
                    iconSize = iconSize,
                    showLabel = showLabels,
                    cellHeight = cellHeight,
                    onClick = { onOpenFolder(item) },
                    onLongClick = { onLongPressFolder(item) },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteAppCell(
    item: FavoriteDisplayItem.App,
    iconSize: Dp,
    showLabel: Boolean,
    cellHeight: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val palette = LocalHomeOverlayPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(cellHeight)
            .clip(RoundedCornerShape(18.dp))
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
        AppIcon(app = item.app, size = iconSize)
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.app.label,
                style = MaterialTheme.typography.labelSmall.copy(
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
    showLabel: Boolean,
    cellHeight: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val palette = LocalHomeOverlayPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(cellHeight)
            .clip(RoundedCornerShape(18.dp))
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
        FolderPreview(apps = item.apps, size = iconSize)
        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.folder.name,
                style = MaterialTheme.typography.labelSmall.copy(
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
private fun FolderPreview(apps: List<AppEntry>, size: Dp, modifier: Modifier = Modifier) {
    val palette = LocalHomeOverlayPalette.current
    val shape = RoundedCornerShape(percent = 28)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.30f))
            .border(BorderStroke(1.dp, palette.textColor.copy(alpha = 0.18f)), shape),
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
}

@Composable
private fun FavoritesPillGrid(
    items: List<FavoriteDisplayItem>,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenFolder: (FavoriteDisplayItem.Folder) -> Unit,
    onLongPressApp: (FavoriteDisplayItem.App) -> Unit,
    onLongPressFolder: (FavoriteDisplayItem.Folder) -> Unit,
) {
    val columns = 2
    val cellHeight = 48.dp
    val spacing = 8.dp
    val rows = ceil(items.size / columns.toFloat()).toInt().coerceAtLeast(1)
    val visibleRows = rows.coerceAtMost(2)
    val gridHeight = cellHeight * visibleRows.toFloat() + spacing * (visibleRows - 1).toFloat()

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier
            .fillMaxWidth()
            .height(gridHeight),
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        userScrollEnabled = rows > 2,
    ) {
        items(items = items, key = { it.itemId }) { item ->
            when (item) {
                is FavoriteDisplayItem.App -> FavoritePill(
                    label = item.app.label,
                    onClick = { onLaunchApp(item.app) },
                    onLongClick = { onLongPressApp(item) },
                    leading = {
                        AppIcon(
                            app = item.app,
                            size = 28.dp,
                            cornerPercent = 30,
                            fallbackTextSize = 10.sp,
                        )
                    },
                )

                is FavoriteDisplayItem.Folder -> FavoritePill(
                    label = item.folder.name,
                    onClick = { onOpenFolder(item) },
                    onLongClick = { onLongPressFolder(item) },
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(percent = 30))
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
                    },
                )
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
    leading: @Composable () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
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
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
