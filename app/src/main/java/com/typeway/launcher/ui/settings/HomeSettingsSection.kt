package com.typeway.launcher.ui.settings

import android.appwidget.AppWidgetManager
import android.os.Build
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.AToZRailSide
import com.typeway.launcher.data.AToZRailSize
import com.typeway.launcher.data.AToZTopStripMode
import com.typeway.launcher.data.FavoritesDisplayMode
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.media.NotificationAccess
import com.typeway.launcher.permissions.DeviceStatus
import com.typeway.launcher.ui.home.WidgetStackHeightControl
import com.typeway.launcher.update.UpdateInstallState
import com.typeway.launcher.update.UpdateState
import kotlin.math.roundToInt


/** Banner shown only when Typeway is not currently the default home app. */
@Composable
fun DefaultLauncherBanner(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var isDefault by remember { mutableStateOf(DeviceStatus.isDefaultLauncher(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isDefault = DeviceStatus.isDefaultLauncher(context)
    }

    AnimatedVisibility(
        visible = !isDefault,
        modifier = modifier,
        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
        exit = fadeOut(tween(120)) + shrinkVertically(tween(180)),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.default_launcher_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = stringResource(R.string.default_launcher_summary),
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.size(10.dp))
                FilledTonalButton(
                    onClick = { DeviceStatus.openHomeSettings(context) },
                ) {
                    Text(text = stringResource(R.string.default_launcher_button))
                }
            }
        }
    }
}

/** Home Screen & Favorites controls + Widgets management card. */
@Composable
fun HomeAndWidgetsSettingsSection(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()
    val iconPacksLoading by viewModel.iconPacksLoading.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val packageManager = context.packageManager
    val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }
    val pinnedCount = favorites.sortedItems.size

    var showIconPackPicker by remember { mutableStateOf(false) }
    var showNowPlayingPermissionDialog by remember { mutableStateOf(false) }
    var pendingNowPlayingEnable by remember { mutableStateOf(false) }
    var notificationAccess by remember { mutableStateOf(viewModel.hasNotificationAccess()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val granted = viewModel.hasNotificationAccess()
        notificationAccess = granted
        if (pendingNowPlayingEnable) {
            if (granted) {
                viewModel.setNowPlayingEnabled(true)
            }
            pendingNowPlayingEnable = false
        }
    }

    val selectedIconPackSummary = when {
        settings.iconPackPackage == null -> stringResource(R.string.icon_pack_system_default)
        else -> iconPacks.firstOrNull { it.packageName == settings.iconPackPackage }?.label
            ?: settings.iconPackPackage
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SettingsCard {
            SettingsToggleRow(
                title = stringResource(R.string.settings_show_at_a_glance_title),
                description = stringResource(R.string.settings_show_at_a_glance_summary),
                checked = settings.showAtAGlance,
                onCheckedChange = viewModel::setShowAtAGlance,
            )

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_now_playing_title),
                description = stringResource(R.string.settings_now_playing_summary),
                checked = settings.nowPlayingEnabled,
                onCheckedChange = { checked ->
                    if (!checked) {
                        pendingNowPlayingEnable = false
                        viewModel.setNowPlayingEnabled(false)
                    } else if (notificationAccess || viewModel.hasNotificationAccess()) {
                        notificationAccess = true
                        viewModel.setNowPlayingEnabled(true)
                    } else {
                        pendingNowPlayingEnable = true
                        showNowPlayingPermissionDialog = true
                    }
                },
            )

            SettingsDivider()

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_wallpaper_scrim_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            R.string.wallpaper_scrim_value,
                            (settings.wallpaperScrimAlpha * 100f).roundToInt(),
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = stringResource(R.string.settings_wallpaper_scrim_summary, 0),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Slider(
                    value = settings.wallpaperScrimAlpha.coerceIn(
                        UserSettings.MIN_WALLPAPER_SCRIM_ALPHA,
                        UserSettings.MAX_WALLPAPER_SCRIM_ALPHA,
                    ),
                    onValueChange = { raw ->
                        val snapped = (raw.coerceIn(0f, UserSettings.MAX_WALLPAPER_SCRIM_ALPHA) * 100f).roundToInt() / 100f
                        if (snapped != settings.wallpaperScrimAlpha) {
                            viewModel.setWallpaperScrimAlpha(snapped)
                        }
                    },
                    valueRange = UserSettings.MIN_WALLPAPER_SCRIM_ALPHA..UserSettings.MAX_WALLPAPER_SCRIM_ALPHA,
                    steps = 6,
                )
            }

            SettingsDivider()

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_favorites_style_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_favorites_style_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsChoiceChip(
                        label = stringResource(R.string.favorites_style_icons),
                        selected = settings.favoritesDisplayMode == FavoritesDisplayMode.ICONS_WITH_LABELS,
                        onClick = { viewModel.setFavoritesDisplayMode(FavoritesDisplayMode.ICONS_WITH_LABELS) },
                        modifier = Modifier.weight(1f),
                    )
                    SettingsChoiceChip(
                        label = stringResource(R.string.favorites_style_pills),
                        selected = settings.favoritesDisplayMode == FavoritesDisplayMode.COMPACT_PILLS,
                        onClick = { viewModel.setFavoritesDisplayMode(FavoritesDisplayMode.COMPACT_PILLS) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SettingsDivider()

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_favorite_icon_size_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            R.string.favorite_icon_size_value,
                            settings.favoriteIconSizeDp,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = stringResource(R.string.settings_favorite_icon_size_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Slider(
                    value = settings.favoriteIconSizeDp.toFloat().coerceIn(
                        UserSettings.MIN_FAVORITE_ICON_SIZE_DP.toFloat(),
                        UserSettings.MAX_FAVORITE_ICON_SIZE_DP.toFloat(),
                    ),
                    onValueChange = { raw ->
                        val snapped = raw.roundToInt().coerceIn(
                            UserSettings.MIN_FAVORITE_ICON_SIZE_DP,
                            UserSettings.MAX_FAVORITE_ICON_SIZE_DP,
                        )
                        if (snapped != settings.favoriteIconSizeDp) {
                            viewModel.setFavoriteIconSizeDp(snapped)
                        }
                    },
                    valueRange = UserSettings.MIN_FAVORITE_ICON_SIZE_DP.toFloat()..
                        UserSettings.MAX_FAVORITE_ICON_SIZE_DP.toFloat(),
                    steps = UserSettings.MAX_FAVORITE_ICON_SIZE_DP - UserSettings.MIN_FAVORITE_ICON_SIZE_DP - 1,
                )
            }

            SettingsDivider()

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_favorite_columns_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_favorite_columns_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (columns in UserSettings.MIN_FAVORITE_COLUMNS..UserSettings.MAX_FAVORITE_COLUMNS) {
                        SettingsChoiceChip(
                            label = columns.toString(),
                            selected = settings.favoriteColumns == columns,
                            onClick = { viewModel.setFavoriteColumns(columns) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            SettingsDivider()

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_favorites_rows_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_favorites_rows_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsChoiceChip(
                        label = stringResource(R.string.favorites_rows_one),
                        selected = settings.favoritesRowCount == 1,
                        onClick = { viewModel.setFavoritesRowCount(1) },
                        modifier = Modifier.weight(1f),
                    )
                    SettingsChoiceChip(
                        label = stringResource(R.string.favorites_rows_two),
                        selected = settings.favoritesRowCount == 2,
                        onClick = { viewModel.setFavoritesRowCount(2) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_show_favorite_labels_title),
                description = stringResource(R.string.settings_show_favorite_labels_summary),
                checked = settings.showFavoriteLabels,
                onCheckedChange = viewModel::setShowFavoriteLabels,
            )

            SettingsDivider()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SettingsToggleRow(
                    title = stringResource(R.string.settings_themed_icons_title),
                    description = stringResource(R.string.settings_themed_icons_summary),
                    checked = settings.themedIconsEnabled,
                    onCheckedChange = viewModel::setThemedIconsEnabled,
                )
            } else {
                Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_themed_icons_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.settings_themed_icons_requires_android13),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }

            SettingsDivider()

            SettingsActionRow(
                icon = Icons.Filled.Palette,
                title = stringResource(R.string.icon_pack_title),
                summary = stringResource(R.string.icon_pack_summary, selectedIconPackSummary),
                onClick = {
                    viewModel.refreshIconPacks()
                    showIconPackPicker = true
                },
            )

            SettingsDivider()

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_a_to_z_top_strip_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_a_to_z_top_strip_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AToZTopStripMode.entries.forEach { mode ->
                        val labelRes = when (mode) {
                            AToZTopStripMode.RECENTLY_INSTALLED -> R.string.a_to_z_strip_recent
                            AToZTopStripMode.MOST_USED -> R.string.a_to_z_strip_most_used
                            AToZTopStripMode.OFF -> R.string.a_to_z_strip_off
                        }
                        SettingsChoiceChip(
                            label = stringResource(labelRes),
                            selected = settings.aToZTopStripMode == mode,
                            onClick = { viewModel.setAToZTopStripMode(mode) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            SettingsDivider()

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_a_to_z_rail_size_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_a_to_z_rail_size_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsChoiceChip(
                        label = stringResource(R.string.a_to_z_rail_size_standard),
                        selected = settings.aToZRailSize == AToZRailSize.STANDARD,
                        onClick = { viewModel.setAToZRailSize(AToZRailSize.STANDARD) },
                        modifier = Modifier.weight(1f),
                    )
                    SettingsChoiceChip(
                        label = stringResource(R.string.a_to_z_rail_size_large),
                        selected = settings.aToZRailSize == AToZRailSize.LARGE,
                        onClick = { viewModel.setAToZRailSize(AToZRailSize.LARGE) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SettingsDivider()

            Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp)) {
                Text(
                    text = stringResource(R.string.settings_a_to_z_rail_side_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_a_to_z_rail_side_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsChoiceChip(
                        label = stringResource(R.string.a_to_z_rail_side_right),
                        selected = settings.aToZRailSide == AToZRailSide.RIGHT,
                        onClick = { viewModel.setAToZRailSide(AToZRailSide.RIGHT) },
                        modifier = Modifier.weight(1f),
                    )
                    SettingsChoiceChip(
                        label = stringResource(R.string.a_to_z_rail_side_left),
                        selected = settings.aToZRailSide == AToZRailSide.LEFT,
                        onClick = { viewModel.setAToZRailSide(AToZRailSide.LEFT) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SettingsDivider()

            SettingsActionRow(
                icon = Icons.Filled.Folder,
                title = stringResource(R.string.settings_manage_favorites_title),
                summary = if (pinnedCount == 0) {
                    stringResource(R.string.favorites_manager_empty_short)
                } else {
                    pluralStringResource(R.plurals.favorites_count, pinnedCount, pinnedCount)
                },
                onClick = viewModel::openFavoritesManager,
            )
        }

        // Widgets management card (part of Home Screen settings; also reachable via the Home guide).
        SettingsCard {
            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Widgets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_widgets_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_widgets_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.size(10.dp))

                WidgetStackHeightControl(
                    height = settings.widgetStackHeight,
                    onHeightChange = viewModel::setWidgetStackHeight,
                )

                Spacer(modifier = Modifier.size(8.dp))

                if (settings.widgets.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_widgets_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                    )
                } else {
                    settings.widgets.forEachIndexed { index, slot ->
                        if (index > 0) SettingsDivider()
                        val info = remember(slot.appWidgetId) {
                            runCatching { appWidgetManager.getAppWidgetInfo(slot.appWidgetId) }.getOrNull()
                        }
                        val resolvedLabel = info?.let {
                            runCatching { it.loadLabel(packageManager).toString() }.getOrNull()
                        }?.trim()?.takeIf { it.isNotEmpty() }
                        val fallbackLabel = stringResource(R.string.widget_unknown_label, slot.appWidgetId)

                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = resolvedLabel ?: fallbackLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { viewModel.moveWidgetSlot(slot.appWidgetId, -1) },
                                enabled = index > 0,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.action_move_left),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = { viewModel.moveWidgetSlot(slot.appWidgetId, 1) },
                                enabled = index < settings.widgets.lastIndex,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.action_move_right),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(onClick = { viewModel.removeWidgetSlot(slot.appWidgetId) }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = stringResource(R.string.widget_remove),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.size(8.dp))
                Button(
                    onClick = { onAddWidget(null) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.settings_add_widget))
                }
            }
        }
    }

    if (showIconPackPicker) {
        IconPackPickerSheet(
            packs = iconPacks,
            loading = iconPacksLoading,
            selectedPackage = settings.iconPackPackage,
            onSelect = { packageName ->
                viewModel.setIconPackPackage(packageName)
                showIconPackPicker = false
            },
            onDismiss = { showIconPackPicker = false },
        )
    }

    if (showNowPlayingPermissionDialog) {
        AlertDialog(
            onDismissRequest = {
                showNowPlayingPermissionDialog = false
                pendingNowPlayingEnable = false
            },
            title = { Text(text = stringResource(R.string.now_playing_permission_title)) },
            text = { Text(text = stringResource(R.string.now_playing_privacy_note)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNowPlayingPermissionDialog = false
                        NotificationAccess.openSettings(context)
                    },
                ) {
                    Text(text = stringResource(R.string.now_playing_open_settings))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNowPlayingPermissionDialog = false
                        pendingNowPlayingEnable = false
                    },
                ) {
                    Text(text = stringResource(R.string.cancel))
                }
            },
        )
    }
}

/** Clock target app picker section. */
@Composable
fun ClockSettingsSection(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    var showAppPicker by remember { mutableStateOf(false) }
    val summary = settings.clockAppPackage?.let { pkg ->
        apps.firstOrNull { it.packageName == pkg }?.label ?: pkg
    } ?: stringResource(R.string.clock_app_default_summary)

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsCard {
            SettingsActionRow(
                icon = Icons.Filled.Alarm,
                title = stringResource(R.string.clock_app_title),
                summary = summary,
                onClick = { showAppPicker = true },
            )
        }
    }

    if (showAppPicker) {
        AppPickerSheet(
            title = stringResource(R.string.clock_app_picker_title),
            apps = apps,
            selectedPackage = settings.clockAppPackage,
            allowDefault = true,
            defaultTitle = stringResource(R.string.app_target_default),
            defaultSubtitle = stringResource(R.string.clock_app_default_summary),
            defaultIcon = Icons.Filled.Alarm,
            onSelectPackage = { packageName ->
                viewModel.setClockAppPackage(packageName)
                showAppPicker = false
            },
            onDismiss = { showAppPicker = false },
        )
    }
}

private fun installedVersionName(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrNull()?.takeIf { it.isNotBlank() } ?: "0.8.0"

/** Manual GitHub release updater (checks only when the user taps the button). */
@Composable
fun UpdatesSettingsSection(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val state by viewModel.updateState.collectAsStateWithLifecycle()
    val installState by viewModel.updateInstallState.collectAsStateWithLifecycle()
    val currentVersion = remember(context) { installedVersionName(context) }

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsCard {
            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.updates_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.updates_current_version, currentVersion),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.size(10.dp))

                when (val updateState = state) {
                    UpdateState.Idle -> Unit
                    UpdateState.Checking -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.updates_checking),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    is UpdateState.UpToDate -> {
                        Text(
                            text = stringResource(R.string.updates_up_to_date, updateState.latestVersion),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    is UpdateState.UpdateAvailable -> {
                        Text(
                            text = stringResource(
                                R.string.updates_available,
                                updateState.latestVersion,
                                updateState.currentVersion,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.size(8.dp))

                        val openReleasePage = {
                            runCatching { uriHandler.openUri(updateState.releaseUrl) }
                            Unit
                        }
                        val hasInstallableApk = !updateState.apkDownloadUrl.isNullOrBlank()
                        if (hasInstallableApk) {
                            Button(
                                onClick = { viewModel.downloadAndInstallUpdate() },
                                enabled = installState != UpdateInstallState.Downloading,
                            ) {
                                if (installState == UpdateInstallState.Downloading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = stringResource(R.string.updates_downloading))
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(
                                            if (installState == UpdateInstallState.PermissionRequired) {
                                                R.string.updates_open_permission_button
                                            } else {
                                                R.string.updates_install_button
                                            },
                                        ),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.size(6.dp))
                            OutlinedButton(onClick = openReleasePage) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.updates_open_release))
                            }
                            when (installState) {
                                UpdateInstallState.PermissionRequired -> {
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = stringResource(R.string.updates_permission_required),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }

                                UpdateInstallState.InstallerLaunched -> {
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = stringResource(R.string.updates_installer_launched),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }

                                UpdateInstallState.Failed, UpdateInstallState.NoApkAsset -> {
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = stringResource(
                                            if (installState == UpdateInstallState.NoApkAsset) {
                                                R.string.updates_no_apk_asset
                                            } else {
                                                R.string.updates_install_failed
                                            },
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }

                                UpdateInstallState.Idle, UpdateInstallState.Downloading -> Unit
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.updates_no_apk_asset),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Button(onClick = openReleasePage) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(R.string.updates_open_release))
                            }
                        }
                    }

                    UpdateState.Failed -> {
                        Text(
                            text = stringResource(R.string.updates_failed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                Spacer(modifier = Modifier.size(10.dp))
                FilledTonalButton(
                    onClick = { viewModel.checkForUpdates() },
                    enabled = state != UpdateState.Checking,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.updates_check_button))
                }
            }
        }
    }
}
