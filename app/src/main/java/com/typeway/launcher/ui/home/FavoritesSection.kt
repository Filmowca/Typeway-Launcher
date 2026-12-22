package com.typeway.launcher.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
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
 * Idle thumb zone: compact Favorites & Folders anchored directly above the search bar.
 * Shows at most two rows and scrolls vertically when more items exist.
 */
@Composable
fun FavoritesIdleZone(
    items: List<FavoriteDisplayItem>,
    displayMode: FavoritesDisplayMode,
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
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.idle_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.favorites_empty_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FavoritesIconGrid(
    items: List<FavoriteDisplayItem>,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenFolder: (FavoriteDisplayItem.Folder) -> Unit,
    onLongPressApp: (FavoriteDisplayItem.App) -> Unit,
    onLongPressFolder: (FavoriteDisplayItem.Folder) -> Unit,
) {
    val columns = 4
    val cellHeight = 92.dp
    val spacing = 6.dp
    val rows = ceil(items.size / columns.toFloat()).toInt().coerceAtLeast(1)
    val visibleRows = rows.coerceAtMost(2)
    val gridHeight = cellHeight * visibleRows.toFloat() + spacing * (visibleRows - 1).toFloat()

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier
            .fillMaxWidth()
            .height(gridHeight),
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        userScrollEnabled = rows > 2,
    ) {
        items(items = items, key = { it.itemId }) { item ->
            when (item) {
                is FavoriteDisplayItem.App -> FavoriteAppCell(
                    item = item,
                    onClick = { onLaunchApp(item.app) },
                    onLongClick = { onLongPressApp(item) },
                )

                is FavoriteDisplayItem.Folder -> FavoriteFolderCell(
                    item = item,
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
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AppIcon(app = item.app, size = 52.dp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.app.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteFolderCell(
    item: FavoriteDisplayItem.Folder,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FolderPreview(apps = item.apps, size = 52.dp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.folder.name,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FolderPreview(apps: List<AppEntry>, size: Dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(percent = 26)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (apps.isEmpty()) {
            Icon(
                imageVector = Icons.Filled.Folder,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                bitmap = app.icon,
                                label = app.label,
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
                            bitmap = item.app.icon,
                            label = item.app.label,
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
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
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
