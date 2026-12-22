package com.typeway.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.ui.settings.CalendarSettingsSection
import com.typeway.launcher.ui.settings.ClockSettingsSection
import com.typeway.launcher.ui.settings.DefaultLauncherBanner
import com.typeway.launcher.ui.settings.HomeAndWidgetsSettingsSection
import com.typeway.launcher.ui.settings.SectionLabel
import com.typeway.launcher.ui.settings.SettingsCard
import com.typeway.launcher.ui.settings.SettingsDivider
import com.typeway.launcher.ui.settings.SettingsToggleRow
import com.typeway.launcher.ui.settings.UpdatesSettingsSection
import com.typeway.launcher.ui.settings.WeatherSettingsSection

@Composable
fun SettingsRoute(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsScreen(
        viewModel = viewModel,
        settings = settings,
        onAddWidget = onAddWidget,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreen(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = viewModel::closeSettings)

    val uriHandler = LocalUriHandler.current
    val supportUrl = stringResource(R.string.support_url)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 28.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = viewModel::closeSettings) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 1. Default launcher banner (only visible when Typeway is not the default home app).
        DefaultLauncherBanner()
        Spacer(modifier = Modifier.height(12.dp))

        // 2. Keyboard & Search
        SectionLabel(text = stringResource(R.string.settings_section_keyboard))
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard {
            SettingsToggleRow(
                title = stringResource(R.string.settings_allow_hiding_keyboard_title),
                description = stringResource(R.string.settings_allow_hiding_keyboard_summary),
                checked = settings.allowHidingKeyboard,
                onCheckedChange = viewModel::setAllowHidingKeyboard,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = stringResource(R.string.settings_auto_launch_title),
                description = stringResource(R.string.settings_auto_launch_summary),
                checked = settings.autoLaunchSingleMatch,
                onCheckedChange = viewModel::setAutoLaunchSingleMatch,
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 3. Home Screen & Favorites (+ Widgets management)
        SectionLabel(text = stringResource(R.string.settings_section_home))
        Spacer(modifier = Modifier.height(8.dp))
        HomeAndWidgetsSettingsSection(
            viewModel = viewModel,
            settings = settings,
            onAddWidget = onAddWidget,
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 4. Calendar (opt-in)
        SectionLabel(text = stringResource(R.string.settings_section_calendar))
        Spacer(modifier = Modifier.height(8.dp))
        CalendarSettingsSection(
            viewModel = viewModel,
            settings = settings,
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 5. Weather
        SectionLabel(text = stringResource(R.string.settings_section_weather))
        Spacer(modifier = Modifier.height(8.dp))
        WeatherSettingsSection(
            viewModel = viewModel,
            settings = settings,
            onAddWidget = onAddWidget,
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 6. Clock
        SectionLabel(text = stringResource(R.string.settings_section_clock))
        Spacer(modifier = Modifier.height(8.dp))
        ClockSettingsSection(
            viewModel = viewModel,
            settings = settings,
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 7. Updates (manual GitHub updater)
        SectionLabel(text = stringResource(R.string.settings_section_updates))
        Spacer(modifier = Modifier.height(8.dp))
        UpdatesSettingsSection(viewModel = viewModel)

        Spacer(modifier = Modifier.height(24.dp))

        // 8. About & Support
        SectionLabel(text = stringResource(R.string.about_and_support))
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Text(
                    text = stringResource(R.string.about_foss_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.about_foss_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = {
                        // Optional support link; a missing browser must never crash the launcher.
                        runCatching { uriHandler.openUri(supportUrl) }
                    },
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.support_the_project))
                }
            }
        }
    }
}
