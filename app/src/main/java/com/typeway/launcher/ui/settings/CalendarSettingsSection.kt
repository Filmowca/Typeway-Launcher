package com.typeway.launcher.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.calendar.LocalCalendarInfo
import com.typeway.launcher.data.UserSettings

@Composable
fun CalendarSettingsSection(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val availableCalendars by viewModel.availableCalendars.collectAsStateWithLifecycle()
    val permissionGranted by viewModel.calendarPermissionGranted.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()

    var showCalendarPicker by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            permissionDenied = false
            viewModel.enableCalendarFromSettings()
        } else {
            permissionDenied = true
        }
    }

    fun requestEnable() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            permissionDenied = false
            viewModel.enableCalendarFromSettings()
        } else {
            // Runtime permission is requested ONLY here, when the user turns the feature on.
            permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    val calendarActive = settings.calendarEnabled && permissionGranted
    val selectedCalendars = settings.selectedCalendarIds
    val selectedAppLabel = settings.calendarAppPackage
        ?.let { pkg -> apps.firstOrNull { it.packageName == pkg }?.label ?: pkg }
        ?: stringResource(R.string.app_target_default)

    LaunchedEffect(calendarActive) {
        if (calendarActive) viewModel.refreshCalendars()
    }

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsCard {
            SettingsToggleRow(
                title = stringResource(R.string.calendar_enable_title),
                description = stringResource(R.string.calendar_enable_summary),
                checked = calendarActive,
                onCheckedChange = { checked ->
                    if (checked) {
                        requestEnable()
                    } else {
                        permissionDenied = false
                        viewModel.disableCalendarFromSettings()
                    }
                },
            )

            if (permissionDenied || (settings.calendarEnabled && !permissionGranted)) {
                SettingsDivider()
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = stringResource(R.string.calendar_permission_denied),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = { permissionLauncher.launch(Manifest.permission.READ_CALENDAR) }) {
                        Text(text = stringResource(R.string.calendar_grant_permission))
                    }
                }
            }

            if (calendarActive) {
                SettingsDivider()
                val calendarsSummary = when {
                    availableCalendars.isEmpty() -> stringResource(R.string.calendar_loading)
                    else -> stringResource(
                        R.string.calendar_selected_count,
                        selectedCalendars.count { id -> availableCalendars.any { it.id == id } },
                        availableCalendars.size,
                    )
                }
                SettingsActionRow(
                    icon = Icons.Filled.CalendarMonth,
                    title = stringResource(R.string.calendar_select_title),
                    summary = calendarsSummary,
                    onClick = {
                        viewModel.refreshCalendars()
                        showCalendarPicker = true
                    },
                )
                SettingsDivider()
                SettingsActionRow(
                    icon = Icons.Filled.EditCalendar,
                    title = stringResource(R.string.calendar_app_title),
                    summary = selectedAppLabel,
                    onClick = { showAppPicker = true },
                )
            }
        }
    }

    if (showCalendarPicker) {
        CalendarSelectionDialog(
            calendars = availableCalendars,
            selectedIds = selectedCalendars,
            onToggle = { id, selected -> viewModel.setCalendarSelected(id, selected) },
            onSelectAll = { viewModel.setAllCalendarsSelected(true) },
            onClearAll = { viewModel.setAllCalendarsSelected(false) },
            onDismiss = { showCalendarPicker = false },
        )
    }

    if (showAppPicker) {
        AppPickerSheet(
            title = stringResource(R.string.calendar_app_picker_title),
            apps = apps,
            selectedPackage = settings.calendarAppPackage,
            allowDefault = true,
            defaultTitle = stringResource(R.string.app_target_default),
            defaultSubtitle = stringResource(R.string.calendar_app_default_summary),
            defaultIcon = Icons.Filled.CalendarMonth,
            onSelectPackage = { packageName ->
                viewModel.setCalendarAppPackage(packageName)
                showAppPicker = false
            },
            onDismiss = { showAppPicker = false },
        )
    }
}

@Composable
private fun CalendarSelectionDialog(
    calendars: List<LocalCalendarInfo>,
    selectedIds: Set<Long>,
    onToggle: (Long, Boolean) -> Unit,
    onSelectAll: () -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.calendar_select_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onSelectAll) {
                        Text(text = stringResource(R.string.calendar_select_all))
                    }
                    TextButton(onClick = onClearAll) {
                        Text(text = stringResource(R.string.calendar_clear_all))
                    }
                }
                if (calendars.isEmpty()) {
                    Text(
                        text = stringResource(R.string.calendar_none_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    calendars.forEach { calendar ->
                        val checked = calendar.id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggle(calendar.id, !checked) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggle(calendar.id, it) },
                            )
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        calendar.color?.takeIf { it != 0 }?.let { Color(it) }
                                            ?: MaterialTheme.colorScheme.primary,
                                    ),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = calendar.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (calendar.accountName.isNotBlank()) {
                                    Text(
                                        text = calendar.accountName,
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
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.done),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    )
}
