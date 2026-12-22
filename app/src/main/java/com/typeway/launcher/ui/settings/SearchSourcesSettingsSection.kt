package com.typeway.launcher.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.search.FilesSearchMode

private fun hasReadContactsPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
        PackageManager.PERMISSION_GRANTED

private fun hasLegacyStoragePermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
        PackageManager.PERMISSION_GRANTED

private fun folderDisplayName(uriString: String): String {
    val decoded = runCatching { Uri.decode(uriString) }.getOrDefault(uriString)
    val treeSegment = decoded.substringAfterLast("/tree/", decoded).trimEnd('/')
    val colonIndex = treeSegment.indexOf(':')
    val path = if (colonIndex >= 0) treeSegment.substring(colonIndex + 1) else treeSegment
    return path.trim('/').ifBlank { treeSegment.ifBlank { uriString } }
}

/**
 * Opt-in Search Contacts and local files sources. Runtime permissions/settings are only requested
 * from explicit user actions here — never on startup.
 */
@Composable
fun SearchSourcesSettingsSection(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val filesIndexing by viewModel.filesIndexing.collectAsStateWithLifecycle()
    val files by viewModel.files.collectAsStateWithLifecycle()

    var contactsPermission by remember { mutableStateOf(viewModel.hasContactsPermission()) }
    var contactsDenied by remember { mutableStateOf(false) }
    var filesAccessGranted by remember { mutableStateOf(viewModel.hasAllFilesAccess()) }
    var legacyStorageDenied by remember { mutableStateOf(false) }
    val requiresLegacyStorage = Build.VERSION.SDK_INT < Build.VERSION_CODES.R

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        contactsPermission = granted
        if (granted) {
            contactsDenied = false
            viewModel.setContactsSearchEnabled(true)
        } else {
            contactsDenied = true
        }
    }

    val legacyStorageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        filesAccessGranted = granted
        if (granted) {
            legacyStorageDenied = false
            viewModel.refreshFilesNow()
        } else {
            legacyStorageDenied = true
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) viewModel.addFileFolder(uri)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        contactsPermission = viewModel.hasContactsPermission()
        filesAccessGranted = viewModel.hasAllFilesAccess()
        if (filesAccessGranted) legacyStorageDenied = false
    }

    fun requestEnableContacts() {
        if (viewModel.hasContactsPermission()) {
            contactsPermission = true
            contactsDenied = false
            viewModel.setContactsSearchEnabled(true)
        } else {
            // Strictly opt-in: requested only when the user turns Search Contacts on.
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    fun openAllFilesAccessSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val appIntent = Intent(
                AndroidSettings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            )
            if (runCatching { context.startActivity(appIntent) }.isFailure) {
                runCatching {
                    context.startActivity(Intent(AndroidSettings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                }
            }
        }
    }

    fun selectFilesMode(mode: FilesSearchMode) {
        viewModel.setFilesSearchMode(mode)
        if (mode == FilesSearchMode.ALL_FILES) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (!viewModel.hasAllFilesAccess()) openAllFilesAccessSettings()
            } else if (!hasLegacyStoragePermission(context)) {
                legacyStorageLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
    }

    val mode = settings.filesSearchMode
    val folders = settings.filesFolderUris.sorted()
    val canIndexFiles = (mode == FilesSearchMode.SELECTED_FOLDERS && folders.isNotEmpty()) ||
        (mode == FilesSearchMode.ALL_FILES && filesAccessGranted)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SettingsCard {
            SettingsToggleRow(
                title = stringResource(R.string.settings_contacts_search_title),
                description = stringResource(R.string.settings_contacts_search_summary),
                checked = settings.contactsSearchEnabled && contactsPermission,
                onCheckedChange = { checked ->
                    if (checked) {
                        requestEnableContacts()
                    } else {
                        contactsDenied = false
                        viewModel.setContactsSearchEnabled(false)
                    }
                },
            )
            if (contactsDenied || (settings.contactsSearchEnabled && !contactsPermission)) {
                SettingsDivider()
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = stringResource(R.string.contacts_permission_denied),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) }) {
                        Text(text = stringResource(R.string.contacts_grant_permission))
                    }
                }
            }
        }

        SettingsCard {
            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.files_search_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.files_search_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            SettingsRadioRow(
                title = stringResource(R.string.files_mode_off_title),
                description = stringResource(R.string.files_mode_off_summary),
                selected = mode == FilesSearchMode.OFF,
                onClick = { selectFilesMode(FilesSearchMode.OFF) },
            )
            SettingsRadioRow(
                title = stringResource(R.string.files_mode_folders_title),
                description = stringResource(R.string.files_mode_folders_summary),
                selected = mode == FilesSearchMode.SELECTED_FOLDERS,
                onClick = { selectFilesMode(FilesSearchMode.SELECTED_FOLDERS) },
            )
            SettingsRadioRow(
                title = stringResource(R.string.files_mode_all_title),
                description = stringResource(R.string.files_mode_all_summary),
                selected = mode == FilesSearchMode.ALL_FILES,
                onClick = { selectFilesMode(FilesSearchMode.ALL_FILES) },
            )

            if (mode != FilesSearchMode.OFF) {
                SettingsDivider()
                Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                    Text(
                        text = stringResource(R.string.files_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.size(8.dp))

                    when (mode) {
                        FilesSearchMode.SELECTED_FOLDERS -> {
                            if (folders.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.files_no_folders_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                folders.forEach { uriString ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.FolderOpen,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = folderDisplayName(uriString),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { viewModel.removeFileFolder(uriString) },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = stringResource(R.string.files_folder_remove),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.size(8.dp))
                            FilledTonalButton(onClick = { folderPickerLauncher.launch(null) }) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.files_add_folder))
                            }
                        }

                        FilesSearchMode.ALL_FILES -> {
                            if (filesAccessGranted) {
                                Text(
                                    text = stringResource(R.string.files_all_access_granted),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else if (requiresLegacyStorage) {
                                Text(
                                    text = stringResource(
                                        if (legacyStorageDenied) {
                                            R.string.files_legacy_permission_denied
                                        } else {
                                            R.string.files_legacy_access_needed
                                        },
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (legacyStorageDenied) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                FilledTonalButton(
                                    onClick = {
                                        legacyStorageLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Security,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = stringResource(R.string.files_grant_legacy_permission))
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.files_all_access_needed),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                FilledTonalButton(onClick = { openAllFilesAccessSettings() }) {
                                    Icon(
                                        imageVector = Icons.Filled.Security,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = stringResource(R.string.files_grant_all_access))
                                }
                            }
                        }

                        FilesSearchMode.OFF -> Unit
                    }

                    Spacer(modifier = Modifier.size(8.dp))
                    when {
                        filesIndexing -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.files_indexing),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        files.isNotEmpty() -> {
                            Text(
                                text = stringResource(R.string.files_indexed_count, files.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        canIndexFiles -> {
                            Text(
                                text = stringResource(R.string.files_none_indexed),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
