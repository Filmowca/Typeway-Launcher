package com.typeway.launcher.ui.settings

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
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
import com.typeway.launcher.BuildConfig
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.AToZRailSide
import com.typeway.launcher.data.AToZRailSize
import com.typeway.launcher.data.AToZTopStripMode
import com.typeway.launcher.data.FavoritesDisplayMode
import com.typeway.launcher.data.NotificationBadgeStyle
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.media.NotificationAccess
import com.typeway.launcher.permissions.DeviceStatus
import com.typeway.launcher.ui.home.labelRes
import com.typeway.launcher.update.UpdateInstallState
import com.typeway.launcher.update.UpdateState
import com.typeway.launcher.widget.WidgetSizePreset
import com.typeway.launcher.widget.WidgetStackHeight
import com.typeway.launcher.widget.WidgetStackPlacement
import com.typeway.launcher.widget.resolveWidgetHeightDp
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
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = stringResource(R.string.default_launcher_summary),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.size(10.dp))
                FilledTonalButton(onClick = { DeviceStatus.openHomeSettings(context) }) {
                    Text(text = stringResource(R.string.default_launcher_button))
                }
            }
        }
    }
}

/** Label for each per-widget height preset chip. */
private fun widgetSizePresetLabelRes(preset: WidgetSizePreset): Int = when (preset) {
    WidgetSizePreset.COMPACT -> R.string.widget_size_compact
    WidgetSizePreset.MEDIUM -> R.string.widget_size_medium
    WidgetSizePreset.LARGE -> R.string.widget_size_large
    WidgetSizePreset.EXTRA_LARGE -> R.string.widget_size_xl
}

@Composable
private fun WidgetSizeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 36.dp),
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        border = if (selected) {
            null
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Label for the unified Home panel placement setting. */
internal fun widgetPlacementLabelRes(placement: WidgetStackPlacement): Int = when (placement) {
    WidgetStackPlacement.ABOVE_FAVORITES -> R.string.widget_placement_above_favorites
    WidgetStackPlacement.BELOW_FAVORITES -> R.string.widget_placement_below_favorites
}

/** Home Screen, At a Glance, Now Playing, wallpaper dim and Favorites controls. */
@Composable
fun HomeAndWidgetsSettingsSection(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val pinnedCount = favorites.sortedItems.size

    var showNowPlayingPermissionDialog by remember { mutableStateOf(false) }
    var pendingNowPlayingEnable by remember { mutableStateOf(false) }
    var pendingBadgesEnable by remember { mutableStateOf(false) }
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
        if (pendingBadgesEnable) {
            if (granted) {
                viewModel.setNotificationBadgesEnabled(true)
            }
            pendingBadgesEnable = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SettingsGroupCard {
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

            SettingsToggleRow(
                title = stringResource(R.string.settings_notification_badges_title),
                description = stringResource(R.string.settings_notification_badges_summary),
                checked = settings.notificationBadgesEnabled && notificationAccess,
                onCheckedChange = { checked ->
                    if (!checked) {
                        pendingBadgesEnable = false
                        viewModel.setNotificationBadgesEnabled(false)
                    } else if (notificationAccess || viewModel.hasNotificationAccess()) {
                        notificationAccess = true
                        viewModel.setNotificationBadgesEnabled(true)
                    } else {
                        pendingBadgesEnable = true
                        showNowPlayingPermissionDialog = true
                    }
                },
            )

            if (settings.notificationBadgesEnabled && notificationAccess) {
                SettingsDivider()
                SettingsChoiceSetting(
                    title = stringResource(R.string.settings_notification_badge_style_title),
                    description = stringResource(R.string.settings_notification_badge_style_summary),
                    options = NotificationBadgeStyle.entries,
                    selected = settings.notificationBadgeStyle,
                    onSelect = viewModel::setNotificationBadgeStyle,
                    columns = 2,
                    label = {
                        stringResource(
                            when (it) {
                                NotificationBadgeStyle.DOT -> R.string.notification_badge_style_dot
                                NotificationBadgeStyle.COUNT -> R.string.notification_badge_style_count
                            },
                        )
                    },
                )
            }

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_lock_home_rotation_title),
                description = stringResource(R.string.settings_lock_home_rotation_summary),
                checked = settings.lockHomeRotation,
                onCheckedChange = viewModel::setLockHomeRotation,
            )

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_adaptive_layout_title),
                description = stringResource(R.string.settings_adaptive_layout_summary),
                checked = settings.adaptiveLayoutEnabled,
                onCheckedChange = viewModel::setAdaptiveLayoutEnabled,
            )

            SettingsDivider()

            SettingsSliderRow(
                title = stringResource(R.string.settings_wallpaper_scrim_title),
                description = stringResource(R.string.settings_wallpaper_scrim_summary, 0),
                valueText = stringResource(
                    R.string.wallpaper_scrim_value,
                    (settings.wallpaperScrimAlpha * 100f).roundToInt(),
                ),
                value = settings.wallpaperScrimAlpha,
                onValueChange = { raw ->
                    val snapped = (raw.coerceIn(0f, UserSettings.MAX_WALLPAPER_SCRIM_ALPHA) * 100f)
                        .roundToInt() / 100f
                    if (snapped != settings.wallpaperScrimAlpha) {
                        viewModel.setWallpaperScrimAlpha(snapped)
                    }
                },
                valueRange = UserSettings.MIN_WALLPAPER_SCRIM_ALPHA..UserSettings.MAX_WALLPAPER_SCRIM_ALPHA,
                steps = 6,
            )
        }

        SettingsGroupCard {
            SettingsChoiceSetting(
                title = stringResource(R.string.settings_favorites_style_title),
                description = stringResource(R.string.settings_favorites_style_summary),
                options = FavoritesDisplayMode.entries,
                selected = settings.favoritesDisplayMode,
                onSelect = viewModel::setFavoritesDisplayMode,
                columns = 2,
                label = {
                    stringResource(
                        when (it) {
                            FavoritesDisplayMode.ICONS_WITH_LABELS -> R.string.favorites_style_icons
                            FavoritesDisplayMode.COMPACT_PILLS -> R.string.favorites_style_pills
                        },
                    )
                },
            )

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_notification_badges_title),
                description = stringResource(R.string.settings_notification_badges_summary),
                checked = settings.notificationBadgesEnabled && notificationAccess,
                onCheckedChange = { checked ->
                    if (!checked) {
                        pendingBadgesEnable = false
                        viewModel.setNotificationBadgesEnabled(false)
                    } else if (notificationAccess || viewModel.hasNotificationAccess()) {
                        notificationAccess = true
                        viewModel.setNotificationBadgesEnabled(true)
                    } else {
                        pendingBadgesEnable = true
                        showNowPlayingPermissionDialog = true
                    }
                },
            )

            if (settings.notificationBadgesEnabled && notificationAccess) {
                SettingsDivider()
                SettingsChoiceSetting(
                    title = stringResource(R.string.settings_notification_badge_style_title),
                    description = stringResource(R.string.settings_notification_badge_style_summary),
                    options = NotificationBadgeStyle.entries,
                    selected = settings.notificationBadgeStyle,
                    onSelect = viewModel::setNotificationBadgeStyle,
                    columns = 2,
                    label = {
                        stringResource(
                            when (it) {
                                NotificationBadgeStyle.DOT -> R.string.notification_badge_style_dot
                                NotificationBadgeStyle.COUNT -> R.string.notification_badge_style_count
                            },
                        )
                    },
                )
            }

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_lock_home_rotation_title),
                description = stringResource(R.string.settings_lock_home_rotation_summary),
                checked = settings.lockHomeRotation,
                onCheckedChange = viewModel::setLockHomeRotation,
            )

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_adaptive_layout_title),
                description = stringResource(R.string.settings_adaptive_layout_summary),
                checked = settings.adaptiveLayoutEnabled,
                onCheckedChange = viewModel::setAdaptiveLayoutEnabled,
            )

            SettingsDivider()

            SettingsSliderRow(
                title = stringResource(R.string.settings_favorite_icon_size_title),
                description = stringResource(R.string.settings_favorite_icon_size_summary),
                valueText = stringResource(R.string.favorite_icon_size_value, settings.favoriteIconSizeDp),
                value = settings.favoriteIconSizeDp.toFloat(),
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

            SettingsDivider()

            SettingsChoiceSetting(
                title = stringResource(R.string.settings_favorite_columns_title),
                description = stringResource(R.string.settings_favorite_columns_summary),
                options = (UserSettings.MIN_FAVORITE_COLUMNS..UserSettings.MAX_FAVORITE_COLUMNS).toList(),
                selected = settings.favoriteColumns,
                onSelect = viewModel::setFavoriteColumns,
                columns = 3,
                label = { it.toString() },
            )

            SettingsDivider()

            SettingsChoiceSetting(
                title = stringResource(R.string.settings_favorites_rows_title),
                description = stringResource(R.string.settings_favorites_rows_summary),
                options = (UserSettings.MIN_FAVORITE_ROWS..UserSettings.MAX_FAVORITE_ROWS).toList(),
                selected = settings.favoritesRowCount,
                onSelect = viewModel::setFavoritesRowCount,
                columns = 2,
                label = {
                    stringResource(if (it == 1) R.string.favorites_rows_one else R.string.favorites_rows_two)
                },
            )

            SettingsDivider()

            SettingsToggleRow(
                title = stringResource(R.string.settings_show_favorite_labels_title),
                description = stringResource(R.string.settings_show_favorite_labels_summary),
                checked = settings.showFavoriteLabels,
                onCheckedChange = viewModel::setShowFavoriteLabels,
            )

            SettingsDivider()

            SettingsValueRow(
                icon = Icons.Filled.Folder,
                title = stringResource(R.string.settings_manage_favorites_title),
                subtitle = if (pinnedCount == 0) {
                    stringResource(R.string.favorites_manager_empty_short)
                } else {
                    pluralStringResource(R.plurals.favorites_count, pinnedCount, pinnedCount)
                },
                onClick = viewModel::openFavoritesManager,
            )
        }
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

/** Widget Stack manager: stack height, order/remove and add widget. */
@Composable
fun WidgetsSettingsCard(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val packageManager = context.packageManager
    val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }

    SettingsGroupCard(modifier = modifier) {
        SettingsValueRow(
            icon = Icons.Filled.Widgets,
            title = stringResource(R.string.settings_widgets_title),
            subtitle = stringResource(R.string.settings_widgets_summary),
        )
        SettingsDivider(inset = 56.dp)

        SettingsChoiceSetting(
            title = stringResource(R.string.settings_widget_stack_height_title),
            description = stringResource(R.string.settings_widget_stack_height_summary),
            options = WidgetStackHeight.entries,
            selected = settings.widgetStackHeight,
            onSelect = viewModel::setWidgetStackHeight,
            columns = 3,
            label = { stringResource(it.labelRes()) },
        )

        SettingsDivider()

        SettingsChoiceSetting(
            title = stringResource(R.string.settings_widget_stack_placement_title),
            description = stringResource(R.string.settings_widget_stack_placement_summary),
            options = WidgetStackPlacement.entries,
            selected = settings.widgetStackPlacement,
            onSelect = viewModel::setWidgetStackPlacement,
            columns = 2,
            label = { stringResource(widgetPlacementLabelRes(it)) },
        )

        SettingsDivider()

        SettingsToggleRow(
            title = stringResource(R.string.settings_quick_notes_panel_title),
            description = stringResource(R.string.settings_quick_notes_panel_summary),
            checked = settings.quickNotesCardInPanel,
            onCheckedChange = viewModel::setQuickNotesCardInPanel,
        )

        SettingsDivider()

        if (settings.widgets.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_widgets_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 2.dp),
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
                val resolvedHeightDp = resolveWidgetHeightDp(slot, settings.widgetStackHeight.heightDp)
                val selectedPreset = WidgetSizePreset.nearestTo(resolvedHeightDp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = resolvedLabel ?: fallbackLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(R.string.widget_size_dp, resolvedHeightDp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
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
                    Spacer(modifier = Modifier.size(2.dp))
                    Text(
                        text = stringResource(R.string.settings_widget_size_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        WidgetSizePreset.entries.forEach { preset ->
                            WidgetSizeChip(
                                label = stringResource(widgetSizePresetLabelRes(preset)),
                                selected = selectedPreset == preset,
                                onClick = { viewModel.setWidgetHeightDp(slot.appWidgetId, preset.heightDp) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        SettingsDivider()

        Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 2.dp)) {
            Button(
                onClick = { onAddWidget(null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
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

/** App List (A–Z) drawer options: top strip, rail touch zone and rail side. */
@Composable
fun AtoZDrowerSettingsCard(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    SettingsGroupCard(modifier = modifier) {
        SettingsChoiceSetting(
            title = stringResource(R.string.settings_a_to_z_top_strip_title),
            description = stringResource(R.string.settings_a_to_z_top_strip_summary),
            options = AToZTopStripMode.entries,
            selected = settings.aToZTopStripMode,
            onSelect = viewModel::setAToZTopStripMode,
            columns = 1,
            label = {
                stringResource(
                    when (it) {
                        AToZTopStripMode.RECENTLY_INSTALLED -> R.string.a_to_z_strip_recent
                        AToZTopStripMode.MOST_USED -> R.string.a_to_z_strip_most_used
                        AToZTopStripMode.OFF -> R.string.a_to_z_strip_off
                    },
                )
            },
        )

        SettingsDivider()

        SettingsChoiceSetting(
            title = stringResource(R.string.settings_a_to_z_rail_size_title),
            description = stringResource(R.string.settings_a_to_z_rail_size_summary),
            options = AToZRailSize.entries,
            selected = settings.aToZRailSize,
            onSelect = viewModel::setAToZRailSize,
            columns = 2,
            label = {
                stringResource(
                    when (it) {
                        AToZRailSize.STANDARD -> R.string.a_to_z_rail_size_standard
                        AToZRailSize.LARGE -> R.string.a_to_z_rail_size_large
                    },
                )
            },
        )

        SettingsDivider()

        SettingsChoiceSetting(
            title = stringResource(R.string.settings_a_to_z_rail_side_title),
            description = stringResource(R.string.settings_a_to_z_rail_side_summary),
            options = AToZRailSide.entries,
            selected = settings.aToZRailSide,
            onSelect = viewModel::setAToZRailSide,
            columns = 2,
            label = {
                stringResource(
                    when (it) {
                        AToZRailSide.RIGHT -> R.string.a_to_z_rail_side_right
                        AToZRailSide.LEFT -> R.string.a_to_z_rail_side_left
                    },
                )
            },
        )

        SettingsDivider()

        SettingsToggleRow(
            title = stringResource(R.string.settings_a_to_z_category_bar_title),
            description = stringResource(R.string.settings_a_to_z_category_bar_summary),
            checked = settings.aToZCategoryBarEnabled,
            onCheckedChange = viewModel::setAToZCategoryBarEnabled,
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
        SettingsGroupCard {
            SettingsValueRow(
                icon = Icons.Filled.Alarm,
                title = stringResource(R.string.clock_app_title),
                subtitle = summary,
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

/** Installed app versionName with a defensive fallback matching BuildConfig.VERSION_NAME. */
fun installedAppVersionName(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrNull()?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME

/** Installed app versionCode (API 28+ longVersionCode, legacy fallback). */
@Suppress("DEPRECATION")
fun installedAppVersionCode(context: Context): Int = runCatching {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
        info.longVersionCode.toInt()
    } else {
        info.versionCode
    }
}.getOrDefault(BuildConfig.VERSION_CODE)

/** Manual GitHub release updater (checks only when the user taps the button). */
@Composable
fun UpdatesSettingsSection(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    if (!BuildConfig.ENABLE_IN_APP_UPDATER) return
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val state by viewModel.updateState.collectAsStateWithLifecycle()
    val installState by viewModel.updateInstallState.collectAsStateWithLifecycle()
    val currentVersion = remember(context) { installedAppVersionName(context) }

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsGroupCard {
            Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SettingsLeadingIcon(icon = Icons.Filled.Download)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.updates_title),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.updates_current_version, currentVersion),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SettingsValueBadge(text = "v$currentVersion")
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
                                shape = RoundedCornerShape(50),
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
                            OutlinedButton(onClick = openReleasePage, shape = RoundedCornerShape(50)) {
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
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }

                                UpdateInstallState.InstallerLaunched -> {
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = stringResource(R.string.updates_installer_launched),
                                        style = MaterialTheme.typography.bodyMedium,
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
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }

                                UpdateInstallState.Idle, UpdateInstallState.Downloading -> Unit
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.updates_no_apk_asset),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Button(onClick = openReleasePage, shape = RoundedCornerShape(50)) {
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
                    shape = RoundedCornerShape(50),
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
