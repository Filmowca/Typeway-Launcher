package com.typeway.launcher.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.typeway.launcher.R
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.AppEntryKind
import com.typeway.launcher.iconpack.IconPackInfo
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.components.LocalIconShapeOption
import com.typeway.launcher.ui.components.toComposeShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val INSTALLED_APPS_TAB = "__installed_apps__"

/**
 * Per-app icon override picker allowing the user to assign any drawable from an installed icon
 * pack OR borrow any installed app's icon — so "Change icon" works immediately even with zero
 * third-party icon packs installed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomIconPickerSheet(
    appLabel: String,
    installedPacks: List<IconPackInfo>,
    installedApps: List<AppEntry>,
    initialPackPackage: String?,
    hasCustomIcon: Boolean,
    loadDrawableNames: suspend (String) -> List<String>,
    loadDrawableBitmap: suspend (packPackage: String, drawableName: String) -> ImageBitmap?,
    onSelectIcon: (packPackage: String, drawableName: String) -> Unit,
    onSelectAppIcon: (AppEntry) -> Unit,
    onResetIcon: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSource by remember(installedPacks, initialPackPackage) {
        mutableStateOf(
            initialPackPackage?.takeIf { pkg -> installedPacks.any { it.packageName == pkg } }
                ?: installedPacks.firstOrNull()?.packageName
                ?: INSTALLED_APPS_TAB,
        )
    }
    var search by remember { mutableStateOf("") }
    var allDrawables by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(selectedSource) {
        if (selectedSource == INSTALLED_APPS_TAB) {
            allDrawables = emptyList()
            loading = false
            return@LaunchedEffect
        }
        loading = true
        allDrawables = withContext(Dispatchers.IO) { loadDrawableNames(selectedSource) }
        loading = false
    }

    val filteredDrawables = remember(allDrawables, search) {
        val q = search.trim().lowercase()
        val list = if (q.isEmpty()) allDrawables else allDrawables.filter { q in it.lowercase() }
        list.take(180)
    }
    val filteredApps = remember(installedApps, search) {
        val q = search.trim().lowercase()
        val regular = installedApps.filter { it.kind == AppEntryKind.APP && it.icon != null }
        if (q.isEmpty()) regular else regular.filter { q in it.label.lowercase() || q in it.packageName.lowercase() }
    }
    val iconShape = LocalIconShapeOption.current.toComposeShape()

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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.custom_icon_picker_title, appLabel),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (hasCustomIcon) {
                OutlinedButton(
                    onClick = onResetIcon,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Restore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(R.string.custom_icon_reset_default))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                installedPacks.forEach { pack ->
                    FilterChip(
                        selected = selectedSource == pack.packageName,
                        onClick = { selectedSource = pack.packageName },
                        label = {
                            Text(
                                text = pack.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
                FilterChip(
                    selected = selectedSource == INSTALLED_APPS_TAB,
                    onClick = { selectedSource = INSTALLED_APPS_TAB },
                    label = { Text(text = stringResource(R.string.quick_action_apps)) },
                )
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(text = stringResource(R.string.custom_icon_search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (selectedSource == INSTALLED_APPS_TAB) {
                if (filteredApps.isEmpty()) {
                    Text(
                        text = stringResource(R.string.custom_icon_no_matches),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 62.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 340.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(items = filteredApps, key = { "app_icon_${it.id}" }) { candidate ->
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { onSelectAppIcon(candidate) },
                                contentAlignment = Alignment.Center,
                            ) {
                                AppIcon(app = candidate, size = 42.dp)
                            }
                        }
                    }
                }
            } else if (loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else if (filteredDrawables.isEmpty()) {
                Text(
                    text = stringResource(R.string.custom_icon_no_matches),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 62.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 340.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = filteredDrawables, key = { "$selectedSource/$it" }) { drawableName ->
                        var bitmap by remember(selectedSource, drawableName) {
                            mutableStateOf<ImageBitmap?>(null)
                        }
                        LaunchedEffect(selectedSource, drawableName) {
                            bitmap = withContext(Dispatchers.IO) {
                                loadDrawableBitmap(selectedSource, drawableName)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { onSelectIcon(selectedSource, drawableName) },
                            contentAlignment = Alignment.Center,
                        ) {
                            val loaded = bitmap
                            if (loaded != null) {
                                Image(
                                    bitmap = loaded,
                                    contentDescription = drawableName,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(iconShape),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
