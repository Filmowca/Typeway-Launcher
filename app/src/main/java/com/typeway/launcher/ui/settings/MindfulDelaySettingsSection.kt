package com.typeway.launcher.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.AppEntryKind
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.ui.components.AppIcon

/**
 * Settings section for Mindful Launch Delay ("Weź oddech" — B8):
 * Optional 3/5/10-second breathing pause before launching selected apps.
 */
@Composable
fun MindfulDelaySettingsSection(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    var showAppSelector by remember { mutableStateOf(false) }

    val selectableApps = remember(apps, context.packageName) {
        apps.filter { it.kind == AppEntryKind.APP && it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
    val selectedCount = settings.mindfulDelayPackages.size

    SettingsGroupCard(modifier = modifier) {
        SettingsToggleRow(
            title = stringResource(R.string.settings_mindful_delay_title),
            description = stringResource(R.string.settings_mindful_delay_summary),
            checked = settings.mindfulDelayEnabled,
            onCheckedChange = viewModel::setMindfulDelayEnabled,
            leadingIcon = Icons.Filled.SelfImprovement,
        )
        if (settings.mindfulDelayEnabled) {
            SettingsDivider()
            SettingsChoiceSetting(
                title = stringResource(R.string.settings_mindful_delay_duration_title),
                description = stringResource(R.string.settings_mindful_delay_duration_summary),
                options = UserSettings.MINDFUL_DELAY_OPTIONS,
                selected = settings.mindfulDelaySeconds,
                onSelect = viewModel::setMindfulDelaySeconds,
                columns = 3,
                label = { stringResource(R.string.mindful_delay_seconds_chip, it) },
            )
            SettingsDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (selectedCount == 0) {
                        stringResource(R.string.settings_mindful_delay_apps_none)
                    } else {
                        pluralStringResource(R.plurals.mindful_delay_apps_count, selectedCount, selectedCount)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(
                    onClick = { showAppSelector = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(text = stringResource(R.string.settings_mindful_delay_pick_apps))
                }
            }
        }
    }

    if (showAppSelector) {
        MindfulDelayAppsSheet(
            apps = selectableApps,
            selectedPackages = settings.mindfulDelayPackages,
            onTogglePackage = viewModel::toggleMindfulDelayForPackage,
            onDismiss = { showAppSelector = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MindfulDelayAppsSheet(
    apps: List<AppEntry>,
    selectedPackages: Set<String>,
    onTogglePackage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter { q in it.label.lowercase() || q in it.packageName.lowercase() }
    }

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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_mindful_delay_pick_apps),
                style = MaterialTheme.typography.titleLarge,
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(text = stringResource(R.string.search_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
            ) {
                items(items = filtered, key = { it.packageName }) { app ->
                    val checked = app.packageName in selectedPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onTogglePackage(app.packageName) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(app = app, size = 36.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onTogglePackage(app.packageName) },
                        )
                    }
                }
            }
        }
    }
}
