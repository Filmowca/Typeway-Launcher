package com.typeway.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.HomeButtonAction
import com.typeway.launcher.data.SupportLinkKind
import com.typeway.launcher.data.SupportLinks
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.permissions.DeviceStatus
import com.typeway.launcher.search.WebSearchEngine
import com.typeway.launcher.ui.settings.AppearanceSettingsSection
import com.typeway.launcher.ui.settings.BackupSettingsSection
import com.typeway.launcher.ui.settings.CalendarSettingsSection
import com.typeway.launcher.ui.settings.ClockSettingsSection
import com.typeway.launcher.ui.settings.DefaultLauncherBanner
import com.typeway.launcher.ui.settings.HomeAndWidgetsSettingsSection
import com.typeway.launcher.ui.settings.PermissionsStatusSettingsSection
import com.typeway.launcher.ui.settings.SearchPrivacySettingsSection
import com.typeway.launcher.ui.settings.SearchSourcesSettingsSection
import com.typeway.launcher.ui.settings.SectionLabel
import com.typeway.launcher.ui.settings.SettingsCard
import com.typeway.launcher.ui.settings.SettingsChoiceChip
import com.typeway.launcher.ui.settings.SettingsDivider
import com.typeway.launcher.ui.settings.SettingsRadioRow
import com.typeway.launcher.ui.settings.SettingsToggleRow
import com.typeway.launcher.ui.settings.SupportCard
import com.typeway.launcher.ui.settings.UpdatesSettingsSection
import com.typeway.launcher.ui.settings.WeatherSettingsSection
import com.typeway.launcher.ui.settings.openSupportUrl

@Composable
fun SettingsRoute(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = viewModel::closeSettings,
) {
    SettingsScreen(
        viewModel = viewModel,
        settings = settings,
        onAddWidget = onAddWidget,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreen(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = viewModel::closeSettings,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val failureMessage = stringResource(R.string.support_link_failed)
    val orderedSupportLinks = SupportLinks.orderedForLocale()
    var isDefaultLauncher by remember { mutableStateOf(DeviceStatus.isDefaultLauncher(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isDefaultLauncher = DeviceStatus.isDefaultLauncher(context)
    }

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
            IconButton(onClick = onBack) {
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

        // Default launcher warning banner (only visible when Typeway is not the default Home app).
        if (!isDefaultLauncher) {
            DefaultLauncherBanner()
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Warm, non-intrusive support card: at the very top when default, below the banner if not.
        SupportCard(
            collapsed = settings.supportCardCollapsed,
            onCollapsedChange = viewModel::setSupportCardCollapsed,
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Appearance: App Theme, color palettes, AMOLED black, Home typography & haptics.
        SectionLabel(text = stringResource(R.string.settings_section_appearance))
        Spacer(modifier = Modifier.height(8.dp))
        AppearanceSettingsSection(viewModel = viewModel, settings = settings)

        Spacer(modifier = Modifier.height(24.dp))

        // Keyboard & Search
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
            SettingsDivider()
            SettingsToggleRow(
                title = stringResource(R.string.settings_hide_keyboard_on_all_apps_title),
                description = stringResource(R.string.settings_hide_keyboard_on_all_apps_summary),
                checked = settings.hideKeyboardOnAllApps,
                onCheckedChange = viewModel::setHideKeyboardOnAllApps,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = stringResource(R.string.settings_hide_keyboard_on_scroll_title),
                description = stringResource(R.string.settings_hide_keyboard_on_scroll_summary),
                checked = settings.hideKeyboardOnScroll,
                onCheckedChange = viewModel::setHideKeyboardOnScroll,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = stringResource(R.string.settings_enter_launches_top_result_title),
                description = stringResource(R.string.settings_enter_launches_top_result_summary),
                checked = settings.enterLaunchesTopResult,
                onCheckedChange = viewModel::setEnterLaunchesTopResult,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = stringResource(R.string.settings_quick_actions_title),
                description = stringResource(R.string.settings_quick_actions_summary),
                checked = settings.quickActionsEnabled,
                onCheckedChange = viewModel::setQuickActionsEnabled,
            )
            SettingsDivider()
            SettingsToggleRow(
                title = stringResource(R.string.settings_clear_search_on_launch_title),
                description = stringResource(R.string.settings_clear_search_on_launch_summary),
                checked = settings.clearSearchOnAppLaunch,
                onCheckedChange = viewModel::setClearSearchOnAppLaunch,
            )
            SettingsDivider()
            Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_home_button_action_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_home_button_action_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                HomeButtonAction.entries.forEach { action ->
                    SettingsRadioRow(
                        title = stringResource(homeButtonActionTitleRes(action)),
                        selected = settings.homeButtonAction == action,
                        onClick = { viewModel.setHomeButtonAction(action) },
                    )
                }
            }
            SettingsDivider()
            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_web_search_engine_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_web_search_engine_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsChoiceChip(
                        label = stringResource(R.string.web_engine_duckduckgo),
                        selected = settings.webSearchEngine == WebSearchEngine.DUCKDUCKGO,
                        onClick = { viewModel.setWebSearchEngine(WebSearchEngine.DUCKDUCKGO) },
                        modifier = Modifier.weight(1f),
                    )
                    SettingsChoiceChip(
                        label = stringResource(R.string.web_engine_google),
                        selected = settings.webSearchEngine == WebSearchEngine.GOOGLE,
                        onClick = { viewModel.setWebSearchEngine(WebSearchEngine.GOOGLE) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsChoiceChip(
                        label = stringResource(R.string.web_engine_startpage),
                        selected = settings.webSearchEngine == WebSearchEngine.STARTPAGE,
                        onClick = { viewModel.setWebSearchEngine(WebSearchEngine.STARTPAGE) },
                        modifier = Modifier.weight(1f),
                    )
                    SettingsChoiceChip(
                        label = stringResource(R.string.web_engine_brave),
                        selected = settings.webSearchEngine == WebSearchEngine.BRAVE,
                        onClick = { viewModel.setWebSearchEngine(WebSearchEngine.BRAVE) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                SettingsChoiceChip(
                    label = stringResource(R.string.web_engine_off),
                    selected = settings.webSearchEngine == WebSearchEngine.OFF,
                    onClick = { viewModel.setWebSearchEngine(WebSearchEngine.OFF) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 2. Search & Privacy (opt-in contacts/files sources, hidden apps, aliases, usage history)
        SectionLabel(text = stringResource(R.string.settings_section_search_privacy))
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SearchSourcesSettingsSection(viewModel = viewModel)
            SearchPrivacySettingsSection(viewModel = viewModel)
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 3. Home Screen & Favorites (+ Now Playing, Icon Pack, Widgets management)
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

        // 8. Permissions & Status hub (live ON/OFF chips + deep links)
        SectionLabel(text = stringResource(R.string.settings_section_permissions_status))
        Spacer(modifier = Modifier.height(8.dp))
        PermissionsStatusSettingsSection(
            viewModel = viewModel,
            settings = settings,
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 9. Backup & Restore (SAF, versioned JSON)
        SectionLabel(text = stringResource(R.string.settings_section_backup))
        Spacer(modifier = Modifier.height(8.dp))
        BackupSettingsSection(viewModel = viewModel)

        Spacer(modifier = Modifier.height(24.dp))

        // 10. About & Support (Free & Source-Available, All Rights Reserved)
        SectionLabel(text = stringResource(R.string.about_and_support))
        Spacer(modifier = Modifier.height(8.dp))
        SettingsCard {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Text(
                    text = stringResource(R.string.about_license_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.about_license_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.support_the_project),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    orderedSupportLinks.forEach { kind ->
                        val labelRes = when (kind) {
                            SupportLinkKind.SUPPI -> R.string.support_link_suppi
                            SupportLinkKind.KOFI -> R.string.support_link_kofi
                        }
                        OutlinedButton(
                            onClick = {
                                openSupportUrl(context, SupportLinks.url(kind), failureMessage)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = viewModel::restartOnboarding,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.settings_run_onboarding))
                }
            }
        }
    }
}

private fun homeButtonActionTitleRes(action: HomeButtonAction): Int = when (action) {
    HomeButtonAction.RESET_AND_SHOW_KEYBOARD -> R.string.home_button_action_reset_show_keyboard
    HomeButtonAction.OPEN_AZ_DRAWER -> R.string.home_button_action_open_drawer
    HomeButtonAction.NOTHING -> R.string.home_button_action_nothing
}
