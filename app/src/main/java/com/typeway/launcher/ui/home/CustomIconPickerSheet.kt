package com.typeway.launcher.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.typeway.launcher.iconpack.IconPackInfo
import com.typeway.launcher.ui.components.LocalIconShapeOption
import com.typeway.launcher.ui.components.toComposeShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Per-app icon override picker allowing the user to assign any drawable from an installed icon
 * pack to a specific app, or reset back to its default icon.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomIconPickerSheet(
    appLabel: String,
    installedPacks: List<IconPackInfo>,
    initialPackPackage: String?,
    hasCustomIcon: Boolean,
    loadDrawableNames: suspend (String) -> List<String>,
    loadDrawableBitmap: suspend (packPackage: String, drawableName: String) -> ImageBitmap?,
    onSelectIcon: (packPackage: String, drawableName: String) -> Unit,
    onResetIcon: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPack by remember(installedPacks, initialPackPackage) {
        mutableStateOf(
            initialPackPackage?.takeIf { pkg -> installedPacks.any { it.packageName == pkg } }
                ?: installedPacks.firstOrNull()?.packageName,
        )
    }
    var search by remember { mutableStateOf("") }
    var allDrawables by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(selectedPack) {
        val pkg = selectedPack
        if (pkg == null) {
            allDrawables = emptyList()
            return@LaunchedEffect
        }
        loading = true
        allDrawables = withContext(Dispatchers.IO) { loadDrawableNames(pkg) }
        loading = false
    }

    val filtered = remember(allDrawables, search) {
        val q = search.trim().lowercase()
        val list = if (q.isEmpty()) allDrawables else allDrawables.filter { q in it.lowercase() }
        list.take(180)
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

            if (installedPacks.isEmpty()) {
                Text(
                    text = stringResource(R.string.custom_icon_no_packs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    installedPacks.take(4).forEach { pack ->
                        FilterChip(
                            selected = selectedPack == pack.packageName,
                            onClick = { selectedPack = pack.packageName },
                            label = {
                                Text(
                                    text = pack.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(text = stringResource(R.string.custom_icon_search_hint)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                val currentPack = selectedPack
                if (loading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (filtered.isEmpty() || currentPack == null) {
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
                        items(items = filtered, key = { "$currentPack/$it" }) { drawableName ->
                            var bitmap by remember(currentPack, drawableName) {
                                mutableStateOf<ImageBitmap?>(null)
                            }
                            LaunchedEffect(currentPack, drawableName) {
                                bitmap = withContext(Dispatchers.IO) {
                                    loadDrawableBitmap(currentPack, drawableName)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { onSelectIcon(currentPack, drawableName) },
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
}
