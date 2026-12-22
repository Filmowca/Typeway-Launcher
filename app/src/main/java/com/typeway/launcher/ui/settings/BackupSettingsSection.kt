package com.typeway.launcher.ui.settings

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.backup.BACKUP_MIME_TYPE
import com.typeway.launcher.backup.BackupError
import com.typeway.launcher.backup.BackupManager
import com.typeway.launcher.backup.BackupUiState

private fun backupErrorRes(error: BackupError): Int = when (error) {
    BackupError.INVALID -> R.string.backup_error_invalid
    BackupError.UNSUPPORTED_VERSION -> R.string.backup_error_version
    BackupError.READ -> R.string.backup_error_read
    BackupError.WRITE -> R.string.backup_error_write
}

/** SAF-based versioned JSON backup export/import with optional usage statistics. */
@Composable
fun BackupSettingsSection(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()
    var includeUsage by remember { mutableStateOf(false) }
    var pendingIncludeUsage by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri, pendingIncludeUsage)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importBackup(uri, pendingIncludeUsage)
        }
    }

    val isWorking = backupState == BackupUiState.Working

    SettingsCard(modifier = modifier) {
        SettingsToggleRow(
            title = stringResource(R.string.backup_include_usage_title),
            description = stringResource(R.string.backup_include_usage_summary),
            checked = includeUsage,
            onCheckedChange = { includeUsage = it },
        )
        SettingsDivider()
        Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        pendingIncludeUsage = includeUsage
                        exportLauncher.launch(BackupManager.defaultFileName())
                    },
                    enabled = !isWorking,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(
                        imageVector = Icons.Filled.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.backup_export_button))
                }
                OutlinedButton(
                    onClick = {
                        pendingIncludeUsage = includeUsage
                        importLauncher.launch(arrayOf(BACKUP_MIME_TYPE, "*/*"))
                    },
                    enabled = !isWorking,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SettingsBackupRestore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.backup_import_button))
                }
            }

            Spacer(modifier = Modifier.size(10.dp))

            when (val state = backupState) {
                BackupUiState.Idle -> {
                    Text(
                        text = stringResource(R.string.backup_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                BackupUiState.Working -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.backup_working),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                BackupUiState.Exported -> {
                    Text(
                        text = stringResource(R.string.backup_exported),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                BackupUiState.Imported -> {
                    Text(
                        text = stringResource(R.string.backup_imported),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                is BackupUiState.Error -> {
                    Text(
                        text = stringResource(backupErrorRes(state.error)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
