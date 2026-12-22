package com.typeway.launcher.ui.settings

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.AppCustomization
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.search.SearchNormalizer
import com.typeway.launcher.security.rememberHiddenAppsUnlockRequest
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.home.EditAliasesDialog

@Composable
fun HiddenAppsManagerRoute(viewModel: LauncherViewModel) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val customization by viewModel.customization.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val noLockMessage = stringResource(R.string.hidden_apps_auth_no_lock)
    val failedMessage = stringResource(R.string.hidden_apps_auth_failed)

    // Never flash the hidden-apps list before a configured biometric gate resolves.
    var unlocked by remember { mutableStateOf(false) }
    val requestUnlock = rememberHiddenAppsUnlockRequest(
        onUnlocked = { unlocked = true },
        onFailure = { noDeviceLock ->
            Toast.makeText(
                context,
                if (noDeviceLock) noLockMessage else failedMessage,
                Toast.LENGTH_SHORT,
            ).show()
        },
    )

    LaunchedEffect(settings.hiddenAppsBiometricEnabled, unlocked) {
        if (settings.hiddenAppsBiometricEnabled && !unlocked) {
            requestUnlock()
        }
    }

    if (settings.hiddenAppsBiometricEnabled && !unlocked) {
        HiddenAppsLockedScreen(
            onBack = viewModel::closeHiddenAppsManager,
            onUnlock = requestUnlock,
        )
    } else {
        HiddenAppsManagerScreen(
            apps = apps,
            customization = customization,
            secretPhrase = settings.hiddenAppsSecretPhrase,
            biometricEnabled = settings.hiddenAppsBiometricEnabled,
            onSecretPhraseChange = viewModel::setHiddenAppsSecretPhrase,
            onBiometricChange = viewModel::setHiddenAppsBiometricEnabled,
            onBack = viewModel::closeHiddenAppsManager,
            onSetAliases = viewModel::setAppAliases,
            onToggleHidden = viewModel::toggleAppHidden,
        )
    }
}

@Composable
private fun HiddenAppsLockedScreen(
    onBack: () -> Unit,
    onUnlock: () -> Unit,
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = stringResource(R.string.hidden_apps_manager_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.hidden_apps_locked_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.hidden_apps_locked_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(onClick = onUnlock, shape = RoundedCornerShape(50)) {
                    Text(text = stringResource(R.string.hidden_apps_unlock_button))
                }
            }
        }
    }
}

/** Manage hidden apps and custom aliases/tags for every installed app. */
@Composable
fun HiddenAppsManagerScreen(
    apps: List<AppEntry>,
    customization: AppCustomization,
    secretPhrase: String,
    biometricEnabled: Boolean,
    onSecretPhraseChange: (String) -> Unit,
    onBiometricChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSetAliases: (componentKey: String, rawInput: String) -> Unit,
    onToggleHidden: (componentKey: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var query by remember { mutableStateOf("") }
    var editingApp by remember { mutableStateOf<AppEntry?>(null) }

    val normalizedQuery = remember(query) { SearchNormalizer.normalize(query) }
    val compactQuery = remember(normalizedQuery) { normalizedQuery.filter { it.isLetterOrDigit() } }
    val filteredApps = remember(apps, normalizedQuery, compactQuery) {
        if (normalizedQuery.isEmpty()) {
            apps
        } else {
            apps.filter { app ->
                val normalizedLabel = SearchNormalizer.normalize(app.label)
                normalizedLabel.contains(normalizedQuery) ||
                    normalizedLabel.filter { it.isLetterOrDigit() }.contains(compactQuery) ||
                    customization.aliases[app.id].orEmpty().any { alias ->
                        SearchNormalizer.normalize(alias).contains(normalizedQuery)
                    }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = stringResource(R.string.hidden_apps_manager_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            OutlinedTextField(
                value = secretPhrase,
                onValueChange = onSecretPhraseChange,
                label = { Text(text = stringResource(R.string.hidden_apps_secret_phrase_label)) },
                supportingText = { Text(text = stringResource(R.string.hidden_apps_secret_phrase_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            SettingsToggleRow(
                title = stringResource(R.string.hidden_apps_biometric_title),
                description = stringResource(R.string.hidden_apps_biometric_summary),
                checked = biometricEnabled,
                onCheckedChange = onBiometricChange,
            )
            SettingsDivider()
            Spacer(modifier = Modifier.height(6.dp))
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(text = stringResource(R.string.hidden_apps_manager_search_hint)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                )
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        )

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.hidden_apps_manager_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items = filteredApps, key = { it.id }) { app ->
                    val hidden = app.id in customization.hiddenKeys
                    val aliases = customization.aliases[app.id].orEmpty()
                    HiddenAppRow(
                        app = app,
                        hidden = hidden,
                        aliases = aliases,
                        onToggleHidden = { onToggleHidden(app.id) },
                        onEditAliases = { editingApp = app },
                    )
                }
            }
        }
    }

    val editTarget = editingApp
    if (editTarget != null) {
        EditAliasesDialog(
            app = editTarget,
            initialAliases = customization.aliases[editTarget.id].orEmpty(),
            onSave = { rawInput ->
                onSetAliases(editTarget.id, rawInput)
                editingApp = null
            },
            onDismiss = { editingApp = null },
        )
    }
}

@Composable
private fun HiddenAppRow(
    app: AppEntry,
    hidden: Boolean,
    aliases: List<String>,
    onToggleHidden: () -> Unit,
    onEditAliases: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onEditAliases)
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app = app, size = 40.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (hidden) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = stringResource(R.string.hidden_app_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = if (aliases.isEmpty()) {
                        stringResource(R.string.aliases_none)
                    } else {
                        aliases.joinToString(", ")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            IconButton(onClick = onEditAliases) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Label,
                    contentDescription = stringResource(R.string.action_edit_aliases),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onToggleHidden) {
                Icon(
                    imageVector = if (hidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                    contentDescription = stringResource(
                        if (hidden) R.string.cd_show_app else R.string.cd_hide_app,
                    ),
                    tint = if (hidden) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
