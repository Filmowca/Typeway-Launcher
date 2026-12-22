package com.typeway.launcher.ui

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.ui.system.OverlayBackHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.abs

@Composable
fun HomeRoute(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    modifier: Modifier = Modifier,
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val isLaunching by viewModel.isLaunching.collectAsStateWithLifecycle()

    HomeScreen(
        query = query,
        results = results,
        settings = settings,
        isLaunching = isLaunching,
        onQueryChange = viewModel::onQueryChange,
        onClearQuery = viewModel::clearQuery,
        onLaunchApp = viewModel::launchApp,
        onOpenSettings = viewModel::openSettings,
        onResume = viewModel::onResume,
        modifier = modifier,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    query: String,
    results: List<AppEntry>,
    settings: UserSettings,
    isLaunching: Boolean,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenSettings: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val currentOnResume by rememberUpdatedState(onResume)
    val imeVisible = WindowInsets.isImeVisible

    // Focus the search bar and raise the IME on every ON_RESUME (including returning from apps).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        currentOnResume()
        scope.launch {
            delay(FOCUS_DELAY_MS)
            runCatching { focusRequester.requestFocus() }
            delay(KEYBOARD_DELAY_MS)
            keyboardController?.show()
        }
    }

    // Also runs when Home (re)enters composition (first launch, or returning from Settings while
    // the Activity itself never paused, so ON_RESUME does not fire).
    LaunchedEffect(Unit) {
        delay(FOCUS_DELAY_MS)
        runCatching { focusRequester.requestFocus() }
        delay(KEYBOARD_DELAY_MS)
        keyboardController?.show()
    }

    // "Allow hiding keyboard" ON: never block the IME. Back while the keyboard is visible is
    // handled natively by the IME; when the keyboard is already hidden, Back clears the query.
    BackHandler(enabled = settings.allowHidingKeyboard) {
        if (query.isNotEmpty()) {
            onClearQuery()
        }
    }

    // "Allow hiding keyboard" OFF (locked open): on API 33+ this overlay-priority callback
    // receives Back before the IME, clears the query, and keeps the keyboard open. On API 26–32
    // the BackInterceptLayout pre-IME hook performs the same action.
    OverlayBackHandler(enabled = !settings.allowHidingKeyboard) {
        onClearQuery()
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    // Locked mode safety net: if the IME disappears for another reason (e.g. the keyboard's own
    // hide button, or a system quirk) while Home is resumed and search is active, bring it back.
    var wasImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible, settings.allowHidingKeyboard, isLaunching) {
        val shouldKeepKeyboardOpen = wasImeVisible &&
            !imeVisible &&
            !settings.allowHidingKeyboard &&
            !isLaunching &&
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

        if (shouldKeepKeyboardOpen) {
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        }
        wasImeVisible = imeVisible
    }

    // "Allow hiding keyboard" ON: a downward swipe over the launcher content hides the IME.
    // Events are observed in the Initial pass without consuming them, so scrolling/typing in
    // children is unaffected. Disabled entirely in locked-open mode.
    val swipeDownToHideModifier = Modifier.pointerInput(settings.allowHidingKeyboard, imeVisible) {
        if (!settings.allowHidingKeyboard || !imeVisible) return@pointerInput

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val pointerId = down.id
            val startX = down.position.x
            val startY = down.position.y
            val hideThreshold = SWIPE_HIDE_THRESHOLD.toPx()

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (!change.pressed) break

                val dx = change.position.x - startX
                val dy = change.position.y - startY

                if (dy > hideThreshold && dy > abs(dx) * 1.2f) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    break
                }
                // Abandon clearly horizontal gestures early.
                if (abs(dx) > hideThreshold && abs(dx) > abs(dy)) break
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .then(swipeDownToHideModifier),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ClockHeader(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 18.dp, bottom = 6.dp),
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    query.isBlank() -> IdleHint()
                    results.isEmpty() -> NoResults(query = query)
                    else -> SearchResultsList(
                        results = results,
                        onLaunchApp = { app ->
                            focusManager.clearFocus()
                            onLaunchApp(app)
                        },
                    )
                }
            }

            SearchBar(
                query = query,
                onQueryChange = onQueryChange,
                onSearchAction = {
                    val topMatch = results.firstOrNull()
                    if (topMatch != null) {
                        focusManager.clearFocus()
                        onLaunchApp(topMatch)
                    }
                },
                onClear = {
                    onClearQuery()
                    runCatching { focusRequester.requestFocus() }
                    keyboardController?.show()
                },
                onSettingsClick = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onOpenSettings()
                },
                onSearchBarTap = {
                    scope.launch {
                        runCatching { focusRequester.requestFocus() }
                        delay(KEYBOARD_DELAY_MS)
                        keyboardController?.show()
                    }
                },
                focusRequester = focusRequester,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 6.dp, bottom = 10.dp),
            )
        }
    }
}

@Composable
private fun ClockHeader(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val timeFormatter = remember(is24Hour) {
        DateTimeFormatter.ofPattern(
            if (is24Hour) "HH:mm" else "h:mm a",
            Locale.getDefault(),
        )
    }
    val dateFormatter = remember {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(Locale.getDefault())
    }

    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            val current = LocalDateTime.now()
            now = current
            val millisIntoMinute = current.second * 1_000L + current.nano / 1_000_000L
            delay((60_000L - millisIntoMinute).coerceAtLeast(1_000L))
        }
    }

    Column(modifier = modifier) {
        Text(
            text = now.format(timeFormatter),
            style = MaterialTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.Light,
                letterSpacing = (-1).sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = now.format(dateFormatter),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun IdleHint(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.idle_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun NoResults(query: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.no_results, query.trim()),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SearchResultsList(
    results: List<AppEntry>,
    onLaunchApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    // reverseLayout = true anchors results to the bottom: index 0 (#1 match) sits directly above
    // the search bar and thumb, with lower-ranked matches stacking upward.
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        reverseLayout = true,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(
            items = results,
            key = { _, app -> app.id },
        ) { index, app ->
            AppResultRow(
                app = app,
                isTopMatch = index == 0,
                onClick = { onLaunchApp(app) },
            )
        }
    }
}

@Composable
private fun AppResultRow(
    app: AppEntry,
    isTopMatch: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (isTopMatch) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = if (isTopMatch) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app = app, size = 44.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AppIcon(app: AppEntry, size: Dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(percent = 26)
    val icon = app.icon
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = null,
            modifier = modifier
                .size(size)
                .clip(shape),
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = app.label.take(1).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchAction: () -> Unit,
    onClear: () -> Unit,
    onSettingsClick: () -> Unit,
    onSearchBarTap: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val currentOnSearchBarTap by rememberUpdatedState(onSearchBarTap)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                // Observe taps in the Initial pass without consuming them. This guarantees that
                // a single tap on the bar (even when the field is already focused) re-requests
                // focus and raises the keyboard after it was hidden with Back / swipe-down, while
                // taps on the clear/settings buttons and text cursor placement still work.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial,
                        )
                        val pointerId = down.id
                        val startX = down.position.x
                        val startY = down.position.y
                        val touchSlopSq = viewConfiguration.touchSlop.let { it * it }
                        var moved = false
                        var released = false

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                released = true
                                break
                            }
                            val dx = change.position.x - startX
                            val dy = change.position.y - startY
                            if (dx * dx + dy * dy > touchSlopSq) moved = true
                        }

                        if (released && !moved) {
                            currentOnSearchBarTap()
                        }
                    }
                }
                .padding(start = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 12.dp, end = 8.dp)
                    .size(22.dp),
            )

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                // Some third-party keyboards report Done/Go instead of Search; all launch #1.
                keyboardActions = KeyboardActions(
                    onSearch = { onSearchAction() },
                    onDone = { onSearchAction() },
                    onGo = { onSearchAction() },
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        innerTextField()
                    }
                },
            )

            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            IconButton(onClick = onSettingsClick) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.settings_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private const val FOCUS_DELAY_MS = 90L
private const val KEYBOARD_DELAY_MS = 60L
private val SWIPE_HIDE_THRESHOLD = 56.dp
