package com.typeway.launcher.ui.settings

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.AppEntryKind
import com.typeway.launcher.data.CustomWebShortcut
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.data.WebShortcutUrlUtils
import com.typeway.launcher.search.SearchNormalizer
import com.typeway.launcher.service.AccessibilityStatus
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.home.WebShortcutDialog
import com.typeway.launcher.usage.UsageStatsAccess

/**
 * Settings card for opt-in App Usage Time Reminders (notifications after 5m, 15m, 30m, and 60m).
 */
@Composable
fun UsageRemindersSettingsSection(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()

    var notifGranted by remember { mutableStateOf(UsageStatsAccess.hasNotificationPermission(context)) }
    var usageAccessGranted by remember { mutableStateOf(UsageStatsAccess.isUsageAccessGranted(context)) }
    var accessibilityEnabled by remember { mutableStateOf(AccessibilityStatus.isEnabled(context)) }
    var showAppMultiPicker by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notifGranted = UsageStatsAccess.hasNotificationPermission(context)
        usageAccessGranted = UsageStatsAccess.isUsageAccessGranted(context)
        accessibilityEnabled = AccessibilityStatus.isEnabled(context)
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notifGranted = granted || UsageStatsAccess.hasNotificationPermission(context)
    }

    val regularApps = remember(apps, context.packageName) {
        apps.filter { it.kind == AppEntryKind.APP && it.packageName != context.packageName }
            .distinctBy { it.packageName }
    }
    val appsByPackage = remember(regularApps) { regularApps.associateBy { it.packageName } }
    val selectedPackages = settings.usageReminderPackages
    val monitoredApps = remember(selectedPackages, appsByPackage) {
        selectedPackages.mapNotNull { pkg -> appsByPackage[pkg] }
            .sortedBy { it.label.lowercase() }
    }

    SettingsGroupCard(modifier = modifier) {
        SettingsToggleRow(
            title = stringResource(R.string.settings_usage_reminders_title),
            description = stringResource(R.string.settings_usage_reminders_summary),
            checked = settings.usageRemindersEnabled,
            onCheckedChange = { enabled ->
                viewModel.setUsageRemindersEnabled(enabled)
                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            leadingIcon = Icons.Filled.Timer,
        )

        if (settings.usageRemindersEnabled) {
            if (!notifGranted) {
                SettingsDivider()
                Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_usage_reminders_notif_needed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                UsageStatsAccess.openNotificationSettings(context)
                            }
                        },
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(text = stringResource(R.string.settings_usage_reminders_grant_notif))
                    }
                }
            }

            if (!usageAccessGranted && !accessibilityEnabled) {
                SettingsDivider()
                Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_usage_reminders_access_needed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { UsageStatsAccess.openUsageAccessSettings(context) },
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(text = stringResource(R.string.usage_reminder_open_usage_access))
                    }
                }
            }

            SettingsDivider()

            if (monitoredApps.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_usage_reminders_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 2.dp),
                )
            } else {
                monitoredApps.forEachIndexed { index, app ->
                    if (index > 0) SettingsDivider(inset = 52.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(app = app, size = 38.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.usage_reminder_intervals_short),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleUsageReminderForPackage(app.packageName) },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.widget_remove),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            SettingsDivider()
            Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 2.dp)) {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        showAppMultiPicker = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.settings_usage_reminders_add_app))
                }
            }
        }
    }

    if (showAppMultiPicker) {
        UsageReminderAppsPickerSheet(
            apps = regularApps,
            selectedPackages = selectedPackages,
            onTogglePackage = viewModel::toggleUsageReminderForPackage,
            onDismiss = { showAppMultiPicker = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UsageReminderAppsPickerSheet(
    apps: List<AppEntry>,
    selectedPackages: Set<String>,
    onTogglePackage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val normalizedQuery = remember(query) { SearchNormalizer.normalize(query) }
    val filtered = remember(apps, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            apps
        } else {
            apps.filter { app ->
                SearchNormalizer.normalize(app.label).contains(normalizedQuery) ||
                    app.packageName.lowercase().contains(normalizedQuery)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_usage_reminders_picker_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(text = stringResource(R.string.app_picker_search_hint)) },
                leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
            ) {
                items(items = filtered, key = { it.packageName }) { app ->
                    val checked = app.packageName in selectedPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onTogglePackage(app.packageName) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(app = app, size = 36.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onTogglePackage(app.packageName) },
                        )
                    }
                }
                if (filtered.isEmpty()) {
                    item(key = "__empty__") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.app_picker_no_results),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Settings card for managing Custom Browser / Web Shortcuts (plus explaining native browser
 * "Add to Home screen" support).
 */
@Composable
fun WebShortcutsSettingsCard(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val webShortcutsData by viewModel.webShortcutsData.collectAsStateWithLifecycle()
    val installedBrowsers by viewModel.installedBrowsers.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val savedToast = stringResource(R.string.pin_shortcut_added_toast)

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingShortcut by remember { mutableStateOf<CustomWebShortcut?>(null) }

    val appsById = remember(apps) { apps.associateBy { it.id } }

    SettingsGroupCard(modifier = modifier) {
        SettingsValueRow(
            icon = Icons.Filled.Language,
            title = stringResource(R.string.settings_web_shortcuts_title),
            subtitle = stringResource(R.string.settings_web_shortcuts_summary),
        )

        SettingsDivider()

        val list = webShortcutsData.webShortcuts
        if (list.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_web_shortcuts_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 2.dp),
            )
        } else {
            list.forEachIndexed { index, shortcut ->
                if (index > 0) SettingsDivider(inset = 52.dp)
                val key = WebShortcutUrlUtils.webComponentKey(shortcut.id)
                val entry = appsById[key]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (entry != null) {
                        AppIcon(app = entry, size = 38.dp)
                    } else {
                        AppIcon(bitmap = null, label = shortcut.label, size = 38.dp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = shortcut.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = WebShortcutUrlUtils.extractDisplayHost(shortcut.url),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { editingShortcut = shortcut }) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.web_shortcut_edit_action),
                        )
                    }
                    if (entry != null) {
                        IconButton(onClick = { viewModel.deleteWebShortcut(entry) }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.web_shortcut_delete_action),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }

        SettingsDivider()
        Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 2.dp)) {
            Button(
                onClick = { showCreateDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.web_shortcut_add_action))
            }
        }
    }

    if (showCreateDialog || editingShortcut != null) {
        val target = editingShortcut
        WebShortcutDialog(
            initialShortcut = target,
            installedBrowsers = installedBrowsers,
            onSave = { label, url, browserPkg, pinToFavs ->
                val ok = viewModel.saveWebShortcut(
                    existingId = target?.id,
                    rawLabel = label,
                    rawUrl = url,
                    browserPackage = browserPkg,
                    pinToFavorites = pinToFavs,
                )
                if (ok) {
                    Toast.makeText(context, savedToast, Toast.LENGTH_SHORT).show()
                    showCreateDialog = false
                    editingShortcut = null
                }
                ok
            },
            onDismiss = {
                showCreateDialog = false
                editingShortcut = null
            },
        )
    }
}
