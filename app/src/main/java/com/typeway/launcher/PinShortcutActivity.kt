package com.typeway.launcher

import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Process
import android.os.UserManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.data.AppRepository
import com.typeway.launcher.data.ComponentKeys
import com.typeway.launcher.data.FavoriteApp
import com.typeway.launcher.data.FavoritesOps
import com.typeway.launcher.data.FavoritesRepository
import com.typeway.launcher.data.PinnedShortcutRecord
import com.typeway.launcher.data.SettingsRepository
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.data.WebShortcutUrlUtils
import com.typeway.launcher.data.WebShortcutsRepository
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.theme.TypewayTheme
import com.typeway.launcher.ui.theme.resolveIsDarkTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Translucent Material 3 confirmation dialog handling `android.content.pm.action.CONFIRM_PIN_SHORTCUT`.
 *
 * Enables "Add to Home screen" ("Dodaj do ekranu głównego") in Chrome, Samsung Internet, Firefox,
 * Brave, Edge, and any Android app requesting to pin a shortcut to the launcher.
 */
class PinShortcutActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val launcherApps = getSystemService(LauncherApps::class.java)
        val request = runCatching { launcherApps?.getPinItemRequest(intent) }.getOrNull()
        val shortcutInfo = if (request?.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT &&
            request.isValid
        ) {
            request.shortcutInfo
        } else {
            null
        }

        if (launcherApps == null || request == null || shortcutInfo == null) {
            finish()
            return
        }

        val packageName = shortcutInfo.`package`
        val shortcutId = shortcutInfo.id
        if (packageName.isNullOrBlank() || shortcutId.isNullOrBlank()) {
            finish()
            return
        }

        val defaultLabel = shortcutInfo.shortLabel?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            ?: shortcutInfo.longLabel?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            ?: shortcutId
        val sourceAppLabel = runCatching {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(appInfo)?.toString()?.trim()
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: packageName

        val metrics = resources.displayMetrics
        val iconSizePx = (48f * metrics.density).roundToInt().coerceAtLeast(1)
        val previewIcon: ImageBitmap? = runCatching {
            launcherApps.getShortcutIconDrawable(shortcutInfo, metrics.densityDpi)
                ?.toBitmap(width = iconSizePx, height = iconSizePx, config = Bitmap.Config.ARGB_8888)
                ?.asImageBitmap()
        }.getOrNull()

        val userManager = getSystemService(UserManager::class.java)
        val userHandle = shortcutInfo.userHandle ?: Process.myUserHandle()
        val userSerial = runCatching { userManager?.getSerialNumberForUser(userHandle) }.getOrNull()
            ?: ComponentKeys.PRIMARY_USER_SERIAL_NUMBER

        val settingsRepository = SettingsRepository(applicationContext)
        val webShortcutsRepository = WebShortcutsRepository(applicationContext)
        val favoritesRepository = FavoritesRepository(applicationContext)

        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = UserSettings(),
            )
            val darkTheme = resolveIsDarkTheme(settings.appThemeMode, isSystemInDarkTheme())
            val scope = rememberCoroutineScope()

            var customLabel by remember { mutableStateOf(defaultLabel) }
            var pinToFavorites by remember { mutableStateOf(true) }
            var committing by remember { mutableStateOf(false) }

            val addedMessage = stringResource(R.string.pin_shortcut_added_toast)
            val failedMessage = stringResource(R.string.pin_shortcut_failed_toast)

            LaunchedEffect(request) {
                if (!request.isValid) finish()
            }

            TypewayTheme(
                darkTheme = darkTheme,
                palette = settings.colorPalette,
                amoledBlack = settings.amoledBlack,
            ) {
                AlertDialog(
                    onDismissRequest = {
                        if (!committing) finish()
                    },
                    title = {
                        Text(text = stringResource(R.string.pin_shortcut_dialog_title))
                    },
                    text = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                AppIcon(
                                    bitmap = previewIcon,
                                    label = customLabel.ifBlank { defaultLabel },
                                    size = 48.dp,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = customLabel.ifBlank { defaultLabel },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = sourceAppLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = customLabel,
                                onValueChange = { customLabel = it },
                                label = { Text(text = stringResource(R.string.web_shortcut_name_label)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )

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
                                Spacer(modifier = Modifier.size(10.dp))
                                Switch(
                                    checked = pinToFavorites,
                                    onCheckedChange = { pinToFavorites = it },
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = !committing,
                            onClick = {
                                committing = true
                                val accepted = runCatching { request.accept() }.getOrDefault(false)
                                if (!accepted) {
                                    Toast.makeText(
                                        this@PinShortcutActivity,
                                        failedMessage,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    finish()
                                    return@TextButton
                                }
                                val finalLabel = customLabel.trim().ifEmpty { defaultLabel }
                                val componentKey = WebShortcutUrlUtils.pinnedComponentKey(
                                    packageName = packageName,
                                    shortcutId = shortcutId,
                                    userSerialNumber = userSerial,
                                )
                                scope.launch {
                                    webShortcutsRepository.upsertPinnedShortcutRecord(
                                        PinnedShortcutRecord(
                                            packageName = packageName,
                                            shortcutId = shortcutId,
                                            customLabel = finalLabel.takeIf { it != defaultLabel },
                                            userSerialNumber = userSerial,
                                            pinnedAtEpochMs = System.currentTimeMillis(),
                                        ),
                                    )
                                    if (pinToFavorites) {
                                        favoritesRepository.update { config ->
                                            FavoritesOps.pinApp(
                                                config,
                                                FavoriteApp(
                                                    componentKey = componentKey,
                                                    packageName = packageName,
                                                    className = shortcutId,
                                                    userSerialNumber = userSerial,
                                                ),
                                            )
                                        }
                                    }
                                    AppRepository.notifyShortcutsChanged()
                                    Toast.makeText(
                                        this@PinShortcutActivity,
                                        addedMessage,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    finish()
                                }
                            },
                        ) {
                            Text(
                                text = stringResource(R.string.pin_shortcut_confirm),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(
                            enabled = !committing,
                            onClick = { finish() },
                        ) {
                            Text(text = stringResource(R.string.cancel))
                        }
                    },
                )
            }
        }
    }
}
