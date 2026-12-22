package com.typeway.launcher.ui.settings

import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R

/** Hidden apps & aliases management entry + local usage history reset. */
@Composable
fun SearchPrivacySettingsSection(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val customization by viewModel.customization.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showClearConfirm by remember { mutableStateOf(false) }

    val hiddenCount = remember(apps, customization) {
        apps.count { it.id in customization.hiddenKeys }
    }
    val aliasesCount = remember(apps, customization) {
        apps.count { app -> customization.aliases[app.id]?.isNotEmpty() == true }
    }

    SettingsCard(modifier = modifier) {
        SettingsActionRow(
            icon = Icons.Filled.VisibilityOff,
            title = stringResource(R.string.settings_hidden_aliases_title),
            summary = stringResource(R.string.settings_hidden_aliases_summary, hiddenCount, aliasesCount),
            onClick = viewModel::openHiddenAppsManager,
        )
        SettingsDivider()
        SettingsActionRow(
            icon = Icons.Filled.CleaningServices,
            title = stringResource(R.string.settings_clear_history_title),
            summary = stringResource(R.string.settings_clear_history_summary),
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
