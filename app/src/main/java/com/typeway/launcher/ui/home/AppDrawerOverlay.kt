package com.typeway.launcher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeway.launcher.R
import com.typeway.launcher.data.AToZRailSide
import com.typeway.launcher.data.AToZRailSize
import com.typeway.launcher.data.AToZTopStripMode
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.search.SearchNormalizer
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.components.rememberTypewayHaptics
import com.typeway.launcher.ui.system.KeyboardUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Full-screen alphabetical app drawer (A–Z) showing every launchable app across profiles,
 * including the standalone "Typeway Settings" entry. Optional Recent / Most Used top strip and an
 * instant-response A–Z alphabet rail with:
 * - a wider edge-safe touch zone (standard 44 dp / large 58 dp) and edge breathing room,
 * - zero-slop selection on finger-down + continuous scrubbing,
 * - nearest-section snapping for letters without installed apps,
 * - a floating letter preview bubble beside the thumb.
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
    railSize: AToZRailSize = AToZRailSize.STANDARD,
    railSide: AToZRailSide = AToZRailSide.RIGHT,
) {
    BackHandler(onBack = onClose)

    val haptics = rememberTypewayHaptics()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current

    // Extra safety inside the drawer itself: guarantee focus is cleared and the IME is closed
    // immediately on composition, even when opened via a gesture or hardware shortcut.
    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
        KeyboardUtils.hideKeyboard(view, keyboardController)
        delay(80L)
        KeyboardUtils.hideKeyboard(view, keyboardController)
    }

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
            .groupBy { app -> AToZIndexMapper.sectionLetter(app.label) }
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
    val sectionLetters = remember(sections) { sections.map { it.first } }
    val availableSectionSet = remember(sectionLetters) { sectionLetters.toSet() }
    val railLetters = remember(sectionLetters) {
        AToZIndexMapper.railLetters(includeOther = "#" in sectionLetters)
    }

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
                                Text(
                                    text = letter,
                                    style = railLetterStyle,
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
