package com.typeway.launcher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeway.launcher.R
import com.typeway.launcher.data.AToZTopStripMode
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.search.SearchNormalizer
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.components.rememberTypewayHaptics
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Full-screen alphabetical app drawer (A–Z) showing every launchable app across profiles,
 * including the standalone "Typeway Settings" entry. Optional Recent / Most Used top strip and a
 * tactile A–Z alphabet rail.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerOverlay(
    apps: List<AppEntry>,
    topStripApps: List<AppEntry>,
    topStripMode: AToZTopStripMode,
    onLaunchApp: (AppEntry) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val haptics = rememberTypewayHaptics()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val sortedApps = remember(apps) {
        apps.sortedWith(
            compareBy<AppEntry> { SearchNormalizer.normalize(it.label) }
                .thenBy { it.packageName }
                .thenBy { it.activityName }
                .thenBy { it.userSerialNumber },
        )
    }
    val sections = remember(sortedApps) {
        sortedApps
            .groupBy { app -> sectionLetter(app.label) }
            .toList()
            .sortedWith(compareBy({ if (it.first == "#") 1 else 0 }, { it.first }))
    }
    val letterItemIndex = remember(sections) {
        val map = LinkedHashMap<String, Int>()
        var index = 0
        for ((letter, sectionApps) in sections) {
            map[letter] = index
            index += 1 + sectionApps.size
        }
        map
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.apps_drawer_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.apps_drawer_close),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            if (topStripMode != AToZTopStripMode.OFF && topStripApps.isNotEmpty()) {
                val stripLabel = stringResource(
                    when (topStripMode) {
                        AToZTopStripMode.RECENTLY_INSTALLED -> R.string.apps_drawer_recently_installed
                        AToZTopStripMode.MOST_USED -> R.string.apps_drawer_most_used
                        AToZTopStripMode.OFF -> R.string.apps_drawer_recently_installed
                    },
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stripLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                    ) {
                        topStripApps.take(5).forEach { app ->
                            Column(
                                modifier = Modifier
                                    .width(72.dp)
                                    .clickable { onLaunchApp(app) }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                AppIcon(app = app, size = 42.dp)
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }

            if (sortedApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.apps_drawer_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 34.dp,
                            bottom = 16.dp,
                        ),
                    ) {
                        sections.forEach { (letter, sectionApps) ->
                            stickyHeader(key = "letter_$letter") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.background,
                                ) {
                                    Text(
                                        text = letter,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    )
                                }
                            }
                            items(
                                items = sectionApps,
                                key = { app -> app.id },
                            ) { app ->
                                Surface(
                                    onClick = { onLaunchApp(app) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.Transparent,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        AppIcon(app = app, size = 42.dp)
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tactile alphabet rail with CLOCK_TICK haptics gated by hapticsEnabled.
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 2.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        sections.forEach { (letter, _) ->
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clickable {
                                        haptics.tick()
                                        val target = letterItemIndex[letter]
                                        if (target != null) {
                                            scope.launch { listState.scrollToItem(target) }
                                        }
                                    }
                                    .padding(horizontal = 5.dp, vertical = 1.5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun sectionLetter(label: String): String {
    val normalized = SearchNormalizer.normalize(label).trim()
    val first = normalized.firstOrNull() ?: return "#"
    return if (first.isLetterOrDigit()) first.uppercase(Locale.getDefault()) else "#"
}
