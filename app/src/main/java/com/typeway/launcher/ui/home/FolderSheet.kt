package com.typeway.launcher.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.typeway.launcher.R
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.FavoriteFolder
import com.typeway.launcher.search.SearchNormalizer
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.components.rememberTypewayHaptics
import kotlin.math.ceil

/**
 * Folder bottom sheet: quick launch in normal mode and inline edit mode for renaming the folder
 * and adding/removing apps. Reused from Home and the Favorites & Folders manager.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderSheet(
    folder: FavoriteFolder,
    folderApps: List<AppEntry>,
    allApps: List<AppEntry>,
    initialEditing: Boolean,
    onDismiss: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onRename: (String) -> Unit,
    onToggleApp: (String) -> Unit,
    onLongPressApp: ((AppEntry) -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editing by remember(folder.id) { mutableStateOf(initialEditing) }
    var nameDraft by remember(folder.id) { mutableStateOf(folder.name) }
    var searchQuery by remember(folder.id) { mutableStateOf("") }

    LaunchedEffect(folder.name, editing) {
        if (!editing) nameDraft = folder.name
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = pluralStringResource(R.plurals.folder_apps_count, folderApps.size, folderApps.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!editing) {
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = {
                            editing = true
                            searchQuery = ""
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.folder_edit_button))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!editing) {
                FolderAppsContent(
                    folderApps = folderApps,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                )
            } else {
                FolderAppsEditor(
                    folder = folder,
                    folderAppsCount = folderApps.size,
                    allApps = allApps,
                    nameDraft = nameDraft,
                    onNameDraftChange = { nameDraft = it },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    onRename = {
                        val clean = nameDraft.trim()
                        if (clean.isNotEmpty() && clean != folder.name) onRename(clean)
                    },
                    onToggleApp = onToggleApp,
                    onDone = {
                        val clean = nameDraft.trim()
                        if (clean.isNotEmpty() && clean != folder.name) onRename(clean)
                        editing = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderAppsContent(
    folderApps: List<AppEntry>,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: ((AppEntry) -> Unit)? = null,
) {
    val haptics = rememberTypewayHaptics()
    if (folderApps.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.folder_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    val columns = 4
    val cellHeight = 92.dp
    val spacing = 6.dp
    val rows = ceil(folderApps.size / columns.toFloat()).toInt().coerceAtLeast(1)
    val visibleRows = rows.coerceAtMost(4)
    val gridHeight = cellHeight * visibleRows.toFloat() + spacing * (visibleRows - 1).toFloat()

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier
            .fillMaxWidth()
            .height(gridHeight),
        verticalArrangement = Arrangement.spacedBy(spacing),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        userScrollEnabled = rows > 4,
    ) {
        items(items = folderApps, key = { it.id }) { app ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cellHeight)
                    .clip(RoundedCornerShape(18.dp))
                    .combinedClickable(
                        onClick = { onLaunchApp(app) },
                        onLongClick = if (onLongPressApp != null) {
                            {
                                haptics.longPress()
                                onLongPressApp(app)
                            }
                        } else {
                            null
                        },
                    )
                    .padding(horizontal = 2.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                AppIcon(app = app, size = 50.dp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun FolderAppsEditor(
    folder: FavoriteFolder,
    folderAppsCount: Int,
    allApps: List<AppEntry>,
    nameDraft: String,
    onNameDraftChange: (String) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onRename: () -> Unit,
    onToggleApp: (String) -> Unit,
    onDone: () -> Unit,
) {
    val normalizedQuery = remember(searchQuery) { SearchNormalizer.normalize(searchQuery) }
    val filteredApps = remember(allApps, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            allApps
        } else {
            allApps.filter { app -> SearchNormalizer.normalize(app.label).contains(normalizedQuery) }
        }
    }

    OutlinedTextField(
        value = nameDraft,
        onValueChange = onNameDraftChange,
        label = { Text(text = stringResource(R.string.folder_rename_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )

    if (nameDraft.trim().isNotEmpty() && nameDraft.trim() != folder.name) {
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd,
        ) {
            FilledTonalButton(onClick = onRename) {
                Text(text = stringResource(R.string.folder_save_name))
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text(text = stringResource(R.string.folder_search_apps_hint)) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
            )
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )

    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.folder_edit_apps_hint, folderAppsCount),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(6.dp))
    if (filteredApps.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.folder_no_matching_apps),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(items = filteredApps, key = { it.id }) { app ->
                val checked = app.id in folder.appKeys
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onToggleApp(app.id) }
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(app = app, size = 36.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleApp(app.id) },
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Button(
        onClick = onDone,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = stringResource(R.string.done))
    }
}
