package com.typeway.launcher.ui.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.UserSettings

/** Custom app aliases manager entry + local usage history reset. */
@Composable
fun AliasesAndHistorySettingsSection(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val customization by viewModel.customization.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showClearConfirm by remember { mutableStateOf(false) }

    val aliasesCount = remember(apps, customization) {
        apps.count { app -> customization.aliases[app.id]?.isNotEmpty() == true }
    }

    SettingsGroupCard(modifier = modifier) {
        SettingsValueRow(
            icon = Icons.AutoMirrored.Filled.Label,
            title = stringResource(R.string.settings_app_aliases_title),
            subtitle = stringResource(R.string.settings_app_aliases_summary, aliasesCount),
            onClick = viewModel::openHiddenAppsManager,
        )
        SettingsDivider(inset = 56.dp)
        SettingsValueRow(
            icon = Icons.Filled.CleaningServices,
            title = stringResource(R.string.settings_clear_history_title),
            subtitle = stringResource(R.string.settings_clear_history_summary),
            onClick = { showClearConfirm = true },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(text = stringResource(R.string.clear_history_confirm_title)) },
            text = { Text(text = stringResource(R.string.clear_history_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearUsageHistory()
                        showClearConfirm = false
                        Toast.makeText(
                            context,
                            context.getString(R.string.history_cleared),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.clear_history_confirm_button),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(text = stringResource(R.string.cancel))
                }
            },
        )
    }
}

/** Hidden apps manager entry plus inline secret phrase and biometric lock controls. */
@Composable
fun HiddenAppsSettingsSection(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val customization by viewModel.customization.collectAsStateWithLifecycle()
    val hiddenCount = remember(apps, customization) {
        apps.count { it.id in customization.hiddenKeys }
    }
    val aliasesCount = remember(apps, customization) {
        apps.count { app -> customization.aliases[app.id]?.isNotEmpty() == true }
    }

    SettingsGroupCard(modifier = modifier) {
        SettingsValueRow(
            icon = Icons.Filled.VisibilityOff,
            title = stringResource(R.string.settings_hidden_apps_manager_title),
            subtitle = stringResource(
                R.string.settings_hidden_aliases_summary,
                hiddenCount,
                aliasesCount,
            ),
            onClick = viewModel::openHiddenAppsManager,
        )
        SettingsDivider(inset = 56.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 2.dp),
        ) {
            OutlinedTextField(
                value = settings.hiddenAppsSecretPhrase,
                onValueChange = viewModel::setHiddenAppsSecretPhrase,
                label = { Text(text = stringResource(R.string.hidden_apps_secret_phrase_label)) },
                supportingText = { Text(text = stringResource(R.string.hidden_apps_secret_phrase_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SettingsDivider(inset = 56.dp)
        SettingsToggleRow(
            title = stringResource(R.string.hidden_apps_biometric_title),
            description = stringResource(R.string.hidden_apps_biometric_summary),
            checked = settings.hiddenAppsBiometricEnabled,
            onCheckedChange = viewModel::setHiddenAppsBiometricEnabled,
            leadingIcon = Icons.Filled.Lock,
        )
    }
}
