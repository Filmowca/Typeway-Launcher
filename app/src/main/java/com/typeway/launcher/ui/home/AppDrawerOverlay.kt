package com.typeway.launcher.ui.home

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeway.launcher.R
import com.typeway.launcher.data.AToZRailSide
import com.typeway.launcher.data.AToZRailSize
import com.typeway.launcher.data.AToZTopStripMode
import com.typeway.launcher.data.AppCategory
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.AppEntryKind
import com.typeway.launcher.data.WebShortcutUrlUtils
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.components.LocalFrostedGlassEnabled
import com.typeway.launcher.ui.components.LocalTextOnlyMode
import com.typeway.launcher.ui.components.NotificationBadge
import com.typeway.launcher.ui.components.TypewayHaptics
import com.typeway.launcher.ui.components.rememberTypewayHaptics
import com.typeway.launcher.ui.system.KeyboardUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.roundToInt

/**
 * Full-screen alphabetical app drawer (A–Z) showing every launchable app across profiles,
 * including the standalone "Typeway Settings" entry. The list starts immediately at the first
 * alphabetical section; the optional Recently Installed / Most Used section lives strictly at the
 * bottom below "Z" and is reachable by the bottom rail anchor (★). Every row supports tap to
 * launch and long-press to open the shared complete App Context Menu (with live updates).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerOverlay(
    apps: List<AppEntry>,
    topStripApps: List<AppEntry>,
    topStripMode: AToZTopStripMode,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    railSize: AToZRailSize = AToZRailSize.STANDARD,
    railSide: AToZRailSide = AToZRailSide.RIGHT,
    monitoredUsagePackages: Set<String> = emptySet(),
    notificationCounts: Map<String, Int> = emptyMap(),
    showCategoryBar: Boolean = true,
    appAliases: Map<String, List<String>> = emptyMap(),
) {
    BackHandler(onBack = onClose)

    val haptics = rememberTypewayHaptics()
    val frosted = LocalFrostedGlassEnabled.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    val context = LocalContext.current
    val installDateFormatter = remember(context) { DateFormat.getMediumDateFormat(context) }

    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
    var selectedTag by remember { mutableStateOf<String?>(null) }

    val availableCategories = remember(apps) {
        val present = apps.mapTo(HashSet()) { it.category }
        listOf(AppCategory.ALL) + AppCategory.entries.filter { it != AppCategory.ALL && it in present }
    }
    val customTags = remember(appAliases, apps) {
        val appIds = apps.mapTo(HashSet()) { it.id }
        appAliases.asSequence()
            .filter { (id, _) -> id in appIds }
            .flatMap { (_, tags) -> tags.asSequence() }
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
            .take(8)
            .toList()
    }
    val displayedApps = remember(apps, selectedCategory, selectedTag, appAliases, showCategoryBar) {
        if (!showCategoryBar) {
            apps
        } else if (selectedTag != null) {
            val tagLower = selectedTag!!.lowercase()
            apps.filter { app ->
                appAliases[app.id].orEmpty().any { it.trim().equals(tagLower, ignoreCase = true) }
            }
        } else if (selectedCategory != AppCategory.ALL) {
            apps.filter { it.category == selectedCategory }
        } else {
            apps
        }
    }

    // Extra safety inside the drawer itself: guarantee focus is cleared and the IME is closed
    // immediately on composition, even when opened via a gesture or hardware shortcut.
    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
        KeyboardUtils.hideKeyboard(view, keyboardController)
        delay(80L)
        KeyboardUtils.hideKeyboard(view, keyboardController)
    }

    val isFiltered = showCategoryBar && (selectedCategory != AppCategory.ALL || selectedTag != null)
    val drawerPlan = remember(displayedApps, topStripApps, topStripMode, isFiltered) {
        AToZDrawerPlanner.plan(
            apps = displayedApps,
            labelOf = { app -> app.label },
            idOf = { app -> app.id },
            bottomApps = if (isFiltered) emptyList() else topStripApps,
            bottomMode = if (isFiltered) AToZTopStripMode.OFF else topStripMode,
        )
    }
    val sections = drawerPlan.alphabeticalSections
    val bottomSection = drawerPlan.bottomSection
    val letterItemIndex = drawerPlan.letterItemIndex
    val sectionLetters = drawerPlan.sectionLetters
    val availableSectionSet = drawerPlan.availableSectionSet
    val railLetters = drawerPlan.railLetters

    val railTouchWidth = if (railSize == AToZRailSize.LARGE) 58.dp else 44.dp
    val edgeBreathing = 10.dp
    val railZoneWidth = railTouchWidth + edgeBreathing
    val railLetterStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = if (railSize == AToZRailSize.LARGE) 13.sp else 10.sp,
        lineHeight = if (railSize == AToZRailSize.LARGE) 15.sp else 12.sp,
        fontWeight = FontWeight.SemiBold,
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background.copy(alpha = if (frosted) 0.86f else 1f),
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

            if (showCategoryBar && (availableCategories.size > 2 || customTags.isNotEmpty())) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = availableCategories, key = { "cat_${it.name}" }) { cat ->
                        FilterChip(
                            selected = selectedTag == null && selectedCategory == cat,
                            onClick = {
                                selectedTag = null
                                selectedCategory = cat
                                scope.launch { listState.scrollToItem(0) }
                            },
                            label = { Text(text = stringResource(cat.labelRes())) },
                        )
                    }
                    items(items = customTags, key = { "tag_$it" }) { tag ->
                        FilterChip(
                            selected = selectedTag == tag,
                            onClick = {
                                selectedTag = if (selectedTag == tag) null else tag
                                selectedCategory = AppCategory.ALL
                                scope.launch { listState.scrollToItem(0) }
                            },
                            label = { Text(text = "#$tag") },
                        )
                    }
                }
            }

            if (displayedApps.isEmpty()) {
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
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    var railPositionInParent by remember { mutableStateOf(IntOffset.Zero) }
                    var railSizePx by remember { mutableStateOf(IntSize.Zero) }
                    var bubbleLetter by remember { mutableStateOf<String?>(null) }
                    var bubbleTouchY by remember { mutableStateOf(0f) }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = if (railSide == AToZRailSide.LEFT) railZoneWidth + 8.dp else 16.dp,
                            end = if (railSide == AToZRailSide.RIGHT) railZoneWidth + 8.dp else 16.dp,
                            bottom = 24.dp,
                        ),
                    ) {
                        sections.forEach { section ->
                            stickyHeader(key = "letter_${section.letter}") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.background,
                                ) {
                                    Text(
                                        text = section.letter,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    )
                                }
                            }
                            items(
                                items = section.apps,
                                key = { app -> "alpha_${app.id}" },
                            ) { app ->
                                val webSubtitle = if (app.kind == AppEntryKind.WEB_SHORTCUT) {
                                    app.webUrl?.let(WebShortcutUrlUtils::extractDisplayHost)
                                        ?.takeIf { it.isNotEmpty() }
                                } else {
                                    null
                                }
                                DrawerAppRow(
                                    app = app,
                                    subtitle = webSubtitle,
                                    hasUsageReminder = app.packageName.isNotBlank() &&
                                        app.packageName in monitoredUsagePackages,
                                    notificationCount = notificationCounts[app.packageName] ?: 0,
                                    haptics = haptics,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressApp(app) },
                                )
                            }
                        }

                        if (bottomSection != null) {
                            item(key = "bottom_section_divider") {
                                HorizontalDivider(
                                    modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                                )
                            }
                            item(key = "bottom_section_header") {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.background,
                                ) {
                                    Text(
                                        text = stringResource(
                                            when (bottomSection.mode) {
                                                AToZTopStripMode.RECENTLY_INSTALLED ->
                                                    R.string.apps_drawer_recently_installed
                                                AToZTopStripMode.MOST_USED ->
                                                    R.string.apps_drawer_most_used
                                                AToZTopStripMode.OFF ->
                                                    R.string.apps_drawer_recently_installed
                                            },
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    )
                                }
                            }
                            items(
                                items = bottomSection.apps,
                                key = { app -> "bottom_${app.id}" },
                            ) { app ->
                                val subtitle = if (
                                    bottomSection.mode == AToZTopStripMode.RECENTLY_INSTALLED &&
                                    app.firstInstallTime > 0L
                                ) {
                                    stringResource(
                                        R.string.apps_drawer_installed_on,
                                        installDateFormatter.format(Date(app.firstInstallTime)),
                                    )
                                } else {
                                    null
                                }
                                DrawerAppRow(
                                    app = app,
                                    subtitle = subtitle,
                                    hasUsageReminder = app.packageName.isNotBlank() &&
                                        app.packageName in monitoredUsagePackages,
                                    notificationCount = notificationCounts[app.packageName] ?: 0,
                                    haptics = haptics,
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressApp(app) },
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(
                                if (railSide == AToZRailSide.RIGHT) {
                                    Alignment.CenterEnd
                                } else {
                                    Alignment.CenterStart
                                },
                            )
                            .padding(
                                start = if (railSide == AToZRailSide.LEFT) edgeBreathing else 0.dp,
                                end = if (railSide == AToZRailSide.RIGHT) edgeBreathing else 0.dp,
                            )
                            .width(railTouchWidth)
                            .fillMaxHeight()
                            .onGloballyPositioned { coordinates ->
                                val position = coordinates.positionInParent()
                                railPositionInParent = IntOffset(
                                    position.x.roundToInt(),
                                    position.y.roundToInt(),
                                )
                                railSizePx = coordinates.size
                            }
                            .pointerInput(railLetters, sectionLetters, letterItemIndex) {
                                val railHeightPx = size.height.toFloat().coerceAtLeast(1f)
                                var scrollJob: Job? = null
                                awaitEachGesture {
                                    val down = awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial,
                                    )
                                    val pointerId = down.id
                                    var lastTouched: String? = null
                                    var lastTarget: String? = null

                                    fun selectAt(y: Float) {
                                        bubbleTouchY = y
                                        val touched = AToZIndexMapper.letterAtFraction(
                                            fraction = y / railHeightPx,
                                            letters = railLetters,
                                        )
                                        if (touched == lastTouched) return
                                        lastTouched = touched
                                        val target = AToZIndexMapper.nearestSectionLetter(
                                            requestedLetter = touched,
                                            availableLetters = sectionLetters,
                                            fullOrder = railLetters,
                                        )
                                        bubbleLetter = target ?: touched
                                        haptics.tick()
                                        if (target != null && target != lastTarget) {
                                            lastTarget = target
                                            val index = letterItemIndex[target] ?: return
                                            scrollJob?.cancel()
                                            scrollJob = scope.launch {
                                                listState.scrollToItem(index)
                                            }
                                        }
                                    }

                                    selectAt(down.position.y)
                                    down.consume()
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            val change = event.changes
                                                .firstOrNull { it.id == pointerId }
                                                ?: break
                                            if (!change.pressed) break
                                            selectAt(change.position.y)
                                            change.consume()
                                        }
                                    } finally {
                                        bubbleLetter = null
                                    }
                                }
                            },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            railLetters.forEach { letter ->
                                val isBottomAnchor = letter == AToZIndexMapper.BOTTOM_SECTION
                                Text(
                                    text = letter,
                                    style = if (isBottomAnchor) {
                                        railLetterStyle.copy(
                                            fontSize = if (railSize == AToZRailSize.LARGE) 12.sp else 9.sp,
                                            lineHeight = if (railSize == AToZRailSize.LARGE) 14.sp else 11.sp,
                                        )
                                    } else {
                                        railLetterStyle
                                    },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                        alpha = if (letter in availableSectionSet) 0.9f else 0.4f,
                                    ),
                                )
                            }
                        }
                    }

                    val activeBubbleLetter = bubbleLetter
                    if (activeBubbleLetter != null) {
                        val boxWidthPx = with(density) { maxWidth.toPx() }
                        val boxHeightPx = with(density) { maxHeight.toPx() }
                        val bubbleSizePx = with(density) { 58.dp.roundToPx() }
                        val bubbleSizeDp = 58.dp
                        val gapPx = with(density) { 10.dp.roundToPx() }
                        val railWidthPx = railSizePx.width.takeIf { it > 0 } ?: 0
                        val rawX = if (railSide == AToZRailSide.RIGHT) {
                            railPositionInParent.x - bubbleSizePx - gapPx
                        } else {
                            railPositionInParent.x + railWidthPx + gapPx
                        }
                        val maxX = (boxWidthPx - bubbleSizePx - gapPx).roundToInt()
                        val bubbleX = rawX.coerceIn(
                            gapPx,
                            maxX.coerceAtLeast(gapPx),
                        )
                        val rawY = railPositionInParent.y + bubbleTouchY - bubbleSizePx / 2f
                        val maxY = (boxHeightPx - bubbleSizePx - gapPx).roundToInt()
                        val bubbleY = rawY.roundToInt().coerceIn(
                            gapPx,
                            maxY.coerceAtLeast(gapPx),
                        )
                        Surface(
                            modifier = Modifier
                                .offset { IntOffset(bubbleX, bubbleY) }
                                .size(bubbleSizeDp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            tonalElevation = 3.dp,
                            shadowElevation = 6.dp,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = activeBubbleLetter,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun AppCategory.labelRes(): Int = when (this) {
    AppCategory.ALL -> R.string.category_all
    AppCategory.COMMUNICATION -> R.string.category_communication
    AppCategory.SOCIAL -> R.string.category_social
    AppCategory.MEDIA -> R.string.category_media
    AppCategory.PRODUCTIVITY -> R.string.category_productivity
    AppCategory.GAMES -> R.string.category_games
    AppCategory.TOOLS -> R.string.category_tools
    AppCategory.SHORTCUTS -> R.string.category_shortcuts
    AppCategory.OTHER -> R.string.category_other
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppRow(
    app: AppEntry,
    subtitle: String?,
    haptics: TypewayHaptics,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    hasUsageReminder: Boolean = false,
    notificationCount: Int = 0,
) {
    val textOnly = LocalTextOnlyMode.current
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = {
                    haptics.contextClick()
                    onClick()
                },
                onLongClick = {
                    haptics.longPress()
                    onLongClick()
                },
            ),
        shape = shape,
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = if (textOnly) 11.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!textOnly) {
                AppIcon(app = app, size = 42.dp, notificationCount = notificationCount)
                Spacer(modifier = Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.bodyLarge,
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
            if (textOnly && notificationCount > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                NotificationBadge(count = notificationCount)
            }
            if (hasUsageReminder) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = stringResource(R.string.usage_reminder_active_cd),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
