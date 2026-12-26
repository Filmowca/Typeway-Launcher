package com.typeway.launcher.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SwipeUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeway.launcher.R
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.AppEntryKind
import com.typeway.launcher.data.AppShortcut
import com.typeway.launcher.data.BrowserAppInfo
import com.typeway.launcher.data.CustomWebShortcut
import com.typeway.launcher.data.FavoriteFolder
import com.typeway.launcher.data.FavoritesConfig
import com.typeway.launcher.data.FavoritesOps
import com.typeway.launcher.data.WebShortcutUrlUtils
import com.typeway.launcher.service.ActiveAppNotification
import com.typeway.launcher.ui.components.AppIcon

@Composable
private fun SheetHeader(
    title: String,
    subtitle: String?,
    leading: @Composable () -> Unit,
    badgeText: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!badgeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    badge: String? = null,
    highlighted: Boolean = false,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        } else {
            Color.Transparent
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) tint else tint.copy(alpha = 0.38f),
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (highlighted) FontWeight.Medium else FontWeight.Normal,
                color = if (enabled) tint else tint.copy(alpha = 0.38f),
                modifier = Modifier.weight(1f),
            )
            if (!badge.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (highlighted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    contentColor = if (highlighted) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

/** Up to four native App Shortcuts shown at the top of app long-press sheets. */
@Composable
private fun ShortcutsSection(
    shortcuts: List<AppShortcut>,
    loading: Boolean,
    onShortcutClick: (AppShortcut) -> Unit,
    onPinShortcut: ((AppShortcut) -> Unit)? = null,
) {
    when {
        loading -> {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.shortcuts_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
        }

        shortcuts.isNotEmpty() -> {
            Text(
                text = stringResource(R.string.shortcuts_section_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
            shortcuts.forEach { shortcut ->
                ShortcutActionRow(
                    shortcut = shortcut,
                    onClick = { onShortcutClick(shortcut) },
                    onPinClick = onPinShortcut?.let { pin -> { pin(shortcut) } },
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
        }

        else -> HorizontalDivider(
            modifier = Modifier.padding(vertical = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        )
    }
}

@Composable
private fun ShortcutActionRow(
    shortcut: AppShortcut,
    onClick: () -> Unit,
    onPinClick: (() -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(
                bitmap = shortcut.icon,
                label = shortcut.shortLabel,
                size = 28.dp,
                cornerPercent = 30,
                fallbackTextSize = 11.sp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = shortcut.shortLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!shortcut.longLabel.isNullOrBlank()) {
                    Text(
                        text = shortcut.longLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (onPinClick != null) {
                IconButton(
                    onClick = onPinClick,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = stringResource(R.string.pin_shortcut_to_favorites_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

private fun resolveAppSheetSubtitle(app: AppEntry, shortcutSubtitle: String): String = when (app.kind) {
    AppEntryKind.APP -> app.packageName
    AppEntryKind.PINNED_SHORTCUT -> if (app.packageName.isNotBlank()) {
        "$shortcutSubtitle • ${app.packageName}"
    } else {
        shortcutSubtitle
    }

    AppEntryKind.WEB_SHORTCUT -> app.webUrl?.let(WebShortcutUrlUtils::extractDisplayHost)
        ?.takeIf { it.isNotEmpty() }
        ?: shortcutSubtitle
}

/** Compact in-memory notification preview + dismiss rows inside app long-press sheets. */
@Composable
private fun NotificationsPreviewSection(
    notifications: List<ActiveAppNotification>,
    onOpenNotification: (ActiveAppNotification) -> Unit,
    onDismissNotification: (String) -> Unit,
) {
    if (notifications.isEmpty()) return
    Text(
        text = stringResource(R.string.notifications_preview_section_label, notifications.size),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    )
    notifications.take(3).forEach { notif ->
        Surface(
            onClick = { onOpenNotification(notif) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (notif.title.isNotBlank()) {
                        Text(
                            text = notif.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (notif.text.isNotBlank()) {
                        Text(
                            text = notif.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = { onDismissNotification(notif.key) },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.notification_dismiss_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}

/** Long-press menu for an app or shortcut from search results, folders, or the A–Z drawer. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenuSheet(
    app: AppEntry,
    isFavorite: Boolean,
    shortcuts: List<AppShortcut>,
    shortcutsLoading: Boolean,
    onShortcutClick: (AppShortcut) -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToFolder: () -> Unit,
    onEditAliases: () -> Unit,
    onHideApp: () -> Unit,
    onAppInfo: (() -> Unit)?,
    onDismiss: () -> Unit,
    onUninstall: (() -> Unit)? = null,
    onPinShortcut: ((AppShortcut) -> Unit)? = null,
    isUsageReminderActive: Boolean = false,
    onToggleUsageReminder: (() -> Unit)? = null,
    isMindfulDelayActive: Boolean = false,
    onToggleMindfulDelay: (() -> Unit)? = null,
    activeNotifications: List<ActiveAppNotification> = emptyList(),
    onOpenNotification: (ActiveAppNotification) -> Unit = {},
    onDismissNotification: (String) -> Unit = {},
    onRenameApp: (() -> Unit)? = null,
    onPickCustomIcon: (() -> Unit)? = null,
    onEditWebShortcut: (() -> Unit)? = null,
    onRemoveShortcut: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shortcutSubtitle = stringResource(
        when (app.kind) {
            AppEntryKind.WEB_SHORTCUT -> R.string.favorite_kind_web_shortcut
            AppEntryKind.PINNED_SHORTCUT -> R.string.favorite_kind_pinned_shortcut
            AppEntryKind.APP -> R.string.favorite_kind_app
        },
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetHeader(
                title = app.label,
                subtitle = resolveAppSheetSubtitle(app, shortcutSubtitle),
                leading = { AppIcon(app = app, size = 48.dp) },
                badgeText = if (isUsageReminderActive) {
                    stringResource(R.string.usage_reminder_intervals_short)
                } else {
                    null
                },
            )
            if (activeNotifications.isNotEmpty()) {
                NotificationsPreviewSection(
                    notifications = activeNotifications,
                    onOpenNotification = onOpenNotification,
                    onDismissNotification = onDismissNotification,
                )
            }
            if (app.kind == AppEntryKind.APP) {
                ShortcutsSection(
                    shortcuts = shortcuts,
                    loading = shortcutsLoading,
                    onShortcutClick = onShortcutClick,
                    onPinShortcut = onPinShortcut,
                )
            } else {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
            }
            SheetActionRow(
                icon = if (isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                label = stringResource(
                    if (isFavorite) R.string.action_remove_from_favorites else R.string.action_pin_to_favorites,
                ),
                onClick = onToggleFavorite,
                tint = MaterialTheme.colorScheme.primary,
            )
            SheetActionRow(
                icon = Icons.Filled.CreateNewFolder,
                label = stringResource(R.string.action_add_to_folder),
                onClick = onAddToFolder,
            )
            if (onToggleUsageReminder != null) {
                SheetActionRow(
                    icon = Icons.Filled.Timer,
                    label = stringResource(
                        if (isUsageReminderActive) {
                            R.string.action_usage_reminder_disable
                        } else {
                            R.string.action_usage_reminder_enable
                        },
                    ),
                    onClick = onToggleUsageReminder,
                    tint = if (isUsageReminderActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    badge = stringResource(
                        if (isUsageReminderActive) R.string.permission_status_on else R.string.usage_reminder_intervals_short,
                    ),
                    highlighted = isUsageReminderActive,
                )
            }
            if (onToggleMindfulDelay != null) {
                SheetActionRow(
                    icon = Icons.Filled.SelfImprovement,
                    label = stringResource(
                        if (isMindfulDelayActive) {
                            R.string.action_mindful_delay_disable
                        } else {
                            R.string.action_mindful_delay_enable
                        },
                    ),
                    onClick = onToggleMindfulDelay,
                    tint = if (isMindfulDelayActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    badge = if (isMindfulDelayActive) stringResource(R.string.permission_status_on) else null,
                    highlighted = isMindfulDelayActive,
                )
            }
            if (onRenameApp != null) {
                SheetActionRow(
                    icon = Icons.Filled.DriveFileRenameOutline,
                    label = stringResource(R.string.action_rename_app),
                    onClick = onRenameApp,
                )
            }
            if (onPickCustomIcon != null) {
                SheetActionRow(
                    icon = Icons.Filled.Image,
                    label = stringResource(R.string.action_pick_custom_icon),
                    onClick = onPickCustomIcon,
                )
            }
            if (onEditWebShortcut != null) {
                SheetActionRow(
                    icon = Icons.Filled.Edit,
                    label = stringResource(R.string.web_shortcut_edit_action),
                    onClick = onEditWebShortcut,
                )
            }
            SheetActionRow(
                icon = Icons.AutoMirrored.Filled.Label,
                label = stringResource(R.string.action_edit_aliases),
                onClick = onEditAliases,
            )
            SheetActionRow(
                icon = Icons.Filled.VisibilityOff,
                label = stringResource(R.string.action_hide_app),
                onClick = onHideApp,
            )
            if (onAppInfo != null) {
                SheetActionRow(
                    icon = Icons.Filled.Info,
                    label = stringResource(R.string.action_app_info),
                    onClick = onAppInfo,
                )
            }
            if (onRemoveShortcut != null) {
                SheetActionRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = stringResource(R.string.web_shortcut_delete_action),
                    onClick = onRemoveShortcut,
                    tint = MaterialTheme.colorScheme.error,
                )
            }
            if (onUninstall != null) {
                SheetActionRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = stringResource(R.string.action_uninstall),
                    onClick = onUninstall,
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/** Long-press menu for a pinned Favorite App, Shortcut, or Folder on the Home screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoriteItemActionsSheet(
    title: String,
    subtitle: String?,
    leading: @Composable () -> Unit,
    isFolder: Boolean,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onRenameFolder: (() -> Unit)?,
    onEditFolderApps: (() -> Unit)?,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    shortcuts: List<AppShortcut> = emptyList(),
    shortcutsLoading: Boolean = false,
    onShortcutClick: (AppShortcut) -> Unit = {},
    onPinShortcut: ((AppShortcut) -> Unit)? = null,
    onAddToFolder: (() -> Unit)? = null,
    isUsageReminderActive: Boolean = false,
    onToggleUsageReminder: (() -> Unit)? = null,
    isMindfulDelayActive: Boolean = false,
    onToggleMindfulDelay: (() -> Unit)? = null,
    activeNotifications: List<ActiveAppNotification> = emptyList(),
    onOpenNotification: (ActiveAppNotification) -> Unit = {},
    onDismissNotification: (String) -> Unit = {},
    onRenameApp: (() -> Unit)? = null,
    onPickCustomIcon: (() -> Unit)? = null,
    swipeUpActionLabel: String? = null,
    onConfigureSwipeUpAction: (() -> Unit)? = null,
    onEditWebShortcut: (() -> Unit)? = null,
    onEditAliases: (() -> Unit)? = null,
    onHideApp: (() -> Unit)? = null,
    onAppInfo: (() -> Unit)? = null,
    onDeleteShortcutPermanently: (() -> Unit)? = null,
    onUninstall: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetHeader(
                title = title,
                subtitle = subtitle,
                leading = leading,
                badgeText = if (!isFolder && isUsageReminderActive) {
                    stringResource(R.string.usage_reminder_intervals_short)
                } else {
                    null
                },
            )
            if (!isFolder && activeNotifications.isNotEmpty()) {
                NotificationsPreviewSection(
                    notifications = activeNotifications,
                    onOpenNotification = onOpenNotification,
                    onDismissNotification = onDismissNotification,
                )
            }
            if (!isFolder && (shortcutsLoading || shortcuts.isNotEmpty())) {
                ShortcutsSection(
                    shortcuts = shortcuts,
                    loading = shortcutsLoading,
                    onShortcutClick = onShortcutClick,
                    onPinShortcut = onPinShortcut,
                )
            } else {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
            }
            SheetActionRow(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                label = stringResource(R.string.action_move_left),
                onClick = onMoveLeft,
                enabled = canMoveLeft,
            )
            SheetActionRow(
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                label = stringResource(R.string.action_move_right),
                onClick = onMoveRight,
                enabled = canMoveRight,
            )
            if (isFolder && onRenameFolder != null) {
                SheetActionRow(
                    icon = Icons.Filled.DriveFileRenameOutline,
                    label = stringResource(R.string.action_rename_folder),
                    onClick = onRenameFolder,
                )
            }
            if (isFolder && onEditFolderApps != null) {
                SheetActionRow(
                    icon = Icons.Filled.Edit,
                    label = stringResource(R.string.action_edit_folder_apps),
                    onClick = onEditFolderApps,
                )
            }
            if (onConfigureSwipeUpAction != null) {
                SheetActionRow(
                    icon = Icons.Filled.SwipeUp,
                    label = stringResource(R.string.action_favorite_swipe_up),
                    onClick = onConfigureSwipeUpAction,
                    badge = swipeUpActionLabel,
                    highlighted = !swipeUpActionLabel.isNullOrBlank(),
                )
            }
            if (!isFolder) {
                if (onAddToFolder != null) {
                    SheetActionRow(
                        icon = Icons.Filled.CreateNewFolder,
                        label = stringResource(R.string.action_add_to_folder),
                        onClick = onAddToFolder,
                    )
                }
                if (onToggleUsageReminder != null) {
                    SheetActionRow(
                        icon = Icons.Filled.Timer,
                        label = stringResource(
                            if (isUsageReminderActive) {
                                R.string.action_usage_reminder_disable
                            } else {
                                R.string.action_usage_reminder_enable
                            },
                        ),
                        onClick = onToggleUsageReminder,
                        tint = if (isUsageReminderActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        badge = stringResource(
                            if (isUsageReminderActive) R.string.permission_status_on else R.string.usage_reminder_intervals_short,
                        ),
                        highlighted = isUsageReminderActive,
                    )
                }
                if (onToggleMindfulDelay != null) {
                    SheetActionRow(
                        icon = Icons.Filled.SelfImprovement,
                        label = stringResource(
                            if (isMindfulDelayActive) {
                                R.string.action_mindful_delay_disable
                            } else {
                                R.string.action_mindful_delay_enable
                            },
                        ),
                        onClick = onToggleMindfulDelay,
                        tint = if (isMindfulDelayActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        badge = if (isMindfulDelayActive) stringResource(R.string.permission_status_on) else null,
                        highlighted = isMindfulDelayActive,
                    )
                }
                if (onRenameApp != null) {
                    SheetActionRow(
                        icon = Icons.Filled.DriveFileRenameOutline,
                        label = stringResource(R.string.action_rename_app),
                        onClick = onRenameApp,
                    )
                }
                if (onPickCustomIcon != null) {
                    SheetActionRow(
                        icon = Icons.Filled.Image,
                        label = stringResource(R.string.action_pick_custom_icon),
                        onClick = onPickCustomIcon,
                    )
                }
                if (onEditWebShortcut != null) {
                    SheetActionRow(
                        icon = Icons.Filled.Edit,
                        label = stringResource(R.string.web_shortcut_edit_action),
                        onClick = onEditWebShortcut,
                    )
                }
                if (onEditAliases != null) {
                    SheetActionRow(
                        icon = Icons.AutoMirrored.Filled.Label,
                        label = stringResource(R.string.action_edit_aliases),
                        onClick = onEditAliases,
                    )
                }
                if (onHideApp != null) {
                    SheetActionRow(
                        icon = Icons.Filled.VisibilityOff,
                        label = stringResource(R.string.action_hide_app),
                        onClick = onHideApp,
                    )
                }
                if (onAppInfo != null) {
                    SheetActionRow(
                        icon = Icons.Filled.Info,
                        label = stringResource(R.string.action_app_info),
                        onClick = onAppInfo,
                    )
                }
                if (onDeleteShortcutPermanently != null) {
                    SheetActionRow(
                        icon = Icons.Filled.DeleteOutline,
                        label = stringResource(R.string.web_shortcut_delete_action),
                        onClick = onDeleteShortcutPermanently,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
                if (onUninstall != null) {
                    SheetActionRow(
                        icon = Icons.Filled.DeleteOutline,
                        label = stringResource(R.string.action_uninstall),
                        onClick = onUninstall,
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
            SheetActionRow(
                icon = Icons.Filled.DeleteOutline,
                label = stringResource(R.string.action_remove_from_favorites),
                onClick = onRemove,
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/**
 * Dialog for creating or editing a custom browser / web app shortcut (URL, name, target browser,
 * and optional Pin to Favorites toggle).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WebShortcutDialog(
    initialShortcut: CustomWebShortcut? = null,
    installedBrowsers: List<BrowserAppInfo>,
    onSave: (label: String, url: String, browserPackage: String?, pinToFavorites: Boolean) -> Boolean,
    onDismiss: () -> Unit,
) {
    val isEditing = initialShortcut != null
    var label by remember(initialShortcut?.id) { mutableStateOf(initialShortcut?.label.orEmpty()) }
    var url by remember(initialShortcut?.id) { mutableStateOf(initialShortcut?.url.orEmpty()) }
    var selectedBrowser by remember(initialShortcut?.id) {
        mutableStateOf(initialShortcut?.browserPackage)
    }
    var pinToFavorites by remember(initialShortcut?.id) { mutableStateOf(!isEditing) }
    var showUrlError by remember { mutableStateOf(false) }

    val normalizedPreview = remember(url) { WebShortcutUrlUtils.normalizeUrl(url) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    if (isEditing) R.string.web_shortcut_edit_title else R.string.web_shortcut_add_title,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(R.string.web_shortcut_dialog_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        if (showUrlError) showUrlError = false
                    },
                    label = { Text(text = stringResource(R.string.web_shortcut_url_label)) },
                    placeholder = { Text(text = stringResource(R.string.web_shortcut_url_placeholder)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Language, contentDescription = null)
                    },
                    isError = showUrlError,
                    supportingText = if (showUrlError) {
                        { Text(text = stringResource(R.string.web_shortcut_url_invalid)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(text = stringResource(R.string.web_shortcut_name_label)) },
                    placeholder = {
                        val suggested = normalizedPreview?.let { WebShortcutUrlUtils.suggestLabel("", it) }
                            ?: stringResource(R.string.web_shortcut_name_placeholder)
                        Text(text = suggested)
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (installedBrowsers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.web_shortcut_browser_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FilterChip(
                            selected = selectedBrowser == null,
                            onClick = { selectedBrowser = null },
                            label = { Text(text = stringResource(R.string.web_shortcut_browser_default)) },
                        )
                        installedBrowsers.forEach { browser ->
                            FilterChip(
                                selected = selectedBrowser == browser.packageName,
                                onClick = { selectedBrowser = browser.packageName },
                                label = {
                                    Text(
                                        text = browser.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }

                if (!isEditing) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.pin_shortcut_add_to_favorites),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = pinToFavorites,
                            onCheckedChange = { pinToFavorites = it },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val ok = onSave(label, url, selectedBrowser, pinToFavorites)
                    if (!ok) {
                        showUrlError = true
                    }
                },
                enabled = url.trim().isNotEmpty(),
            ) {
                Text(
                    text = stringResource(if (isEditing) R.string.save else R.string.pin_shortcut_confirm),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}

/**
 * Friendly opt-in explanation dialog guiding the user to grant Android's Usage Access so 5, 15,
 * 30, and 60 minute reminders work accurately even when switching apps outside Typeway.
 */
@Composable
fun UsageAccessPermissionDialog(
    onOpenUsageAccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.usage_reminder_permission_dialog_title)) },
        text = {
            Text(
                text = stringResource(R.string.usage_reminder_permission_dialog_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(onClick = onOpenUsageAccess) {
                Text(
                    text = stringResource(R.string.usage_reminder_open_usage_access),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.usage_reminder_later))
            }
        },
    )
}

/**
 * "Add to Folder..." dialog: toggles membership in existing folders and lets the user create a
 * new folder inline with this app already included.
 */
@Composable
fun AddToFolderDialog(
    app: AppEntry,
    favorites: FavoritesConfig,
    onToggleFolder: (String) -> Unit,
    onCreateFolder: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newFolderName by remember { mutableStateOf("") }
    val folders = FavoritesOps.folders(favorites)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.add_to_folder_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(app = app, size = 34.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (folders.isEmpty()) {
                    Text(
                        text = stringResource(R.string.folder_no_folders_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                } else {
                    folders.forEach { folder ->
                        val contains = app.id in folder.appKeys
                        Surface(
                            onClick = { onToggleFolder(folder.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = if (contains) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                Color.Transparent
                            },
                            border = if (contains) null else BorderStroke(
                                width = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Folder,
                                    contentDescription = null,
                                    tint = if (contains) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (contains) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = if (contains) Icons.Filled.Check else Icons.Filled.Add,
                                    contentDescription = stringResource(
                                        if (contains) R.string.cd_remove_from_folder else R.string.cd_add_to_folder,
                                    ),
                                    tint = if (contains) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text(text = stringResource(R.string.folder_new_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        val clean = newFolderName.trim()
                        if (clean.isNotEmpty()) {
                            onCreateFolder(clean)
                            newFolderName = ""
                        }
                    },
                    enabled = newFolderName.trim().isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CreateNewFolder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.folder_create_and_add))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.done))
            }
        },
    )
}

/** Simple single-line text input dialog used for creating/renaming folders. */
@Composable
fun TextInputDialog(
    title: String,
    label: String,
    initialValue: String = "",
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember { mutableStateOf(initialValue) }
    val clean = value.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(text = label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (clean.isNotEmpty()) onConfirm(clean) },
                enabled = clean.isNotEmpty(),
            ) {
                Text(
                    text = confirmLabel,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}

/** Dialog for editing comma-separated custom aliases/tags for an app. */
@Composable
fun EditAliasesDialog(
    app: AppEntry,
    initialAliases: List<String>,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember(app.id) { mutableStateOf(initialAliases.joinToString(", ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.edit_aliases_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(app = app, size = 32.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(text = stringResource(R.string.edit_aliases_label)) },
                    supportingText = { Text(text = stringResource(R.string.edit_aliases_hint)) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(value) }) {
                Text(
                    text = stringResource(R.string.save),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}

/** Bottom sheet used from the Favorites & Folders manager for quick folder management. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderActionsSheet(
    folder: FavoriteFolder,
    onRename: () -> Unit,
    onEditApps: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            SheetHeader(
                title = folder.name,
                subtitle = stringResource(R.string.folder_actions_subtitle, folder.appKeys.size),
                leading = {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                },
            )
            SheetActionRow(
                icon = Icons.Filled.DriveFileRenameOutline,
                label = stringResource(R.string.action_rename_folder),
                onClick = onRename,
            )
            SheetActionRow(
                icon = Icons.Filled.Edit,
                label = stringResource(R.string.action_edit_folder_apps),
                onClick = onEditApps,
            )
            SheetActionRow(
                icon = Icons.Filled.DeleteOutline,
                label = stringResource(R.string.action_remove_from_favorites),
                onClick = onRemove,
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/** Dialog for renaming an app with a custom display label (original name remains searchable). */
@Composable
fun EditAppLabelDialog(
    originalLabel: String,
    currentCustomLabel: String?,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(originalLabel, currentCustomLabel) {
        mutableStateOf(currentCustomLabel ?: originalLabel)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.rename_app_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.rename_app_dialog_hint, originalLabel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(text = stringResource(R.string.rename_app_field_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = text.trim()
                    val custom = if (trimmed.isEmpty() || trimmed == originalLabel) null else trimmed
                    onSave(custom)
                },
            ) {
                Text(text = stringResource(R.string.save), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (currentCustomLabel != null) {
                    TextButton(onClick = { onSave(null) }) {
                        Text(text = stringResource(R.string.rename_app_reset))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        },
    )
}
