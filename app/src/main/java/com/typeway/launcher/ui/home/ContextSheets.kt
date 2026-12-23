package com.typeway.launcher.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeway.launcher.R
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.AppShortcut
import com.typeway.launcher.data.FavoriteFolder
import com.typeway.launcher.data.FavoritesConfig
import com.typeway.launcher.data.FavoritesOps
import com.typeway.launcher.ui.components.AppIcon

@Composable
private fun SheetHeader(
    title: String,
    subtitle: String?,
    leading: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) tint else tint.copy(alpha = 0.38f),
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) tint else tint.copy(alpha = 0.38f),
            )
        }
    }
}

/** Up to four native App Shortcuts shown at the top of app long-press sheets. */
@Composable
private fun ShortcutsSection(
    shortcuts: List<AppShortcut>,
    loading: Boolean,
    onShortcutClick: (AppShortcut) -> Unit,
) {
    when {
        loading -> {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.shortcuts_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
        }

        shortcuts.isNotEmpty() -> {
            Text(
                text = stringResource(R.string.shortcuts_section_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
            shortcuts.forEach { shortcut ->
                ShortcutActionRow(
                    shortcut = shortcut,
                    onClick = { onShortcutClick(shortcut) },
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
        }

        else -> HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        )
    }
}

@Composable
private fun ShortcutActionRow(
    shortcut: AppShortcut,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(
                bitmap = shortcut.icon,
                label = shortcut.shortLabel,
                size = 28.dp,
                cornerPercent = 30,
                fallbackTextSize = 11.sp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shortcut.shortLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!shortcut.longLabel.isNullOrBlank()) {
                    Text(
                        text = shortcut.longLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Long-press menu for an app from search results (shortcuts, favorites, folders, aliases, hide). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenuSheet(
    app: AppEntry,
    isFavorite: Boolean,
    shortcuts: List<AppShortcut>,
    shortcutsLoading: Boolean,
    onShortcutClick: (AppShortcut) -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToFolder: () -> Unit,
    onEditAliases: () -> Unit,
    onHideApp: () -> Unit,
    onAppInfo: () -> Unit,
    onDismiss: () -> Unit,
    onUninstall: (() -> Unit)? = null,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetHeader(
                title = app.label,
                subtitle = app.packageName,
                leading = { AppIcon(app = app, size = 48.dp) },
            )
            ShortcutsSection(
                shortcuts = shortcuts,
                loading = shortcutsLoading,
                onShortcutClick = onShortcutClick,
            )
            SheetActionRow(
                icon = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                label = stringResource(
                    if (isFavorite) R.string.action_remove_from_favorites else R.string.action_pin_to_favorites,
                ),
                onClick = onToggleFavorite,
                tint = MaterialTheme.colorScheme.primary,
            )
            SheetActionRow(
                icon = Icons.Filled.CreateNewFolder,
                label = stringResource(R.string.action_add_to_folder),
                onClick = onAddToFolder,
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Filled.Label,
                label = stringResource(R.string.action_edit_aliases),
                onClick = onEditAliases,
            )
            SheetActionRow(
                icon = Icons.Filled.VisibilityOff,
                label = stringResource(R.string.action_hide_app),
                onClick = onHideApp,
            )
            SheetActionRow(
                icon = Icons.Filled.Info,
                label = stringResource(R.string.action_app_info),
                onClick = onAppInfo,
            )
            if (onUninstall != null) {
                SheetActionRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = stringResource(R.string.action_uninstall),
                    onClick = onUninstall,
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** Long-press menu for a pinned Favorite App or Folder on the Home screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoriteItemActionsSheet(
    title: String,
    subtitle: String?,
    leading: @Composable () -> Unit,
    isFolder: Boolean,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onRenameFolder: (() -> Unit)?,
    onEditFolderApps: (() -> Unit)?,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    shortcuts: List<AppShortcut> = emptyList(),
    shortcutsLoading: Boolean = false,
    onShortcutClick: (AppShortcut) -> Unit = {},
    onAddToFolder: (() -> Unit)? = null,
    onEditAliases: (() -> Unit)? = null,
    onHideApp: (() -> Unit)? = null,
    onAppInfo: (() -> Unit)? = null,
    onUninstall: (() -> Unit)? = null,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetHeader(title = title, subtitle = subtitle, leading = leading)
            if (!isFolder) {
                ShortcutsSection(
                    shortcuts = shortcuts,
                    loading = shortcutsLoading,
                    onShortcutClick = onShortcutClick,
                )
            } else {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
            }
            SheetActionRow(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                label = stringResource(R.string.action_move_left),
                onClick = onMoveLeft,
                enabled = canMoveLeft,
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                label = stringResource(R.string.action_move_right),
                onClick = onMoveRight,
                enabled = canMoveRight,
            )
            if (isFolder && onRenameFolder != null) {
                SheetActionRow(
                    icon = Icons.Filled.DriveFileRenameOutline,
                    label = stringResource(R.string.action_rename_folder),
                    onClick = onRenameFolder,
                )
            }
            if (isFolder && onEditFolderApps != null) {
                SheetActionRow(
                    icon = Icons.Filled.Edit,
                    label = stringResource(R.string.action_edit_folder_apps),
                    onClick = onEditFolderApps,
                )
            }
            if (!isFolder) {
                if (onAddToFolder != null) {
                    SheetActionRow(
                        icon = Icons.Filled.CreateNewFolder,
                        label = stringResource(R.string.action_add_to_folder),
                        onClick = onAddToFolder,
                    )
                }
                if (onEditAliases != null) {
                    SheetActionRow(
                        icon = Icons.AutoMirrored.Filled.Label,
                        label = stringResource(R.string.action_edit_aliases),
                        onClick = onEditAliases,
                    )
                }
                if (onHideApp != null) {
                    SheetActionRow(
                        icon = Icons.Filled.VisibilityOff,
                        label = stringResource(R.string.action_hide_app),
                        onClick = onHideApp,
                    )
                }
                if (onAppInfo != null) {
                    SheetActionRow(
                        icon = Icons.Filled.Info,
                        label = stringResource(R.string.action_app_info),
                        onClick = onAppInfo,
                    )
                }
                if (onUninstall != null) {
                    SheetActionRow(
                        icon = Icons.Filled.DeleteOutline,
                        label = stringResource(R.string.action_uninstall),
                        onClick = onUninstall,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            SheetActionRow(
                icon = Icons.Filled.DeleteOutline,
                label = stringResource(R.string.action_remove_from_favorites),
                onClick = onRemove,
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/**
 * "Add to Folder..." dialog: toggles membership in existing folders and lets the user create a
 * new folder inline with this app already included.
 */
@Composable
fun AddToFolderDialog(
    app: AppEntry,
    favorites: FavoritesConfig,
    onToggleFolder: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newFolderName by remember { mutableStateOf("") }
    val folders = FavoritesOps.folders(favorites)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.add_to_folder_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(app = app, size = 34.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (folders.isEmpty()) {
                    Text(
                        text = stringResource(R.string.folder_no_folders_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                } else {
                    folders.forEach { folder ->
                        val contains = app.id in folder.appKeys
                        Surface(
                            onClick = { onToggleFolder(folder.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (contains) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                Color.Transparent
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Folder,
                                    contentDescription = null,
                                    tint = if (contains) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (contains) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = if (contains) Icons.Filled.Check else Icons.Filled.Add,
                                    contentDescription = stringResource(
                                        if (contains) R.string.cd_remove_from_folder else R.string.cd_add_to_folder,
                                    ),
                                    tint = if (contains) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text(text = stringResource(R.string.folder_new_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val clean = newFolderName.trim()
                        if (clean.isNotEmpty()) {
                            onCreateFolder(clean)
                            newFolderName = ""
                        }
                    },
                    enabled = newFolderName.trim().isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CreateNewFolder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.folder_create_and_add))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.done))
            }
        },
    )
}

/** Simple single-line text input dialog used for creating/renaming folders. */
@Composable
fun TextInputDialog(
    title: String,
    label: String,
    initialValue: String = "",
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember { mutableStateOf(initialValue) }
    val clean = value.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(text = label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (clean.isNotEmpty()) onConfirm(clean) },
                enabled = clean.isNotEmpty(),
            ) {
                Text(
                    text = confirmLabel,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}

/** Dialog for editing comma-separated custom aliases/tags for an app. */
@Composable
fun EditAliasesDialog(
    app: AppEntry,
    initialAliases: List<String>,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember(app.id) { mutableStateOf(initialAliases.joinToString(", ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.edit_aliases_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(app = app, size = 32.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(text = stringResource(R.string.edit_aliases_label)) },
                    supportingText = { Text(text = stringResource(R.string.edit_aliases_hint)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(value) }) {
                Text(
                    text = stringResource(R.string.save),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}

/** Bottom sheet used from the Favorites & Folders manager for quick folder management. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderActionsSheet(
    folder: FavoriteFolder,
    onRename: () -> Unit,
    onEditApps: () -> Unit,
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetHeader(
                title = folder.name,
                subtitle = stringResource(R.string.folder_actions_subtitle, folder.appKeys.size),
                leading = {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                },
            )
            SheetActionRow(
                icon = Icons.Filled.DriveFileRenameOutline,
                label = stringResource(R.string.action_rename_folder),
                onClick = onRename,
            )
            SheetActionRow(
                icon = Icons.Filled.Edit,
                label = stringResource(R.string.action_edit_folder_apps),
                onClick = onEditApps,
            )
            SheetActionRow(
                icon = Icons.Filled.DeleteOutline,
                label = stringResource(R.string.action_remove_from_favorites),
                onClick = onRemove,
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}
