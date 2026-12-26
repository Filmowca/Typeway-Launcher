package com.typeway.launcher.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwipeUp
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.BuildConfig
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.AToZRailSize
import com.typeway.launcher.data.AToZTopStripMode
import com.typeway.launcher.data.AppThemeMode
import com.typeway.launcher.data.ColorPaletteOption
import com.typeway.launcher.data.HomeButtonAction
import com.typeway.launcher.data.HomeSwipeAction
import com.typeway.launcher.data.SupportLinkKind
import com.typeway.launcher.data.SupportLinks
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.permissions.DeviceStatus
import com.typeway.launcher.search.FilesSearchMode
import com.typeway.launcher.search.WebSearchEngine
import com.typeway.launcher.service.AccessibilityStatus
import com.typeway.launcher.update.UpdateState
import com.typeway.launcher.widget.WidgetStackHeight

private const val TYPEWAY_GITHUB_URL = "https://github.com/Filmowca/Typeway-Launcher"

@Composable
private fun SettingsSubScreenContent(
    padding: PaddingValues,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 32.dp),
    ) {
        content()
    }
}

// ---------------------------------------------------------------------------------------------
// Main Settings hub
// ---------------------------------------------------------------------------------------------

@Composable
fun SettingsHubContent(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onOpenCategory: (SettingsCategory) -> Unit,
    padding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    var accessibilityEnabled by remember { mutableStateOf(AccessibilityStatus.isEnabled(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        accessibilityEnabled = AccessibilityStatus.isEnabled(context)
    }

    val versionName = remember(context) { installedAppVersionName(context) }
    val appearanceSummary = SettingsSummaryFormatter.appearance(
        paletteLabel = stringResource(colorPaletteLabelRes(settings.colorPalette)),
        themeLabel = stringResource(appThemeLabelRes(settings.appThemeMode)),
        amoledBlack = settings.amoledBlack,
    )
    val homeSummary = SettingsSummaryFormatter.homeLayout(
        favoritesRowsLabel = stringResource(
            if (settings.favoritesRowCount == 1) {
                R.string.settings_summary_favorites_rows_one
            } else {
                R.string.settings_summary_favorites_rows_two
            },
        ),
        widgetStackHeightLabel = stringResource(widgetStackSummaryRes(settings.widgetStackHeight)),
        placementLabel = stringResource(widgetPlacementLabelRes(settings.widgetStackPlacement)),
    )
    val activeSourcesLabel = when {
        settings.contactsSearchEnabled && settings.filesSearchMode != FilesSearchMode.OFF ->
            stringResource(R.string.settings_summary_sources_contacts_files)
        settings.contactsSearchEnabled ->
            stringResource(R.string.settings_summary_sources_contacts)
        settings.filesSearchMode != FilesSearchMode.OFF ->
            stringResource(R.string.settings_summary_sources_files)
        else -> null
    }
    val searchSummary = SettingsSummaryFormatter.searchAndKeyboard(
        webEngineLabel = stringResource(webEngineLabelRes(settings.webSearchEngine)),
        activeSourcesLabel = activeSourcesLabel,
    )
    val appListSummary = SettingsSummaryFormatter.appList(
        topStripLabel = stringResource(aToZTopStripLabelRes(settings.aToZTopStripMode)),
        railSizeLabel = stringResource(aToZRailSizeLabelRes(settings.aToZRailSize)),
    )
    val gesturesSummary = SettingsSummaryFormatter.gestures(
        homeButtonActionLabel = stringResource(homeButtonActionSummaryRes(settings.homeButtonAction)),
        gesturesStatusLabel = stringResource(
            if (accessibilityEnabled) {
                R.string.settings_summary_gestures_on
            } else {
                R.string.settings_summary_gestures_off
            },
        ),
    )
    val backupUpdatesTitle = stringResource(
        if (BuildConfig.ENABLE_IN_APP_UPDATER) {
            R.string.settings_category_backup_updates
        } else {
            R.string.settings_category_backup_info_galaxy
        },
    )
    val backupSummary = if (BuildConfig.ENABLE_IN_APP_UPDATER) {
        SettingsSummaryFormatter.backupAndUpdates(
            stringResource(R.string.settings_summary_version, versionName),
        )
    } else {
        stringResource(R.string.settings_summary_backup_galaxy, versionName)
    }
    val aboutSummary = SettingsSummaryFormatter.about(
        stringResource(R.string.settings_summary_license_short),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 4.dp, bottom = 32.dp),
    ) {
        // 1. Default launcher banner only when Typeway is not currently the default Home app.
        DefaultLauncherBanner()

        // 2. Warm pastel-yellow voluntary Support card at the top.
        SupportCard(
            collapsed = settings.supportCardCollapsed,
            onCollapsedChange = viewModel::setSupportCardCollapsed,
            modifier = Modifier.padding(top = 12.dp),
        )

        // Optional deep-link banner when a newer GitHub release has been detected.
        val update = updateState
        if (BuildConfig.ENABLE_IN_APP_UPDATER && update is UpdateState.UpdateAvailable) {
            Spacer(modifier = Modifier.size(12.dp))
            Surface(
                onClick = { onOpenCategory(SettingsCategory.BACKUP_AND_UPDATES) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingsLeadingIcon(icon = Icons.Filled.SystemUpdate)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                R.string.updates_available,
                                update.latestVersion,
                                update.currentVersion,
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = stringResource(R.string.settings_update_banner_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        )
                    }
                }
            }
        }

        SettingsSectionHeader(text = stringResource(R.string.settings_cluster_personalization))
        SettingsGroupCard {
            HubCategoryRow(
                icon = Icons.Filled.Palette,
                tone = SettingsIconTone.PRIMARY,
                title = stringResource(R.string.settings_category_appearance),
                subtitle = appearanceSummary,
                onClick = { onOpenCategory(SettingsCategory.APPEARANCE) },
            )
            SettingsDivider(inset = 56.dp)
            HubCategoryRow(
                icon = Icons.Filled.Widgets,
                tone = SettingsIconTone.SECONDARY,
                title = stringResource(R.string.settings_category_home_widgets),
                subtitle = homeSummary,
                onClick = { onOpenCategory(SettingsCategory.HOME_AND_WIDGETS) },
            )
            SettingsDivider(inset = 56.dp)
            HubCategoryRow(
                icon = Icons.Filled.Search,
                tone = SettingsIconTone.TERTIARY,
                title = stringResource(R.string.settings_category_search_keyboard),
                subtitle = searchSummary,
                onClick = { onOpenCategory(SettingsCategory.SEARCH_AND_KEYBOARD) },
            )
            SettingsDivider(inset = 56.dp)
            HubCategoryRow(
                icon = Icons.Filled.Apps,
                tone = SettingsIconTone.PRIMARY,
                title = stringResource(R.string.settings_category_app_list_hidden),
                subtitle = appListSummary,
                onClick = { onOpenCategory(SettingsCategory.APP_LIST_AND_HIDDEN) },
            )
        }

        SettingsSectionHeader(text = stringResource(R.string.settings_cluster_system))
        SettingsGroupCard {
            HubCategoryRow(
                icon = Icons.Filled.Accessibility,
                tone = SettingsIconTone.SECONDARY,
                title = stringResource(R.string.settings_category_gestures_permissions),
                subtitle = gesturesSummary,
                onClick = { onOpenCategory(SettingsCategory.GESTURES_AND_PERMISSIONS) },
            )
            SettingsDivider(inset = 56.dp)
            HubCategoryRow(
                icon = Icons.Filled.SystemUpdate,
                tone = SettingsIconTone.TERTIARY,
                title = backupUpdatesTitle,
                subtitle = backupSummary,
                onClick = { onOpenCategory(SettingsCategory.BACKUP_AND_UPDATES) },
            )
            SettingsDivider(inset = 56.dp)
            HubCategoryRow(
                icon = Icons.Filled.Info,
                tone = SettingsIconTone.PRIMARY,
                title = stringResource(R.string.settings_category_about),
                subtitle = aboutSummary,
                onClick = { onOpenCategory(SettingsCategory.ABOUT) },
            )
        }
    }
}

@Composable
private fun HubCategoryRow(
    icon: ImageVector,
    tone: SettingsIconTone,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    SettingsCategoryRow(
        icon = icon,
        tone = tone,
        title = title,
        subtitle = subtitle,
        onClick = onClick,
    )
}

// ---------------------------------------------------------------------------------------------
// 1. Appearance & Colors
// ---------------------------------------------------------------------------------------------

@Composable
fun AppearanceSettingsScreen(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onBack: () -> Unit,
) {
    SettingsScaffold(
        title = stringResource(R.string.settings_category_appearance),
        onBack = onBack,
    ) { padding ->
        SettingsSubScreenContent(padding) {
            SettingsSectionHeader(text = stringResource(R.string.settings_section_theme_display))
            AppearanceSettingsSection(viewModel = viewModel, settings = settings)

            SettingsSectionHeader(text = stringResource(R.string.settings_section_icons))
            IconPackAndThemedIconsCard(viewModel = viewModel, settings = settings)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 2. Home Screen & Widgets
// ---------------------------------------------------------------------------------------------

@Composable
fun HomeAndWidgetsSettingsScreen(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onAddWidget: (String?) -> Unit,
    onBack: () -> Unit,
) {
    SettingsScaffold(
        title = stringResource(R.string.settings_category_home_widgets),
        onBack = onBack,
    ) { padding ->
        SettingsSubScreenContent(padding) {
            SettingsSectionHeader(text = stringResource(R.string.settings_section_home_layout))
            HomeAndWidgetsSettingsSection(viewModel = viewModel, settings = settings)

            SettingsSectionHeader(text = stringResource(R.string.settings_section_widget_stack))
            WidgetsSettingsCard(
                viewModel = viewModel,
                settings = settings,
                onAddWidget = onAddWidget,
            )

            SettingsSectionHeader(text = stringResource(R.string.settings_section_web_shortcuts))
            WebShortcutsSettingsCard(viewModel = viewModel)

            SettingsSectionHeader(text = stringResource(R.string.settings_section_weather))
            WeatherSettingsSection(
                viewModel = viewModel,
                settings = settings,
                onAddWidget = onAddWidget,
            )

            SettingsSectionHeader(text = stringResource(R.string.settings_section_calendar))
            CalendarSettingsSection(viewModel = viewModel, settings = settings)

            SettingsSectionHeader(text = stringResource(R.string.settings_section_clock))
            ClockSettingsSection(viewModel = viewModel, settings = settings)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 3. Search & Keyboard
// ---------------------------------------------------------------------------------------------

@Composable
fun SearchAndKeyboardSettingsScreen(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onBack: () -> Unit,
) {
    SettingsScaffold(
        title = stringResource(R.string.settings_category_search_keyboard),
        onBack = onBack,
    ) { padding ->
        SettingsSubScreenContent(padding) {
            SettingsSectionHeader(text = stringResource(R.string.settings_section_typing_results))
            SettingsGroupCard {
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
            }

            SettingsSectionHeader(text = stringResource(R.string.settings_section_web_search))
            SettingsGroupCard {
                SettingsChoiceSetting(
                    title = stringResource(R.string.settings_web_search_engine_title),
                    description = stringResource(R.string.settings_web_search_engine_summary),
                    options = WebSearchEngine.entries,
                    selected = settings.webSearchEngine,
                    onSelect = viewModel::setWebSearchEngine,
                    columns = 2,
                    label = { stringResource(webEngineLabelRes(it)) },
                )
            }

            SettingsSectionHeader(text = stringResource(R.string.settings_section_search_sources))
            SearchSourcesSettingsSection(viewModel = viewModel)

            SettingsSectionHeader(text = stringResource(R.string.settings_section_search_power))
            SearchPowerSettingsSection(viewModel = viewModel, settings = settings)

            SettingsSectionHeader(text = stringResource(R.string.settings_section_aliases_history))
            AliasesAndHistorySettingsSection(viewModel = viewModel)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 4. App List (A–Z) & Hidden Apps
// ---------------------------------------------------------------------------------------------

@Composable
fun AppListAndHiddenSettingsScreen(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onBack: () -> Unit,
) {
    SettingsScaffold(
        title = stringResource(R.string.settings_category_app_list_hidden),
        onBack = onBack,
    ) { padding ->
        SettingsSubScreenContent(padding) {
            SettingsSectionHeader(text = stringResource(R.string.settings_section_a_to_z_drawer))
            AtoZDrowerSettingsCard(viewModel = viewModel, settings = settings)

            SettingsSectionHeader(text = stringResource(R.string.settings_section_usage_reminders))
            UsageRemindersSettingsSection(viewModel = viewModel, settings = settings)

            SettingsSectionHeader(text = stringResource(R.string.settings_section_mindful_delay))
            MindfulDelaySettingsSection(viewModel = viewModel, settings = settings)

            SettingsSectionHeader(text = stringResource(R.string.settings_section_hidden_apps_privacy))
            HiddenAppsSettingsSection(viewModel = viewModel, settings = settings)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 5. Gestures & Permissions
// ---------------------------------------------------------------------------------------------

@Composable
fun GesturesAndPermissionsSettingsScreen(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    var accessibilityEnabled by remember { mutableStateOf(AccessibilityStatus.isEnabled(context)) }
    var showAccessibilityDialog by remember { mutableStateOf(false) }
    var pickingSwipeSide by remember { mutableStateOf<String?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        accessibilityEnabled = AccessibilityStatus.isEnabled(context)
    }

    fun requestAccessibilityIfNeeded() {
        accessibilityEnabled = AccessibilityStatus.isEnabled(context)
        if (!accessibilityEnabled) {
            showAccessibilityDialog = true
        }
    }

    SettingsScaffold(
        title = stringResource(R.string.settings_category_gestures_permissions),
        onBack = onBack,
    ) { padding ->
        SettingsSubScreenContent(padding) {
            SettingsSectionHeader(text = stringResource(R.string.settings_section_gestures))
            SettingsGroupCard {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_gesture_swipe_down_title),
                    description = stringResource(R.string.settings_gesture_swipe_down_summary),
                    checked = settings.swipeDownNotificationsEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setSwipeDownNotificationsEnabled(enabled)
                        if (enabled) requestAccessibilityIfNeeded()
                    },
                    leadingIcon = Icons.Filled.Notifications,
                )
                SettingsDivider(inset = 56.dp)
                SettingsToggleRow(
                    title = stringResource(R.string.settings_gesture_double_tap_title),
                    description = stringResource(R.string.settings_gesture_double_tap_summary),
                    checked = settings.doubleTapLockEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.setDoubleTapLockEnabled(enabled)
                        if (enabled) requestAccessibilityIfNeeded()
                    },
                    leadingIcon = Icons.Filled.Lock,
                )
                SettingsDivider(inset = 56.dp)
                SettingsToggleRow(
                    title = stringResource(R.string.settings_gesture_swipe_up_title),
                    description = stringResource(R.string.settings_gesture_swipe_up_summary),
                    checked = settings.swipeUpDrawerEnabled,
                    onCheckedChange = viewModel::setSwipeUpDrawerEnabled,
                    leadingIcon = Icons.Filled.Apps,
                )
                SettingsDivider(inset = 56.dp)
                SettingsToggleRow(
                    title = stringResource(R.string.settings_favorite_icon_swipe_title),
                    description = stringResource(R.string.settings_favorite_icon_swipe_summary),
                    checked = settings.favoriteIconSwipeEnabled,
                    onCheckedChange = viewModel::setFavoriteIconSwipeEnabled,
                    leadingIcon = Icons.Filled.SwipeUp,
                )
                SettingsDivider(inset = 56.dp)
                SettingsToggleRow(
                    title = stringResource(R.string.settings_haptics_title),
                    description = stringResource(R.string.settings_haptics_summary),
                    checked = settings.hapticsEnabled,
                    onCheckedChange = viewModel::setHapticsEnabled,
                    leadingIcon = Icons.Filled.TouchApp,
                )
                SettingsDivider()
                SettingsChoiceSetting(
                    title = stringResource(R.string.settings_swipe_left_action_title),
                    description = stringResource(R.string.settings_swipe_left_action_summary),
                    options = HomeSwipeAction.entries,
                    selected = settings.swipeLeftAction,
                    onSelect = viewModel::setSwipeLeftAction,
                    columns = 2,
                    label = { stringResource(homeSwipeActionLabelRes(it)) },
                )
                if (settings.swipeLeftAction == HomeSwipeAction.LAUNCH_APP) {
                    SettingsDivider()
                    val leftAppLabel = settings.swipeLeftAppPackage?.let { pkg ->
                        apps.firstOrNull { it.packageName == pkg }?.label ?: pkg
                    } ?: stringResource(R.string.swipe_action_pick_app_none)
                    SettingsValueRow(
                        icon = Icons.Filled.Apps,
                        title = stringResource(R.string.settings_swipe_left_app_title),
                        subtitle = leftAppLabel,
                        onClick = { pickingSwipeSide = "left" },
                    )
                }
                SettingsDivider()
                SettingsChoiceSetting(
                    title = stringResource(R.string.settings_swipe_right_action_title),
                    description = stringResource(R.string.settings_swipe_right_action_summary),
                    options = HomeSwipeAction.entries,
                    selected = settings.swipeRightAction,
                    onSelect = viewModel::setSwipeRightAction,
                    columns = 2,
                    label = { stringResource(homeSwipeActionLabelRes(it)) },
                )
                if (settings.swipeRightAction == HomeSwipeAction.LAUNCH_APP) {
                    SettingsDivider()
                    val rightAppLabel = settings.swipeRightAppPackage?.let { pkg ->
                        apps.firstOrNull { it.packageName == pkg }?.label ?: pkg
                    } ?: stringResource(R.string.swipe_action_pick_app_none)
                    SettingsValueRow(
                        icon = Icons.Filled.Apps,
                        title = stringResource(R.string.settings_swipe_right_app_title),
                        subtitle = rightAppLabel,
                        onClick = { pickingSwipeSide = "right" },
                    )
                }
                SettingsDivider()
                SettingsChoiceSetting(
                    title = stringResource(R.string.settings_home_button_action_title),
                    description = stringResource(R.string.settings_home_button_action_summary),
                    options = HomeButtonAction.entries,
                    selected = settings.homeButtonAction,
                    onSelect = viewModel::setHomeButtonAction,
                    columns = 1,
                    label = { stringResource(homeButtonActionChoiceLabelRes(it)) },
                )
            }

            SettingsSectionHeader(text = stringResource(R.string.settings_section_accessibility))
            RestrictedSettingsHintCard(
                accessibilityEnabled = accessibilityEnabled,
                onOpenAccessibilitySettings = { AccessibilityStatus.openSettings(context) },
            )

            SettingsSectionHeader(text = stringResource(R.string.settings_section_permissions_status))
            PermissionsStatusSettingsSection(viewModel = viewModel, settings = settings)
        }
    }

    if (showAccessibilityDialog) {
        AccessibilityPermissionDialog(
            onDismiss = { showAccessibilityDialog = false },
            onOpenAccessibilitySettings = {
                showAccessibilityDialog = false
                AccessibilityStatus.openSettings(context)
            },
            onOpenAppInfo = {
                showAccessibilityDialog = false
                DeviceStatus.openAppDetails(context)
            },
        )
    }

    val swipeSide = pickingSwipeSide
    if (swipeSide != null) {
        val isLeft = swipeSide == "left"
        AppPickerSheet(
            title = stringResource(
                if (isLeft) R.string.settings_swipe_left_app_title else R.string.settings_swipe_right_app_title,
            ),
            apps = apps,
            selectedPackage = if (isLeft) settings.swipeLeftAppPackage else settings.swipeRightAppPackage,
            allowDefault = true,
            defaultTitle = stringResource(R.string.swipe_action_none),
            onSelectPackage = { pkg ->
                if (isLeft) viewModel.setSwipeLeftAppPackage(pkg) else viewModel.setSwipeRightAppPackage(pkg)
                pickingSwipeSide = null
            },
            onDismiss = { pickingSwipeSide = null },
        )
    }
}

private fun homeSwipeActionLabelRes(action: HomeSwipeAction): Int = when (action) {
    HomeSwipeAction.NONE -> R.string.swipe_action_none
    HomeSwipeAction.CAMERA -> R.string.swipe_action_camera
    HomeSwipeAction.FLASHLIGHT -> R.string.swipe_action_flashlight
    HomeSwipeAction.CALCULATOR -> R.string.swipe_action_calculator
    HomeSwipeAction.AZ_DRAWER -> R.string.swipe_action_az_drawer
    HomeSwipeAction.QUICK_NOTE -> R.string.swipe_action_quick_note
    HomeSwipeAction.LAUNCH_APP -> R.string.swipe_action_launch_app
}

/** Collapsible Android 15/16 "Restricted settings" guidance with one-tap App Info button. */
@Composable
fun RestrictedSettingsHintCard(
    accessibilityEnabled: Boolean,
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(true) }

    SettingsGroupCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 2.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingsLeadingIcon(icon = Icons.Filled.Accessibility)
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.restricted_settings_title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            if (accessibilityEnabled) {
                                R.string.permissions_accessibility_on_summary
                            } else {
                                R.string.permissions_accessibility_off_summary
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                SettingsValueBadge(
                    text = stringResource(
                        if (accessibilityEnabled) R.string.permission_status_on else R.string.permission_status_off,
                    ),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = stringResource(R.string.restricted_settings_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.size(12.dp))
                FilledTonalButton(
                    onClick = { DeviceStatus.openAppDetails(context) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(text = stringResource(R.string.settings_open_app_info_button))
                }
                Spacer(modifier = Modifier.size(8.dp))
                OutlinedButton(
                    onClick = onOpenAccessibilitySettings,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(text = stringResource(R.string.restricted_settings_open_accessibility))
                }
            }
        }
    }
}

/** Accessibility permission dialog shown when enabling swipe-down notifications or double-tap lock. */
@Composable
fun AccessibilityPermissionDialog(
    onDismiss: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.accessibility_dialog_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.accessibility_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.size(12.dp))
                Text(
                    text = stringResource(R.string.restricted_settings_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.size(12.dp))
                FilledTonalButton(
                    onClick = onOpenAppInfo,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(text = stringResource(R.string.settings_open_app_info_button))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onOpenAccessibilitySettings) {
                Text(text = stringResource(R.string.accessibility_dialog_open_settings))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.accessibility_dialog_close))
            }
        },
    )
}

// ---------------------------------------------------------------------------------------------
// 6. Backup & Updates
// ---------------------------------------------------------------------------------------------

@Composable
fun BackupAndUpdatesSettingsScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit,
) {
    SettingsScaffold(
        title = stringResource(
            if (BuildConfig.ENABLE_IN_APP_UPDATER) {
                R.string.settings_category_backup_updates
            } else {
                R.string.settings_category_backup_info_galaxy
            },
        ),
        onBack = onBack,
    ) { padding ->
        SettingsSubScreenContent(padding) {
            SettingsSectionHeader(text = stringResource(R.string.settings_section_backup))
            BackupSettingsSection(viewModel = viewModel)

            if (BuildConfig.ENABLE_IN_APP_UPDATER) {
                SettingsSectionHeader(text = stringResource(R.string.settings_section_updates))
                UpdatesSettingsSection(viewModel = viewModel)
            } else {
                SettingsSectionHeader(text = stringResource(R.string.settings_section_version_status))
                GalaxyStoreVersionCard()
            }
        }
    }
}

/** Clean version status shown in Galaxy Store builds where in-app APK updating is disabled. */
@Composable
private fun GalaxyStoreVersionCard() {
    val context = LocalContext.current
    val versionName = remember(context) { installedAppVersionName(context) }
    SettingsGroupCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsLeadingIcon(icon = Icons.Filled.SystemUpdate)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.galaxy_store_card_title),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.galaxy_store_card_summary, versionName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            SettingsValueBadge(text = "v$versionName")
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 7. About Typeway
// ---------------------------------------------------------------------------------------------

@Composable
fun AboutTypewaySettingsScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val failureMessage = stringResource(R.string.support_link_failed)
    val orderedSupportLinks = SupportLinks.orderedForLocale()
    val versionName = remember(context) { installedAppVersionName(context) }
    val versionCode = remember(context) { installedAppVersionCode(context) }

    SettingsScaffold(
        title = stringResource(R.string.settings_category_about),
        onBack = onBack,
    ) { padding ->
        SettingsSubScreenContent(padding) {
            SettingsSectionHeader(text = stringResource(R.string.settings_section_about_app))
            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingsLeadingIcon(icon = Icons.Filled.Info, size = 48.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(
                                R.string.about_version_details,
                                versionName,
                                versionCode,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    SettingsValueBadge(text = "v$versionName")
                }
                SettingsDivider(inset = 62.dp)
                SettingsValueRow(
                    icon = Icons.Filled.Refresh,
                    title = stringResource(R.string.settings_run_onboarding),
                    subtitle = stringResource(R.string.settings_setup_guide_summary),
                    onClick = viewModel::restartOnboarding,
                )
                SettingsDivider(inset = 56.dp)
                SettingsValueRow(
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    title = stringResource(R.string.about_github_title),
                    subtitle = stringResource(R.string.about_github_summary),
                    onClick = { runCatching { uriHandler.openUri(TYPEWAY_GITHUB_URL) } },
                )
            }

            SettingsSectionHeader(text = stringResource(R.string.settings_section_license))
            SettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.about_license_title),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.about_license_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SettingsSectionHeader(text = stringResource(R.string.settings_section_support))
            SettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp, horizontal = 2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.support_the_project),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.size(10.dp))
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
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Localized label helpers used by the hub summaries and sub-screens
// ---------------------------------------------------------------------------------------------

private fun appThemeLabelRes(mode: AppThemeMode): Int = when (mode) {
    AppThemeMode.SYSTEM -> R.string.app_theme_system
    AppThemeMode.LIGHT -> R.string.app_theme_light
    AppThemeMode.DARK -> R.string.app_theme_dark
}

private fun colorPaletteLabelRes(option: ColorPaletteOption): Int = when (option) {
    ColorPaletteOption.MATERIAL_YOU -> R.string.palette_material_you
    ColorPaletteOption.SAGE -> R.string.palette_sage
    ColorPaletteOption.LAVENDER -> R.string.palette_lavender
    ColorPaletteOption.PEACH -> R.string.palette_peach
    ColorPaletteOption.SKY -> R.string.palette_sky
    ColorPaletteOption.SAND -> R.string.palette_sand
    ColorPaletteOption.BLUSH -> R.string.palette_blush
    ColorPaletteOption.MONOCHROME -> R.string.palette_monochrome
}

private fun widgetStackSummaryRes(height: WidgetStackHeight): Int = when (height) {
    WidgetStackHeight.COMPACT -> R.string.settings_summary_widget_stack_compact
    WidgetStackHeight.MEDIUM -> R.string.settings_summary_widget_stack_medium
    WidgetStackHeight.LARGE -> R.string.settings_summary_widget_stack_large
}

private fun webEngineLabelRes(engine: WebSearchEngine): Int = when (engine) {
    WebSearchEngine.DUCKDUCKGO -> R.string.web_engine_duckduckgo
    WebSearchEngine.GOOGLE -> R.string.web_engine_google
    WebSearchEngine.STARTPAGE -> R.string.web_engine_startpage
    WebSearchEngine.BRAVE -> R.string.web_engine_brave
    WebSearchEngine.OFF -> R.string.web_engine_off
}

private fun aToZTopStripLabelRes(mode: AToZTopStripMode): Int = when (mode) {
    AToZTopStripMode.RECENTLY_INSTALLED -> R.string.settings_summary_strip_recent
    AToZTopStripMode.MOST_USED -> R.string.settings_summary_strip_most_used
    AToZTopStripMode.OFF -> R.string.settings_summary_strip_off
}

private fun aToZRailSizeLabelRes(size: AToZRailSize): Int = when (size) {
    AToZRailSize.STANDARD -> R.string.settings_summary_rail_standard
    AToZRailSize.LARGE -> R.string.settings_summary_rail_large
}

private fun homeButtonActionSummaryRes(action: HomeButtonAction): Int = when (action) {
    HomeButtonAction.RESET_AND_SHOW_KEYBOARD -> R.string.settings_summary_home_action_reset
    HomeButtonAction.OPEN_AZ_DRAWER -> R.string.settings_summary_home_action_drawer
    HomeButtonAction.NOTHING -> R.string.settings_summary_home_action_nothing
}

private fun homeButtonActionChoiceLabelRes(action: HomeButtonAction): Int = when (action) {
    HomeButtonAction.RESET_AND_SHOW_KEYBOARD -> R.string.home_button_action_reset_show_keyboard
    HomeButtonAction.OPEN_AZ_DRAWER -> R.string.home_button_action_open_drawer
    HomeButtonAction.NOTHING -> R.string.home_button_action_nothing
}
