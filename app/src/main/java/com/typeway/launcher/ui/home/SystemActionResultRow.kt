package com.typeway.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.typeway.launcher.R
import com.typeway.launcher.search.SystemActionId
import com.typeway.launcher.search.SystemActionMatch

@Composable
fun systemActionIcon(action: SystemActionId, flashlightOn: Boolean): ImageVector = when (action) {
    SystemActionId.FLASHLIGHT -> if (flashlightOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff
    SystemActionId.WIFI -> Icons.Filled.Wifi
    SystemActionId.BLUETOOTH -> Icons.Filled.Bluetooth
    SystemActionId.NFC -> Icons.Filled.Nfc
    SystemActionId.HOTSPOT -> Icons.Filled.WifiTethering
    SystemActionId.LOCATION -> Icons.Filled.LocationOn
    SystemActionId.MOBILE_NETWORK -> Icons.Filled.SignalCellularAlt
    SystemActionId.BATTERY -> Icons.Filled.BatteryFull
    SystemActionId.SOUND -> Icons.AutoMirrored.Filled.VolumeUp
    SystemActionId.DISPLAY -> Icons.Filled.Brightness6
    SystemActionId.DARK_MODE -> Icons.Filled.DarkMode
    SystemActionId.APPS -> Icons.Filled.Apps
    SystemActionId.SYSTEM_SETTINGS -> Icons.Filled.Settings
}

@Composable
fun systemActionLabel(action: SystemActionId): String = stringResource(
    when (action) {
        SystemActionId.FLASHLIGHT -> R.string.quick_action_flashlight
        SystemActionId.WIFI -> R.string.quick_action_wifi
        SystemActionId.BLUETOOTH -> R.string.quick_action_bluetooth
        SystemActionId.NFC -> R.string.quick_action_nfc
        SystemActionId.HOTSPOT -> R.string.quick_action_hotspot
        SystemActionId.LOCATION -> R.string.quick_action_location
        SystemActionId.MOBILE_NETWORK -> R.string.quick_action_mobile_network
        SystemActionId.BATTERY -> R.string.quick_action_battery
        SystemActionId.SOUND -> R.string.quick_action_sound
        SystemActionId.DISPLAY -> R.string.quick_action_display
        SystemActionId.DARK_MODE -> R.string.quick_action_dark_mode
        SystemActionId.APPS -> R.string.quick_action_apps
        SystemActionId.SYSTEM_SETTINGS -> R.string.quick_action_system_settings
    },
)

@Composable
fun systemActionSubtitle(action: SystemActionId, flashlightOn: Boolean): String = stringResource(
    when (action) {
        SystemActionId.FLASHLIGHT -> if (flashlightOn) {
            R.string.quick_action_flashlight_on_subtitle
        } else {
            R.string.quick_action_flashlight_off_subtitle
        }

        SystemActionId.WIFI -> R.string.quick_action_wifi_subtitle
        SystemActionId.BLUETOOTH -> R.string.quick_action_bluetooth_subtitle
        SystemActionId.NFC -> R.string.quick_action_nfc_subtitle
        SystemActionId.HOTSPOT -> R.string.quick_action_hotspot_subtitle
        SystemActionId.LOCATION -> R.string.quick_action_location_subtitle
        SystemActionId.MOBILE_NETWORK -> R.string.quick_action_mobile_network_subtitle
        SystemActionId.BATTERY -> R.string.quick_action_battery_subtitle
        SystemActionId.SOUND -> R.string.quick_action_sound_subtitle
        SystemActionId.DISPLAY -> R.string.quick_action_display_subtitle
        SystemActionId.DARK_MODE -> R.string.quick_action_dark_mode_subtitle
        SystemActionId.APPS -> R.string.quick_action_apps_subtitle
        SystemActionId.SYSTEM_SETTINGS -> R.string.quick_action_system_settings_subtitle
    },
)

/** Spotlight quick system action row (live flashlight ON/OFF badge, tonal top-match highlight). */
@Composable
fun SystemActionResultRow(
    match: SystemActionMatch,
    flashlightOn: Boolean,
    isTopMatch: Boolean,
    showEnterHint: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isTopMatch) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f)
    }
    val contentColor = if (isTopMatch) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isTopMatch) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = systemActionIcon(match.action, flashlightOn),
                    contentDescription = null,
                    tint = if (isTopMatch) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = systemActionLabel(match.action),
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = systemActionSubtitle(match.action, flashlightOn),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (match.action == SystemActionId.FLASHLIGHT) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (flashlightOn) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    contentColor = if (flashlightOn) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ) {
                    Text(
                        text = stringResource(
                            if (flashlightOn) R.string.quick_action_flashlight_on else R.string.quick_action_flashlight_off,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            if (isTopMatch && showEnterHint) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.search_enter_indicator),
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor.copy(alpha = 0.75f),
                )
            }
        }
    }
}
