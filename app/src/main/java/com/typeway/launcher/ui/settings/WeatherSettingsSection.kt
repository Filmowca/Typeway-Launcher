package com.typeway.launcher.ui.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.ui.weather.descriptionRes
import com.typeway.launcher.ui.weather.icon
import com.typeway.launcher.ui.weather.messageRes
import com.typeway.launcher.weather.MiWeatherDetector
import com.typeway.launcher.weather.WeatherError
import com.typeway.launcher.weather.WeatherMode
import kotlin.math.roundToInt

private fun hasCoarseLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

@Composable
fun WeatherSettingsSection(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val weatherState by viewModel.weather.collectAsStateWithLifecycle()
    val weather = weatherState
    val loading by viewModel.weatherLoading.collectAsStateWithLifecycle()
    val weatherError by viewModel.weatherError.collectAsStateWithLifecycle()
    val citySearchState by viewModel.citySearchState.collectAsStateWithLifecycle()

    var locationGranted by remember { mutableStateOf(hasCoarseLocationPermission(context)) }
    var locationDenied by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    var cityQuery by remember { mutableStateOf("") }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        locationGranted = hasCoarseLocationPermission(context)
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        locationGranted = granted
        if (granted) {
            locationDenied = false
            // Permission was requested only after the user explicitly chose automatic location.
            viewModel.setWeatherUseCoarseLocation(true)
        } else {
            locationDenied = true
        }
    }

    fun selectAutomaticLocation() {
        val granted = hasCoarseLocationPermission(context)
        locationGranted = granted
        if (granted) {
            locationDenied = false
            viewModel.setWeatherUseCoarseLocation(true)
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    val autoMiWeather = remember(apps) { MiWeatherDetector.find(apps) }
    val weatherAppSummary = when {
        settings.weatherAppPackage != null ->
            apps.firstOrNull { it.packageName == settings.weatherAppPackage }?.label ?: settings.weatherAppPackage
        autoMiWeather != null -> stringResource(R.string.weather_app_auto_detected, autoMiWeather.label)
        else -> stringResource(R.string.weather_app_auto_none)
    }

    val isNetworkMode = settings.weatherMode == WeatherMode.OPEN_METEO ||
        settings.weatherMode == WeatherMode.MET_NORWAY

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SettingsCard {
            SettingsRadioRow(
                title = stringResource(R.string.weather_mode_off_title),
                description = stringResource(R.string.weather_mode_off_summary),
                selected = settings.weatherMode == WeatherMode.OFF,
                onClick = {
                    viewModel.clearCitySearch()
                    viewModel.setWeatherMode(WeatherMode.OFF)
                },
            )
            SettingsRadioRow(
                title = stringResource(R.string.weather_mode_open_meteo_title),
                description = stringResource(R.string.weather_mode_open_meteo_summary),
                selected = settings.weatherMode == WeatherMode.OPEN_METEO,
                onClick = {
                    viewModel.clearCitySearch()
                    viewModel.setWeatherMode(WeatherMode.OPEN_METEO)
                },
            )
            SettingsRadioRow(
                title = stringResource(R.string.weather_mode_met_norway_title),
                description = stringResource(R.string.weather_mode_met_norway_summary),
                selected = settings.weatherMode == WeatherMode.MET_NORWAY,
                onClick = {
                    viewModel.clearCitySearch()
                    viewModel.setWeatherMode(WeatherMode.MET_NORWAY)
                },
            )
            SettingsRadioRow(
                title = stringResource(R.string.weather_mode_widget_only_title),
                description = stringResource(R.string.weather_mode_widget_only_summary),
                selected = settings.weatherMode == WeatherMode.WIDGET_ONLY,
                onClick = {
                    viewModel.clearCitySearch()
                    viewModel.setWeatherMode(WeatherMode.WIDGET_ONLY)
                },
            )
        }

        if (settings.weatherMode == WeatherMode.WIDGET_ONLY) {
            SettingsCard {
                Column(modifier = Modifier.padding(vertical = 10.dp)) {
                    Text(
                        text = stringResource(R.string.weather_widget_only_settings_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Button(onClick = { onAddWidget("mi. Weather") }) {
                        Icon(
                            imageVector = Icons.Filled.Widgets,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.weather_add_mi_weather_widget))
                    }
                }
            }
        }

        if (isNetworkMode) {
            SettingsCard {
                Column(modifier = Modifier.padding(vertical = 10.dp)) {
                    Text(
                        text = stringResource(R.string.weather_location_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SettingsChoiceChip(
                            label = stringResource(R.string.weather_location_manual),
                            selected = !settings.weatherUseCoarseLocation,
                            onClick = {
                                locationDenied = false
                                viewModel.setWeatherUseCoarseLocation(false)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        SettingsChoiceChip(
                            label = stringResource(R.string.weather_location_automatic),
                            selected = settings.weatherUseCoarseLocation,
                            onClick = { selectAutomaticLocation() },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (locationDenied || (settings.weatherUseCoarseLocation && !locationGranted)) {
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.weather_location_permission_denied),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        TextButton(onClick = {
                            if (hasCoarseLocationPermission(context)) {
                                locationGranted = true
                                locationDenied = false
                                viewModel.setWeatherUseCoarseLocation(true)
                            } else {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        }) {
                            Text(text = stringResource(R.string.weather_grant_location_permission))
                        }
                    }
                }

                SettingsDivider()

                if (settings.weatherUseCoarseLocation) {
                    Text(
                        text = stringResource(R.string.weather_automatic_location_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
                    )
                } else {
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                        Text(
                            text = stringResource(
                                R.string.weather_selected_city,
                                settings.weatherCity?.displayName
                                    ?: stringResource(R.string.weather_no_city_selected),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        OutlinedTextField(
                            value = cityQuery,
                            onValueChange = { cityQuery = it },
                            placeholder = { Text(text = stringResource(R.string.weather_city_search_hint)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { viewModel.searchCities(cityQuery) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = stringResource(R.string.weather_city_search_action),
                                    )
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.searchCities(cityQuery) }),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        when {
                            citySearchState.loading -> {
                                Row(
                                    modifier = Modifier.padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.weather_city_searching),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            citySearchState.failed -> {
                                Text(
                                    text = stringResource(R.string.weather_city_search_error),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }

                            citySearchState.searched && citySearchState.results.isEmpty() -> {
                                Text(
                                    text = stringResource(R.string.weather_city_no_results),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }

                            else -> {
                                citySearchState.results.forEach { place ->
                                    Surface(
                                        onClick = {
                                            viewModel.setWeatherCity(place)
                                            cityQuery = ""
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.Transparent,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = place.displayName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (weather != null) {
                        Icon(
                            imageVector = weather.condition.icon(weather.isDay),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.weather_current_summary,
                                    stringResource(
                                        R.string.weather_temperature,
                                        weather.temperatureC.roundToInt(),
                                    ),
                                    stringResource(weather.condition.descriptionRes()),
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = weather.placeName ?: stringResource(R.string.weather_my_location),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (weatherError != null) {
                                Text(
                                    text = stringResource(R.string.weather_error_offline_cached),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    } else if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.weather_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource((weatherError ?: WeatherError.NOT_CONFIGURED).messageRes()),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (weatherError != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 10.dp)
                                .size(22.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        IconButton(onClick = { viewModel.refreshWeatherNow() }) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.weather_refresh),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                SettingsDivider()

                SettingsActionRow(
                    icon = Icons.Filled.Cloud,
                    title = stringResource(R.string.weather_app_title),
                    summary = weatherAppSummary,
                    onClick = { showAppPicker = true },
                )
            }
        }
    }

    if (showAppPicker) {
        AppPickerSheet(
            title = stringResource(R.string.weather_app_picker_title),
            apps = apps,
            selectedPackage = settings.weatherAppPackage,
            allowDefault = true,
            defaultTitle = stringResource(R.string.weather_app_automatic),
            defaultSubtitle = autoMiWeather?.let {
                stringResource(R.string.weather_app_auto_detected, it.label)
            } ?: stringResource(R.string.weather_app_auto_not_installed),
            defaultIcon = Icons.Filled.Cloud,
            onSelectPackage = { packageName ->
                viewModel.setWeatherAppPackage(packageName)
                showAppPicker = false
            },
            onDismiss = { showAppPicker = false },
        )
    }
}
