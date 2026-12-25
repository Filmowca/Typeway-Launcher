package com.typeway.launcher.ui.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.typeway.launcher.BuildConfig
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.media.NotificationAccess
import com.typeway.launcher.permissions.DeviceStatus
import com.typeway.launcher.search.FilesSearchMode
import com.typeway.launcher.service.AccessibilityStatus
import com.typeway.launcher.update.ApkInstaller
import com.typeway.launcher.usage.UsageStatsAccess

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

/** Live ON/OFF permission & system-status hub with one-tap deep links to system screens. */
@Composable
fun PermissionsStatusSettingsSection(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var defaultLauncher by remember { mutableStateOf(DeviceStatus.isDefaultLauncher(context)) }
    var canInstallUpdates by remember { mutableStateOf(ApkInstaller.canRequestPackageInstalls(context)) }
    var calendarGranted by remember { mutableStateOf(hasPermission(context, Manifest.permission.READ_CALENDAR)) }
    var contactsGranted by remember { mutableStateOf(hasPermission(context, Manifest.permission.READ_CONTACTS)) }
    var allFilesAccess by remember { mutableStateOf(viewModel.hasAllFilesAccess()) }
    var notificationAccess by remember { mutableStateOf(NotificationAccess.isGranted(context)) }
    var usageAccessGranted by remember { mutableStateOf(UsageStatsAccess.isUsageAccessGranted(context)) }
    var accessibilityEnabled by remember { mutableStateOf(AccessibilityStatus.isEnabled(context)) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        defaultLauncher = DeviceStatus.isDefaultLauncher(context)
        canInstallUpdates = ApkInstaller.canRequestPackageInstalls(context)
        calendarGranted = hasPermission(context, Manifest.permission.READ_CALENDAR)
        contactsGranted = hasPermission(context, Manifest.permission.READ_CONTACTS)
        allFilesAccess = viewModel.hasAllFilesAccess()
        notificationAccess = NotificationAccess.isGranted(context)
        usageAccessGranted = UsageStatsAccess.isUsageAccessGranted(context)
        accessibilityEnabled = AccessibilityStatus.isEnabled(context)
    }

    val filesActive = when (settings.filesSearchMode) {
        FilesSearchMode.OFF -> false
        FilesSearchMode.SELECTED_FOLDERS -> settings.filesFolderUris.isNotEmpty()
        FilesSearchMode.ALL_FILES -> allFilesAccess
    }

    SettingsCard(modifier = modifier) {
        PermissionStatusRow(
            icon = Icons.Filled.Home,
            title = stringResource(R.string.permissions_default_launcher_title),
            summary = stringResource(
                if (defaultLauncher) {
                    R.string.permissions_default_launcher_on_summary
                } else {
                    R.string.permissions_default_launcher_off_summary
                },
            ),
            enabled = defaultLauncher,
            onClick = { DeviceStatus.openHomeSettings(context) },
        )
        SettingsDivider(inset = 56.dp)
        if (BuildConfig.ENABLE_IN_APP_UPDATER) {
            PermissionStatusRow(
                icon = Icons.Filled.Download,
                title = stringResource(R.string.permissions_install_updates_title),
                summary = stringResource(
                    if (canInstallUpdates) {
                        R.string.permissions_install_updates_on_summary
                    } else {
                        R.string.permissions_install_updates_off_summary
                    },
                ),
                enabled = canInstallUpdates,
                onClick = {
                    if (!ApkInstaller.openUnknownSourcesSettings(context)) {
                        DeviceStatus.openAppDetails(context)
                    }
                },
            )
            SettingsDivider(inset = 56.dp)
        }
        PermissionStatusRow(
            icon = Icons.Filled.CalendarMonth,
            title = stringResource(R.string.permissions_calendar_title),
            summary = stringResource(
                if (calendarGranted) {
                    R.string.permissions_calendar_on_summary
                } else {
                    R.string.permissions_calendar_off_summary
                },
            ),
            enabled = calendarGranted,
            onClick = { DeviceStatus.openAppDetails(context) },
        )
        SettingsDivider(inset = 56.dp)
        PermissionStatusRow(
            icon = Icons.Filled.Contacts,
            title = stringResource(R.string.permissions_contacts_title),
            summary = stringResource(
                if (contactsGranted) {
                    R.string.permissions_contacts_on_summary
                } else {
                    R.string.permissions_contacts_off_summary
                },
            ),
            enabled = contactsGranted,
            onClick = { DeviceStatus.openAppDetails(context) },
        )
        SettingsDivider(inset = 56.dp)
        PermissionStatusRow(
            icon = Icons.Filled.FolderOpen,
            title = stringResource(R.string.permissions_files_title),
            summary = stringResource(
                if (filesActive) {
                    R.string.permissions_files_on_summary
                } else {
                    R.string.permissions_files_off_summary
                },
            ),
            enabled = filesActive,
            onClick = {
                if (settings.filesSearchMode == FilesSearchMode.ALL_FILES) {
                    DeviceStatus.openAllFilesAccessSettings(context)
                } else {
                    DeviceStatus.openAppDetails(context)
                }
            },
        )
        SettingsDivider(inset = 56.dp)
        PermissionStatusRow(
            icon = Icons.Filled.Notifications,
            title = stringResource(R.string.permissions_notification_access_title),
            summary = stringResource(
                if (notificationAccess) {
                    R.string.permissions_notification_access_on_summary
                } else {
                    R.string.permissions_notification_access_off_summary
                },
            ),
            enabled = notificationAccess,
            onClick = { NotificationAccess.openSettings(context) },
        )
        SettingsDivider(inset = 56.dp)
        PermissionStatusRow(
            icon = Icons.Filled.Timer,
            title = stringResource(R.string.permissions_usage_access_title),
            summary = stringResource(
                if (usageAccessGranted) {
                    R.string.permissions_usage_access_on_summary
                } else {
                    R.string.permissions_usage_access_off_summary
                },
            ),
            enabled = usageAccessGranted,
            onClick = { UsageStatsAccess.openUsageAccessSettings(context) },
        )
        SettingsDivider(inset = 56.dp)
        PermissionStatusRow(
            icon = Icons.Filled.Accessibility,
            title = stringResource(R.string.permissions_accessibility_title),
            summary = stringResource(
                if (accessibilityEnabled) {
                    R.string.permissions_accessibility_on_summary
                } else {
                    R.string.permissions_accessibility_off_summary
                },
            ),
            enabled = accessibilityEnabled,
            onClick = { AccessibilityStatus.openSettings(context) },
        )
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    summary: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SettingsLeadingIcon(icon = icon)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (enabled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                contentColor = if (enabled) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            ) {
                Text(
                    text = stringResource(
                        if (enabled) R.string.permission_status_on else R.string.permission_status_off,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}
