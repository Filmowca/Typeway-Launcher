package com.typeway.launcher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.AppEntryKind
import com.typeway.launcher.data.BrowserAppInfo
import com.typeway.launcher.data.CustomWebShortcut
import com.typeway.launcher.data.FavoriteApp
import com.typeway.launcher.data.FavoriteFolder
import com.typeway.launcher.data.FavoriteItemType
import com.typeway.launcher.data.FavoritesConfig
import com.typeway.launcher.data.WebShortcutUrlUtils
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.home.FolderSheet
import com.typeway.launcher.ui.home.TextInputDialog
import com.typeway.launcher.ui.home.WebShortcutDialog

@Composable
fun FavoritesManagerRoute(viewModel: LauncherViewModel) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val installedBrowsers by viewModel.installedBrowsers.collectAsStateWithLifecycle()
    val webShortcutsData by viewModel.webShortcutsData.collectAsStateWithLifecycle()

    FavoritesManagerScreen(
        favorites = favorites,
        apps = apps,
        installedBrowsers = installedBrowsers,
        webShortcuts = webShortcutsData.webShortcuts,
        onBack = viewModel::closeFavoritesManager,
        onMoveItem = viewModel::moveFavoriteItem,
        onRemoveItem = viewModel::removeFavoriteItem,
        onRenameFolder = viewModel::renameFolder,
        onToggleFolderApp = viewModel::toggleAppInFolder,
        onPinApp = viewModel::pinFavorite,
        onCreateFolder = { name -> viewModel.createFolder(name) },
        onSaveWebShortcut = { existingId, label, url, browserPkg, pinToFavs ->
            viewModel.saveWebShortcut(existingId, label, url, browserPkg, pinToFavs)
        },
        onLaunchApp = viewModel::launchApp,
    )
}

@Composable
fun FavoritesManagerScreen(
    favorites: FavoritesConfig,
    apps: List<AppEntry>,
    onBack: () -> Unit,
    onMoveItem: (itemId: String, delta: Int) -> Unit,
    onRemoveItem: (itemId: String) -> Unit,
    onRenameFolder: (folderId: String, name: String) -> Unit,
    onToggleFolderApp: (folderId: String, componentKey: String) -> Unit,
    onPinApp: (AppEntry) -> Unit,
    onCreateFolder: (String) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
    installedBrowsers: List<BrowserAppInfo> = emptyList(),
    webShortcuts: List<CustomWebShortcut> = emptyList(),
    onSaveWebShortcut: ((String?, String, String, String?, Boolean) -> Boolean)? = null,
) {
    BackHandler(onBack = onBack)

    val appsById = remember(apps) { apps.associateBy { it.id } }
    val webShortcutsById = remember(webShortcuts) { webShortcuts.associateBy { it.id } }
    val sortedItems = favorites.sortedItems

    var showAddApp by remember { mutableStateOf(false) }
    var showCreateFolder by remember { mutableStateOf(false) }
    var showCreateWebShortcut by remember { mutableStateOf(false) }
    var editingWebShortcut by remember { mutableStateOf<CustomWebShortcut?>(null) }
    var renameTarget by remember { mutableStateOf<FavoriteFolder?>(null) }
    var folderSheet by remember { mutableStateOf<FolderEditRequest?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = stringResource(R.string.favorites_manager_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilledTonalButton(
                onClick = { showAddApp = true },
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.favorites_manager_add_app))
            }
            OutlinedButton(
                onClick = { showCreateFolder = true },
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Filled.CreateNewFolder,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.favorites_manager_new_folder))
            }
        }

        if (onSaveWebShortcut != null) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showCreateWebShortcut = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.web_shortcut_add_action))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (sortedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.favorites_manager_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(
                    items = sortedItems,
                    key = { _, item -> item.id },
                ) { index, item ->
                    when (item.type) {
                        FavoriteItemType.APP -> {
                            val app = item.app?.let { appsById[it.componentKey] }
                            val webShortcut = item.app?.componentKey
                                ?.let(WebShortcutUrlUtils::parseWebShortcutId)
                                ?.let { webShortcutsById[it] }
                            ManagerAppCard(
                                favorite = item.app,
                                app = app,
                                canMoveUp = index > 0,
                                canMoveDown = index < sortedItems.lastIndex,
                                onMoveUp = { onMoveItem(item.id, -1) },
                                onMoveDown = { onMoveItem(item.id, 1) },
                                onEdit = if (webShortcut != null && onSaveWebShortcut != null) {
                                    { editingWebShortcut = webShortcut }
                                } else {
                                    null
                                },
                                onRemove = { onRemoveItem(item.id) },
                            )
                        }

                        FavoriteItemType.FOLDER -> {
                            val folder = item.folder
                            if (folder != null) {
                                val folderApps = remember(folder, appsById) {
                                    folder.appKeys.mapNotNull { key -> appsById[key] }.distinctBy { it.id }
                                }
                                ManagerFolderCard(
                                    folder = folder,
                                    folderApps = folderApps,
                                    canMoveUp = index > 0,
                                    canMoveDown = index < sortedItems.lastIndex,
                                    onMoveUp = { onMoveItem(item.id, -1) },
                                    onMoveDown = { onMoveItem(item.id, 1) },
                                    onEditApps = { folderSheet = FolderEditRequest(folder.id) },
                                    onRename = { renameTarget = folder },
                                    onRemove = { onRemoveItem(item.id) },
                                    onRemoveApp = { app -> onToggleFolderApp(folder.id, app.id) },
                                    onLaunchApp = onLaunchApp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddApp) {
        AppPickerSheet(
            title = stringResource(R.string.favorites_manager_add_app),
            apps = apps,
            selectedPackage = null,
            allowDefault = false,
            onSelectApp = { selectedApp ->
                showAddApp = false
                onPinApp(selectedApp)
            },
            onDismiss = { showAddApp = false },
        )
    }

    if (onSaveWebShortcut != null && (showCreateWebShortcut || editingWebShortcut != null)) {
        val target = editingWebShortcut
        WebShortcutDialog(
            initialShortcut = target,
            installedBrowsers = installedBrowsers,
            onSave = { label, url, browserPkg, pinToFavs ->
                val ok = onSaveWebShortcut(target?.id, label, url, browserPkg, pinToFavs)
                if (ok) {
                    showCreateWebShortcut = false
                    editingWebShortcut = null
                }
                ok
            },
            onDismiss = {
                showCreateWebShortcut = false
                editingWebShortcut = null
            },
        )
    }

    if (showCreateFolder) {
        TextInputDialog(
            title = stringResource(R.string.new_folder_title),
            label = stringResource(R.string.folder_name_label),
            confirmLabel = stringResource(R.string.create),
            onConfirm = { name ->
                onCreateFolder(name)
                showCreateFolder = false
            },
            onDismiss = { showCreateFolder = false },
        )
    }

    val rename = renameTarget
    if (rename != null) {
        TextInputDialog(
            title = stringResource(R.string.rename_folder_title),
            label = stringResource(R.string.folder_name_label),
            initialValue = rename.name,
            confirmLabel = stringResource(R.string.save),
            onConfirm = { name ->
                onRenameFolder(rename.id, name)
                renameTarget = null
            },
            onDismiss = { renameTarget = null },
        )
    }

    val activeFolderSheet = folderSheet
    if (activeFolderSheet != null) {
        val folder = favorites.items.firstOrNull {
            it.type == FavoriteItemType.FOLDER && it.folder?.id == activeFolderSheet.folderId
        }?.folder
        if (folder == null) {
            LaunchedEffect(activeFolderSheet.folderId) { folderSheet = null }
        } else {
            val folderApps = remember(folder, appsById) {
                folder.appKeys.mapNotNull { key -> appsById[key] }.distinctBy { it.id }
            }
            FolderSheet(
                folder = folder,
                folderApps = folderApps,
                allApps = apps,
                initialEditing = true,
                onDismiss = { folderSheet = null },
                onLaunchApp = { app ->
                    folderSheet = null
                    onLaunchApp(app)
                },
                onRename = { name -> onRenameFolder(folder.id, name) },
                onToggleApp = { componentKey -> onToggleFolderApp(folder.id, componentKey) },
            )
        }
    }
}

private data class FolderEditRequest(val folderId: String)

@Composable
private fun ManagerAppCard(
    favorite: FavoriteApp?,
    app: AppEntry?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    onEdit: (() -> Unit)? = null,
) {
    val label = app?.label ?: favorite?.packageName?.takeIf { it.isNotBlank() }
        ?: favorite?.className ?: stringResource(R.string.favorite_missing_app)
    val subtitle = when (app?.kind) {
        AppEntryKind.WEB_SHORTCUT -> app.webUrl?.let(WebShortcutUrlUtils::extractDisplayHost)
            ?.takeIf { it.isNotEmpty() }
            ?: stringResource(R.string.favorite_kind_web_shortcut)
        AppEntryKind.PINNED_SHORTCUT -> stringResource(R.string.favorite_kind_pinned_shortcut)
        else -> stringResource(R.string.favorite_kind_app)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (app != null) {
                AppIcon(app = app, size = 42.dp)
            } else {
                MissingAppIcon()
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = stringResource(R.string.web_shortcut_edit_action),
                    )
                }
            }
            IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Filled.ArrowUpward,
                    contentDescription = stringResource(R.string.action_move_up),
                )
            }
            IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Filled.ArrowDownward,
                    contentDescription = stringResource(R.string.action_move_down),
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.action_remove_from_favorites),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun ManagerFolderCard(
    folder: FavoriteFolder,
    folderApps: List<AppEntry>,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEditApps: () -> Unit,
    onRename: () -> Unit,
    onRemove: () -> Unit,
    onRemoveApp: (AppEntry) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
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
                        style = MaterialTheme.typography.titleMedium,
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
                IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Filled.ArrowUpward,
                        contentDescription = stringResource(R.string.action_move_up),
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Filled.ArrowDownward,
                        contentDescription = stringResource(R.string.action_move_down),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (folderApps.isEmpty()) {
                Text(
                    text = stringResource(R.string.folder_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
                )
            } else {
                folderApps.forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(app = app, size = 30.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        IconButton(
                            onClick = { onLaunchApp(app) },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = stringResource(R.string.folder_launch_app, app.label),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = { onRemoveApp(app) },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_remove_from_folder),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(onClick = onEditApps) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.action_edit_folder_apps))
                }
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(onClick = onRename) {
                    Icon(
                        imageVector = Icons.Filled.DriveFileRenameOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.action_rename_folder))
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.action_remove_from_favorites),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun MissingAppIcon() {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(percent = 26))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
