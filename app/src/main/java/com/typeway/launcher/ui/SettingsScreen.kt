package com.typeway.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.ui.settings.AboutTypewaySettingsScreen
import com.typeway.launcher.ui.settings.AppListAndHiddenSettingsScreen
import com.typeway.launcher.ui.settings.AppearanceSettingsScreen
import com.typeway.launcher.ui.settings.BackupAndUpdatesSettingsScreen
import com.typeway.launcher.ui.settings.GesturesAndPermissionsSettingsScreen
import com.typeway.launcher.ui.settings.HomeAndWidgetsSettingsScreen
import com.typeway.launcher.ui.settings.SearchAndKeyboardSettingsScreen
import com.typeway.launcher.ui.settings.SettingsCategory
import com.typeway.launcher.ui.settings.SettingsHubContent
import com.typeway.launcher.ui.settings.SettingsScaffold

@Composable
fun SettingsRoute(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = viewModel::closeSettings,
) {
    val destination by viewModel.settingsCategoryRequest.collectAsStateWithLifecycle()
    SettingsScreen(
        viewModel = viewModel,
        settings = settings,
        onAddWidget = onAddWidget,
        onBack = onBack,
        initialCategory = destination,
        onCategoryConsumed = viewModel::consumeSettingsCategoryRequest,
        modifier = modifier,
    )
}

/**
 * Calm categorized Settings hub with focused sub-screens. Supports direct deep-linking to any
 * [SettingsCategory] (e.g. Home's notification-shade snackbar opens Gestures & Permissions).
 */
@Composable
fun SettingsScreen(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = viewModel::closeSettings,
    initialCategory: SettingsCategory? = null,
    onCategoryConsumed: () -> Unit = {},
) {
    var currentCategory by rememberSaveable { mutableStateOf<SettingsCategory?>(initialCategory) }

    LaunchedEffect(initialCategory) {
        if (initialCategory != null) {
            currentCategory = initialCategory
            onCategoryConsumed()
        }
    }

    val category = currentCategory
    when (category) {
        null -> SettingsScaffold(
            title = stringResource(R.string.settings_title),
            onBack = onBack,
            modifier = modifier,
            isMainHub = true,
        ) { padding ->
            SettingsHubContent(
                viewModel = viewModel,
                settings = settings,
                onOpenCategory = { currentCategory = it },
                padding = padding,
            )
        }

        SettingsCategory.APPEARANCE -> AppearanceSettingsScreen(
            viewModel = viewModel,
            settings = settings,
            onBack = { currentCategory = null },
        )

        SettingsCategory.HOME_AND_WIDGETS -> HomeAndWidgetsSettingsScreen(
            viewModel = viewModel,
            settings = settings,
            onAddWidget = onAddWidget,
            onBack = { currentCategory = null },
        )

        SettingsCategory.SEARCH_AND_KEYBOARD -> SearchAndKeyboardSettingsScreen(
            viewModel = viewModel,
            settings = settings,
            onBack = { currentCategory = null },
        )

        SettingsCategory.APP_LIST_AND_HIDDEN -> AppListAndHiddenSettingsScreen(
            viewModel = viewModel,
            settings = settings,
            onBack = { currentCategory = null },
        )

        SettingsCategory.GESTURES_AND_PERMISSIONS -> GesturesAndPermissionsSettingsScreen(
            viewModel = viewModel,
            settings = settings,
            onBack = { currentCategory = null },
        )

        SettingsCategory.BACKUP_AND_UPDATES -> BackupAndUpdatesSettingsScreen(
            viewModel = viewModel,
            onBack = { currentCategory = null },
        )

        SettingsCategory.ABOUT -> AboutTypewaySettingsScreen(
            viewModel = viewModel,
            onBack = { currentCategory = null },
        )
    }
}
