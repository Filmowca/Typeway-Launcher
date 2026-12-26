package com.typeway.launcher.ui.settings

import android.Manifest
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.search.SearchBangParser

/**
 * Settings section for Universal Search power-user features (A1–A6):
 * App Shortcuts, Search Bangs (+ custom bangs), Calendar Event Search, Opt-in Currency Converter,
 * Direct Phone/Timer/Alarm commands, and Local Quick Notes (`+ <note>`).
 */
@Composable
fun SearchPowerSettingsSection(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val customBangs by viewModel.customSearchBangs.collectAsStateWithLifecycle()
    val quickNotes by viewModel.quickNotes.collectAsStateWithLifecycle()
    val currencyRates by viewModel.currencyRates.collectAsStateWithLifecycle()
    val calendarGranted by viewModel.calendarPermissionGranted.collectAsStateWithLifecycle()
    var showAddBangDialog by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onAppResume()
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.setSearchCalendarEventsEnabled(true)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SettingsGroupCard {
            SettingsToggleRow(
                title = stringResource(R.string.settings_search_shortcuts_title),
                description = stringResource(R.string.settings_search_shortcuts_summary),
                checked = settings.searchAppShortcutsEnabled,
                onCheckedChange = viewModel::setSearchAppShortcutsEnabled,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = stringResource(R.string.settings_search_calendar_title),
                description = stringResource(R.string.settings_search_calendar_summary),
                checked = settings.searchCalendarEventsEnabled && calendarGranted,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        viewModel.setSearchCalendarEventsEnabled(false)
                    } else if (calendarGranted) {
                        viewModel.setSearchCalendarEventsEnabled(true)
                    } else {
                        calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                    }
                },
            )
            SettingsDivider()
            SettingsToggleRow(
                title = stringResource(R.string.settings_direct_phone_timer_title),
                description = stringResource(R.string.settings_direct_phone_timer_summary),
                checked = settings.directPhoneAndTimerEnabled,
                onCheckedChange = viewModel::setDirectPhoneAndTimerEnabled,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = stringResource(R.string.settings_quick_notes_title),
                description = stringResource(R.string.settings_quick_notes_summary, quickNotes.size),
                checked = settings.quickNotesEnabled,
                onCheckedChange = viewModel::setQuickNotesEnabled,
            )
        }

        // A2: Search Bangs & custom bangs
        SettingsGroupCard {
            SettingsToggleRow(
                title = stringResource(R.string.settings_search_bangs_title),
                description = stringResource(R.string.settings_search_bangs_summary),
                checked = settings.searchBangsEnabled,
                onCheckedChange = viewModel::setSearchBangsEnabled,
                leadingIcon = Icons.Filled.TravelExplore,
            )
            if (settings.searchBangsEnabled) {
                SettingsDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_custom_bangs_builtin_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    customBangs.forEach { bang ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "!${bang.prefix} · ${bang.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = bang.urlTemplate,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { viewModel.removeCustomSearchBang(bang.id) },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.action_remove_bang),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.size(2.dp))
                    FilledTonalButton(
                        onClick = { showAddBangDialog = true },
                        shape = RoundedCornerShape(50),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.settings_custom_bang_add))
                    }
                }
            }
        }

        // A4: Opt-in Currency Conversion (OFF by default, zero network until enabled)
        SettingsGroupCard {
            SettingsToggleRow(
                title = stringResource(R.string.settings_currency_converter_title),
                description = stringResource(R.string.settings_currency_converter_summary),
                checked = settings.currencyConversionEnabled,
                onCheckedChange = viewModel::setCurrencyConversionEnabled,
                leadingIcon = Icons.Filled.CurrencyExchange,
            )
            if (settings.currencyConversionEnabled) {
                SettingsDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if ((currencyRates?.rates?.size ?: 0) > 1) {
                            stringResource(R.string.settings_currency_rates_loaded, currencyRates?.rates?.size ?: 0)
                        } else {
                            stringResource(R.string.settings_currency_rates_pending)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = viewModel::refreshCurrencyRatesNow,
                        shape = RoundedCornerShape(50),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.weather_refresh))
                    }
                }
            }
        }
    }

    if (showAddBangDialog) {
        AddCustomBangDialog(
            onSave = { prefix, name, url ->
                viewModel.saveCustomSearchBang(prefix, name, url)
                showAddBangDialog = false
            },
            onDismiss = { showAddBangDialog = false },
        )
    }
}

@Composable
private fun AddCustomBangDialog(
    onSave: (prefix: String, name: String, urlTemplate: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var prefix by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.settings_custom_bang_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = prefix,
                    onValueChange = {
                        prefix = it
                        invalid = false
                    },
                    label = { Text(text = stringResource(R.string.settings_custom_bang_prefix_label)) },
                    placeholder = { Text(text = "olx") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(text = stringResource(R.string.settings_custom_bang_name_label)) },
                    placeholder = { Text(text = "OLX") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        invalid = false
                    },
                    label = { Text(text = stringResource(R.string.settings_custom_bang_url_label)) },
                    placeholder = { Text(text = "https://www.olx.pl/oferty/q-%s/") },
                    isError = invalid,
                    supportingText = if (invalid) {
                        { Text(text = stringResource(R.string.settings_custom_bang_invalid)) }
                    } else {
                        { Text(text = stringResource(R.string.settings_custom_bang_url_hint)) }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanPrefix = SearchBangParser.normalizePrefix(prefix)
                    val cleanTemplate = SearchBangParser.normalizeUrlTemplate(url)
                    if (cleanPrefix.isEmpty() || cleanTemplate == null) {
                        invalid = true
                    } else {
                        onSave(cleanPrefix, name.trim().ifEmpty { "!$cleanPrefix" }, cleanTemplate)
                    }
                },
            ) {
                Text(text = stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}
