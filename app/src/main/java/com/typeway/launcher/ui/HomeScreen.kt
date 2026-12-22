package com.typeway.launcher.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shop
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.calendar.UpcomingEvent
import com.typeway.launcher.data.AppCustomization
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.FavoriteFolder
import com.typeway.launcher.data.FavoriteItemType
import com.typeway.launcher.data.FavoritesConfig
import com.typeway.launcher.data.FavoritesOps
import com.typeway.launcher.data.HomeButtonAction
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.media.NowPlayingState
import com.typeway.launcher.search.ContactEntry
import com.typeway.launcher.search.FileEntry
import com.typeway.launcher.search.InlineCalculator
import com.typeway.launcher.search.InlineResult
import com.typeway.launcher.search.WebSearch
import com.typeway.launcher.search.WebSearchEngine
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.home.AddToFolderDialog
import com.typeway.launcher.ui.home.AppDrawerOverlay
import com.typeway.launcher.ui.home.AppContextMenuSheet
import com.typeway.launcher.ui.home.AtAGlanceSection
import com.typeway.launcher.ui.home.ContactsResultGroup
import com.typeway.launcher.ui.home.EditAliasesDialog
import com.typeway.launcher.ui.home.FavoriteDisplayItem
import com.typeway.launcher.ui.home.FavoriteItemActionsSheet
import com.typeway.launcher.ui.home.FavoritesIdleZone
import com.typeway.launcher.ui.home.FilesResultGroup
import com.typeway.launcher.ui.home.FolderSheet
import com.typeway.launcher.ui.home.HomeQuickMenuSheet
import com.typeway.launcher.ui.home.TextInputDialog
import com.typeway.launcher.ui.home.WidgetOptionsSheet
import com.typeway.launcher.ui.home.WidgetsTopArea
import com.typeway.launcher.ui.system.OverlayBackHandler
import com.typeway.launcher.weather.WeatherError
import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.weather.WeatherSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun HomeRoute(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    rootOverlayOpen: Boolean,
    homeResetTick: Int,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val contactResults by viewModel.contactResults.collectAsStateWithLifecycle()
    val fileResults by viewModel.fileResults.collectAsStateWithLifecycle()
    val whatsappAvailable by viewModel.whatsappAvailable.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val customization by viewModel.customization.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val calendarPermissionGranted by viewModel.calendarPermissionGranted.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val weatherLoading by viewModel.weatherLoading.collectAsStateWithLifecycle()
    val weatherError by viewModel.weatherError.collectAsStateWithLifecycle()
    val isLaunching by viewModel.isLaunching.collectAsStateWithLifecycle()
    val nowPlaying by viewModel.nowPlaying.collectAsStateWithLifecycle()
    val homeActionTick by viewModel.homeActionTick.collectAsStateWithLifecycle()

    HomeScreen(
        viewModel = viewModel,
        settings = settings,
        query = query,
        results = results,
        contactResults = contactResults,
        fileResults = fileResults,
        whatsappAvailable = whatsappAvailable,
        apps = apps,
        favorites = favorites,
        customization = customization,
        calendarEvents = calendarEvents,
        calendarPermissionGranted = calendarPermissionGranted,
        weather = weather,
        weatherLoading = weatherLoading,
        weatherError = weatherError,
        isLaunching = isLaunching,
        nowPlaying = nowPlaying,
        homeActionTick = homeActionTick,
        rootOverlayOpen = rootOverlayOpen,
        homeResetTick = homeResetTick,
        onAddWidget = onAddWidget,
        modifier = modifier,
    )
}

private data class FolderSheetRequest(
    val folderId: String,
    val startEditing: Boolean,
)

private data class FavoriteMenuTarget(
    val itemId: String,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    query: String,
    results: List<AppEntry>,
    contactResults: List<ContactEntry>,
    fileResults: List<FileEntry>,
    whatsappAvailable: Boolean,
    apps: List<AppEntry>,
    favorites: FavoritesConfig,
    customization: AppCustomization,
    calendarEvents: List<UpcomingEvent>,
    calendarPermissionGranted: Boolean,
    weather: WeatherSnapshot?,
    weatherLoading: Boolean,
    weatherError: WeatherError?,
    isLaunching: Boolean,
    nowPlaying: NowPlayingState?,
    homeActionTick: Int,
    rootOverlayOpen: Boolean,
    homeResetTick: Int,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val currentOnResume by rememberUpdatedState(viewModel::onResume)
    val haptics = LocalHapticFeedback.current
    val imeVisible = WindowInsets.isImeVisible
    val shortcutsState by viewModel.shortcutsState.collectAsStateWithLifecycle()

    // --- Overlay state (sheets, dialogs). While any overlay is open we pause keyboard lock. ---
    var folderSheetRequest by remember { mutableStateOf<FolderSheetRequest?>(null) }
    var appMenuApp by remember { mutableStateOf<AppEntry?>(null) }
    var favoriteMenuTarget by remember { mutableStateOf<FavoriteMenuTarget?>(null) }
    var addToFolderApp by remember { mutableStateOf<AppEntry?>(null) }
    var editAliasesApp by remember { mutableStateOf<AppEntry?>(null) }
    var renameFolderTarget by remember { mutableStateOf<FavoriteFolder?>(null) }
    var widgetOptionsId by remember { mutableStateOf<Int?>(null) }
    var showAzDrawer by remember { mutableStateOf(false) }
    var showHomeMenu by remember { mutableStateOf(false) }

    val overlayOpen = folderSheetRequest != null ||
        appMenuApp != null ||
        favoriteMenuTarget != null ||
        addToFolderApp != null ||
        editAliasesApp != null ||
        renameFolderTarget != null ||
        widgetOptionsId != null ||
        showAzDrawer ||
        showHomeMenu
    val anyOverlayOpen = overlayOpen || rootOverlayOpen

    fun prepareOverlay() {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun clearOverlayStates() {
        folderSheetRequest = null
        appMenuApp = null
        favoriteMenuTarget = null
        addToFolderApp = null
        editAliasesApp = null
        renameFolderTarget = null
        widgetOptionsId = null
        showHomeMenu = false
    }

    fun closeOverlayForLaunch() {
        clearOverlayStates()
    }

    fun closeOverlayAndRestoreKeyboard() {
        clearOverlayStates()
        scope.launch {
            delay(KEYBOARD_DELAY_MS)
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    fun closeDrawerAndRestoreKeyboard() {
        showAzDrawer = false
        closeOverlayAndRestoreKeyboard()
    }

    // Pressing the system Home button while Typeway is already showing closes any open sheet.
    LaunchedEffect(homeResetTick) {
        if (homeResetTick > 0) {
            clearOverlayStates()
            showAzDrawer = false
        }
    }

    // Configurable Home-button action while Home is already visible.
    val currentImeVisible by rememberUpdatedState(imeVisible)
    LaunchedEffect(homeActionTick) {
        if (homeActionTick <= 0) return@LaunchedEffect
        when (settings.homeButtonAction) {
            HomeButtonAction.TOGGLE_KEYBOARD -> {
                clearOverlayStates()
                showAzDrawer = false
                if (currentImeVisible) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                } else {
                    scope.launch {
                        delay(FOCUS_DELAY_MS)
                        runCatching { focusRequester.requestFocus() }
                        delay(KEYBOARD_DELAY_MS)
                        keyboardController?.show()
                    }
                }
            }

            HomeButtonAction.OPEN_AZ_DRAWER -> {
                clearOverlayStates()
                prepareOverlay()
                showAzDrawer = true
            }

            HomeButtonAction.NOTHING -> Unit
        }
    }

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

    // First launch, or returning from Settings while the Activity itself never paused.
    LaunchedEffect(Unit) {
        delay(FOCUS_DELAY_MS)
        runCatching { focusRequester.requestFocus() }
        delay(KEYBOARD_DELAY_MS)
        keyboardController?.show()
    }

    // Restore the keyboard after the root widget-picker dialog closes on Home.
    var wasRootOverlayOpen by remember { mutableStateOf(rootOverlayOpen) }
    LaunchedEffect(rootOverlayOpen) {
        if (wasRootOverlayOpen && !rootOverlayOpen) {
            scope.launch {
                delay(KEYBOARD_DELAY_MS)
                runCatching { focusRequester.requestFocus() }
                keyboardController?.show()
            }
        }
        wasRootOverlayOpen = rootOverlayOpen
    }

    // "Allow hiding keyboard" ON: never block the IME. Back clears the query only when the
    // keyboard is already hidden and no overlay consumes the gesture.
    BackHandler(enabled = settings.allowHidingKeyboard && !anyOverlayOpen) {
        if (query.isNotEmpty()) {
            viewModel.clearQuery()
        }
    }

    // "Allow hiding keyboard" OFF (locked open): overlay-priority Back clears the query and keeps
    // the keyboard open. Unregistered while overlays are open so sheets/dialogs handle Back.
    OverlayBackHandler(enabled = !settings.allowHidingKeyboard && !anyOverlayOpen) {
        viewModel.clearQuery()
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    // Locked mode safety net: re-show the IME if it disappears for another reason.
    var wasImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible, settings.allowHidingKeyboard, isLaunching, anyOverlayOpen) {
        val shouldKeepKeyboardOpen = wasImeVisible &&
            !imeVisible &&
            !settings.allowHidingKeyboard &&
            !isLaunching &&
            !anyOverlayOpen &&
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

        if (shouldKeepKeyboardOpen) {
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        }
        wasImeVisible = imeVisible
    }

    // "Allow hiding keyboard" ON: downward swipe over launcher content hides the IME.
    val swipeDownToHideModifier = Modifier.pointerInput(settings.allowHidingKeyboard, imeVisible, anyOverlayOpen) {
        if (!settings.allowHidingKeyboard || !imeVisible || anyOverlayOpen) return@pointerInput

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
                if (abs(dx) > hideThreshold && abs(dx) > abs(dy)) break
            }
        }
    }

    val drawerApps = remember(apps, customization) {
        apps.filter { it.id !in customization.hiddenKeys }
    }

    // Resolve pinned items against installed apps; missing apps are skipped for Home display.
    val appsById = remember(apps) { apps.associateBy { it.id } }
    val resolvedFavorites = remember(favorites, appsById) {
        favorites.sortedItems.mapNotNull { item ->
            when (item.type) {
                FavoriteItemType.APP -> item.app?.let { fav ->
                    appsById[fav.componentKey]?.let { app -> FavoriteDisplayItem.App(item.id, app) }
                }

                FavoriteItemType.FOLDER -> item.folder?.let { folder ->
                    val folderApps = folder.appKeys.mapNotNull { key -> appsById[key] }.distinctBy { it.id }
                    FavoriteDisplayItem.Folder(item.id, folder, folderApps)
                }
            }
        }
    }

    // Shortcuts are queried for the app whose long-press sheet is currently open (if any).
    val shortcutTargetApp: AppEntry? = appMenuApp ?: run {
        val target = favoriteMenuTarget
        val item = target?.let { t -> favorites.sortedItems.firstOrNull { it.id == t.itemId } }
        if (item?.type == FavoriteItemType.APP) {
            item.app?.let { fav -> appsById[fav.componentKey] }
        } else {
            null
        }
    }
    LaunchedEffect(shortcutTargetApp?.id) {
        if (shortcutTargetApp != null) {
            viewModel.loadShortcuts(shortcutTargetApp)
        } else {
            viewModel.clearShortcuts()
        }
    }
    val activeShortcuts = if (shortcutTargetApp != null && shortcutsState?.appId == shortcutTargetApp.id) {
        shortcutsState?.shortcuts.orEmpty()
    } else {
        emptyList()
    }
    val shortcutsLoading = shortcutTargetApp != null &&
        shortcutsState?.appId == shortcutTargetApp.id &&
        shortcutsState?.loading == true

    val isSearching = query.isNotBlank()
    val showTopArea = !isSearching && (
        settings.showAtAGlance ||
            settings.widgets.isNotEmpty() ||
            settings.weatherMode == WeatherMode.WIDGET_ONLY
        )

    val openSettingsAction: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        viewModel.openSettings()
    }

    val openWidgetPickerFromHome: (String?) -> Unit = { filter ->
        prepareOverlay()
        onAddWidget(filter)
    }

    // Transparent root over the system wallpaper + a single configurable dim scrim.
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = settings.wallpaperScrimAlpha))
                .pointerInput(anyOverlayOpen) {
                    if (!anyOverlayOpen) {
                        detectTapGestures(
                            onLongPress = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                prepareOverlay()
                                showHomeMenu = true
                            },
                        )
                    }
                },
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .then(swipeDownToHideModifier),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val maxTopHeight = (maxHeight * 0.56f).coerceAtLeast(180.dp)

                Column(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(
                        visible = showTopArea,
                        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(120)) + shrinkVertically(tween(180)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxTopHeight)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                                .padding(top = 14.dp, bottom = 4.dp),
                        ) {
                            if (settings.showAtAGlance) {
                                AtAGlanceSection(
                                    settings = settings,
                                    calendarPermissionGranted = calendarPermissionGranted,
                                    calendarEvents = calendarEvents,
                                    weather = weather,
                                    weatherLoading = weatherLoading,
                                    weatherError = weatherError,
                                    onClockClick = viewModel::openClockApp,
                                    onCalendarClick = { millis -> viewModel.openCalendarApp(millis) },
                                    onWeatherClick = viewModel::openWeatherApp,
                                    onWeatherRefresh = viewModel::refreshWeatherNow,
                                    onWeatherSettingsClick = openSettingsAction,
                                    nowPlaying = if (settings.nowPlayingEnabled) nowPlaying else null,
                                    onNowPlayingOpen = viewModel::openNowPlayingPlayer,
                                    onNowPlayingPrevious = viewModel::nowPlayingPrevious,
                                    onNowPlayingToggle = viewModel::nowPlayingToggle,
                                    onNowPlayingNext = viewModel::nowPlayingNext,
                                )
                            }
                            if (settings.widgets.isNotEmpty() || settings.weatherMode == WeatherMode.WIDGET_ONLY) {
                                WidgetsTopArea(
                                    slots = settings.widgets,
                                    weatherMode = settings.weatherMode,
                                    widgetHost = viewModel.widgetHost,
                                    onAddWidget = openWidgetPickerFromHome,
                                    onLongPressWidget = { slot ->
                                        prepareOverlay()
                                        widgetOptionsId = slot.appWidgetId
                                    },
                                    onInvalidSlot = { invalidId -> viewModel.removeWidgetSlot(invalidId) },
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = isSearching,
                        transitionSpec = {
                            fadeIn(tween(170)) togetherWith fadeOut(tween(110))
                        },
                        label = "middleZone",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) { searching ->
                        if (searching) {
                            SearchModeContent(
                                query = query,
                                results = results,
                                contactResults = contactResults,
                                fileResults = fileResults,
                                webEngine = settings.webSearchEngine,
                                whatsappAvailable = whatsappAvailable,
                                onLaunchApp = { app ->
                                    focusManager.clearFocus()
                                    viewModel.launchApp(app)
                                },
                                onLongPressApp = { app ->
                                    prepareOverlay()
                                    appMenuApp = app
                                },
                                onOpenWebUrl = viewModel::openWebUrl,
                                onOpenContact = viewModel::openContactCard,
                                onCallContact = viewModel::dialContact,
                                onSmsContact = viewModel::smsContact,
                                onWhatsAppContact = viewModel::openWhatsApp,
                                onOpenFile = viewModel::openIndexedFile,
                            )
                        } else {
                            FavoritesIdleZone(
                                items = resolvedFavorites,
                                displayMode = settings.favoritesDisplayMode,
                                iconSize = settings.favoriteIconSizeDp.dp,
                                columns = settings.favoriteColumns,
                                showLabels = settings.showFavoriteLabels,
                                onLaunchApp = { app -> viewModel.launchApp(app) },
                                onOpenFolder = { folderItem ->
                                    prepareOverlay()
                                    folderSheetRequest = FolderSheetRequest(folderItem.folder.id, startEditing = false)
                                },
                                onLongPressApp = { appItem ->
                                    prepareOverlay()
                                    favoriteMenuTarget = FavoriteMenuTarget(appItem.itemId)
                                },
                                onLongPressFolder = { folderItem ->
                                    prepareOverlay()
                                    favoriteMenuTarget = FavoriteMenuTarget(folderItem.itemId)
                                },
                            )
                        }
                    }

                    SearchBar(
                        query = query,
                        onQueryChange = viewModel::onQueryChange,
                        onSearchAction = {
                            val topMatch = results.firstOrNull()
                            if (topMatch != null) {
                                focusManager.clearFocus()
                                viewModel.launchApp(topMatch)
                            }
                        },
                        onClear = {
                            viewModel.clearQuery()
                            runCatching { focusRequester.requestFocus() }
                            keyboardController?.show()
                        },
                        onSettingsClick = openSettingsAction,
                        onAppsClick = {
                            prepareOverlay()
                            showAzDrawer = true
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

        if (showAzDrawer) {
            AppDrawerOverlay(
                apps = drawerApps,
                onLaunchApp = { app ->
                    showAzDrawer = false
                    viewModel.launchApp(app)
                },
                onClose = { closeDrawerAndRestoreKeyboard() },
            )
        }
    }

    // --- Overlays ---------------------------------------------------------------------------

    val activeFolderRequest = folderSheetRequest
    if (activeFolderRequest != null) {
        val folder = favorites.items.firstOrNull {
            it.type == FavoriteItemType.FOLDER && it.folder?.id == activeFolderRequest.folderId
        }?.folder
        if (folder == null) {
            LaunchedEffect(activeFolderRequest.folderId) {
                folderSheetRequest = null
            }
        } else {
            val folderApps = remember(folder, appsById) {
                folder.appKeys.mapNotNull { key -> appsById[key] }.distinctBy { it.id }
            }
            FolderSheet(
                folder = folder,
                folderApps = folderApps,
                allApps = apps,
                initialEditing = activeFolderRequest.startEditing,
                onDismiss = { closeOverlayAndRestoreKeyboard() },
                onLaunchApp = { app ->
                    closeOverlayForLaunch()
                    viewModel.launchApp(app)
                },
                onRename = { name -> viewModel.renameFolder(folder.id, name) },
                onToggleApp = { componentKey -> viewModel.toggleAppInFolder(folder.id, componentKey) },
            )
        }
    }

    val menuApp = appMenuApp
    if (menuApp != null) {
        AppContextMenuSheet(
            app = menuApp,
            isFavorite = FavoritesOps.isPinned(favorites, menuApp.id),
            shortcuts = activeShortcuts,
            shortcutsLoading = shortcutsLoading,
            onShortcutClick = { shortcut ->
                closeOverlayForLaunch()
                viewModel.launchShortcut(menuApp, shortcut)
            },
            onToggleFavorite = {
                viewModel.toggleFavorite(menuApp)
                closeOverlayAndRestoreKeyboard()
            },
            onAddToFolder = {
                appMenuApp = null
                addToFolderApp = menuApp
            },
            onEditAliases = {
                appMenuApp = null
                editAliasesApp = menuApp
            },
            onHideApp = {
                closeOverlayAndRestoreKeyboard()
                viewModel.hideApp(menuApp.id)
            },
            onAppInfo = {
                closeOverlayForLaunch()
                viewModel.openAppInfo(menuApp.packageName)
            },
            onDismiss = { closeOverlayAndRestoreKeyboard() },
        )
    }

    val favoriteMenu = favoriteMenuTarget
    if (favoriteMenu != null) {
        val sortedItems = favorites.sortedItems
        val index = sortedItems.indexOfFirst { it.id == favoriteMenu.itemId }
        if (index == -1) {
            LaunchedEffect(favoriteMenu.itemId) { favoriteMenuTarget = null }
        } else {
            val favItem = sortedItems[index]
            val displayItem = resolvedFavorites.firstOrNull { it.itemId == favItem.id }
            val isFolder = favItem.type == FavoriteItemType.FOLDER
            val folder = favItem.folder
            val favoriteApp = (displayItem as? FavoriteDisplayItem.App)?.app
            val title = when (displayItem) {
                is FavoriteDisplayItem.App -> displayItem.app.label
                is FavoriteDisplayItem.Folder -> displayItem.folder.name
                null -> when (favItem.type) {
                    FavoriteItemType.APP -> favItem.app?.packageName ?: favItem.id
                    FavoriteItemType.FOLDER -> favItem.folder?.name ?: favItem.id
                }
            }
            val subtitle = stringResource(
                if (isFolder) R.string.favorite_kind_folder else R.string.favorite_kind_app,
            )
            FavoriteItemActionsSheet(
                title = title,
                subtitle = subtitle,
                leading = {
                    when (displayItem) {
                        is FavoriteDisplayItem.App -> AppIcon(app = displayItem.app, size = 48.dp)
                        is FavoriteDisplayItem.Folder -> Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        null -> Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                isFolder = isFolder,
                canMoveLeft = index > 0,
                canMoveRight = index < sortedItems.lastIndex,
                onMoveLeft = { viewModel.moveFavoriteItem(favItem.id, -1) },
                onMoveRight = { viewModel.moveFavoriteItem(favItem.id, 1) },
                onRenameFolder = if (isFolder && folder != null) {
                    {
                        favoriteMenuTarget = null
                        renameFolderTarget = folder
                    }
                } else {
                    null
                },
                onEditFolderApps = if (isFolder && folder != null) {
                    {
                        favoriteMenuTarget = null
                        folderSheetRequest = FolderSheetRequest(folder.id, startEditing = true)
                    }
                } else {
                    null
                },
                onRemove = {
                    closeOverlayAndRestoreKeyboard()
                    viewModel.removeFavoriteItem(favItem.id)
                },
                onDismiss = { closeOverlayAndRestoreKeyboard() },
                shortcuts = if (favoriteApp != null) activeShortcuts else emptyList(),
                shortcutsLoading = favoriteApp != null && shortcutsLoading,
                onShortcutClick = { shortcut ->
                    favoriteApp?.let { app ->
                        closeOverlayForLaunch()
                        viewModel.launchShortcut(app, shortcut)
                    }
                },
                onAddToFolder = favoriteApp?.let { app ->
                    {
                        favoriteMenuTarget = null
                        addToFolderApp = app
                    }
                },
                onEditAliases = favoriteApp?.let { app ->
                    {
                        favoriteMenuTarget = null
                        editAliasesApp = app
                    }
                },
                onHideApp = favoriteApp?.let { app ->
                    {
                        closeOverlayAndRestoreKeyboard()
                        viewModel.hideApp(app.id)
                    }
                },
                onAppInfo = favoriteApp?.let { app ->
                    {
                        closeOverlayForLaunch()
                        viewModel.openAppInfo(app.packageName)
                    }
                },
            )
        }
    }

    val aliasApp = editAliasesApp
    if (aliasApp != null) {
        EditAliasesDialog(
            app = aliasApp,
            initialAliases = customization.aliases[aliasApp.id].orEmpty(),
            onSave = { rawInput ->
                viewModel.setAppAliases(aliasApp.id, rawInput)
                closeOverlayAndRestoreKeyboard()
            },
            onDismiss = { closeOverlayAndRestoreKeyboard() },
        )
    }

    val folderToRename = renameFolderTarget
    if (folderToRename != null) {
        TextInputDialog(
            title = stringResource(R.string.rename_folder_title),
            label = stringResource(R.string.folder_name_label),
            initialValue = folderToRename.name,
            confirmLabel = stringResource(R.string.save),
            onConfirm = { name ->
                viewModel.renameFolder(folderToRename.id, name)
                closeOverlayAndRestoreKeyboard()
            },
            onDismiss = { closeOverlayAndRestoreKeyboard() },
        )
    }

    val folderAddApp = addToFolderApp
    if (folderAddApp != null) {
        AddToFolderDialog(
            app = folderAddApp,
            favorites = favorites,
            onToggleFolder = { folderId -> viewModel.toggleAppInFolder(folderId, folderAddApp.id) },
            onCreateFolder = { name -> viewModel.createFolder(name, initialAppKey = folderAddApp.id) },
            onDismiss = { closeOverlayAndRestoreKeyboard() },
        )
    }

    if (showHomeMenu) {
        HomeQuickMenuSheet(
            onOpenSettings = {
                showHomeMenu = false
                openSettingsAction()
            },
            onRunSetupGuide = {
                showHomeMenu = false
                viewModel.restartOnboarding()
            },
            onDismiss = {
                showHomeMenu = false
                closeOverlayAndRestoreKeyboard()
            },
        )
    }

    val activeWidgetId = widgetOptionsId
    if (activeWidgetId != null) {
        val slot = settings.widgets.firstOrNull { it.appWidgetId == activeWidgetId }
        if (slot == null) {
            LaunchedEffect(activeWidgetId) { widgetOptionsId = null }
        } else {
            WidgetOptionsSheet(
                slot = slot,
                onHeightChange = { height -> viewModel.updateWidgetHeight(activeWidgetId, height) },
                onRemove = {
                    viewModel.removeWidgetSlot(activeWidgetId)
                    closeOverlayAndRestoreKeyboard()
                },
                onDismiss = { closeOverlayAndRestoreKeyboard() },
            )
        }
    }
}

@Composable
private fun SearchModeContent(
    query: String,
    results: List<AppEntry>,
    contactResults: List<ContactEntry>,
    fileResults: List<FileEntry>,
    webEngine: WebSearchEngine,
    whatsappAvailable: Boolean,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenWebUrl: (String) -> Unit,
    onOpenContact: (ContactEntry) -> Unit,
    onCallContact: (ContactEntry) -> Unit,
    onSmsContact: (ContactEntry) -> Unit,
    onWhatsAppContact: (ContactEntry) -> Unit,
    onOpenFile: (FileEntry) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val inlineResult = remember(query) { InlineCalculator.evaluate(query) }
    val context = LocalContext.current
    val noAppMessage = stringResource(R.string.files_no_app_to_open)
    val hasAnyResults = results.isNotEmpty() || contactResults.isNotEmpty() || fileResults.isNotEmpty()

    Column(modifier = modifier.fillMaxSize()) {
        if (webEngine != WebSearchEngine.OFF) {
            WebSearchPillsRow(
                engine = webEngine,
                query = query,
                onOpenUrl = onOpenWebUrl,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                hasAnyResults -> SearchResultsList(
                    results = results,
                    contactResults = contactResults,
                    fileResults = fileResults,
                    whatsappAvailable = whatsappAvailable,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    onOpenContact = onOpenContact,
                    onCallContact = onCallContact,
                    onSmsContact = onSmsContact,
                    onWhatsAppContact = onWhatsAppContact,
                    onOpenFile = { file ->
                        if (!onOpenFile(file)) {
                            Toast.makeText(context, noAppMessage, Toast.LENGTH_SHORT).show()
                        }
                    },
                )

                inlineResult == null -> NoResults(query = query)
                else -> Unit
            }
        }

        if (inlineResult != null) {
            InlineCalculatorCard(
                result = inlineResult,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 6.dp),
            )
        }
    }
}

@Composable
private fun WebSearchPillsRow(
    engine: WebSearchEngine,
    query: String,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val searchUrl = remember(engine, query) { WebSearch.searchUrl(engine, query) }
    val mapsUrl = remember(query) { WebSearch.mapsUrl(query) }
    val storeUrl = remember(query) { WebSearch.playStoreUrl(query) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (searchUrl != null) {
            WebSearchPill(
                icon = Icons.Filled.Search,
                label = stringResource(R.string.web_pill_search),
                onClick = { onOpenUrl(searchUrl) },
            )
        }
        if (mapsUrl != null) {
            WebSearchPill(
                icon = Icons.Filled.Map,
                label = stringResource(R.string.web_pill_maps),
                onClick = { onOpenUrl(mapsUrl) },
            )
        }
        if (storeUrl != null) {
            WebSearchPill(
                icon = Icons.Filled.Shop,
                label = stringResource(R.string.web_pill_store),
                onClick = { onOpenUrl(storeUrl) },
            )
        }
    }
}

@Composable
private fun WebSearchPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun InlineCalculatorCard(
    result: InlineResult,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val copiedMessage = stringResource(R.string.calculator_copied_to_clipboard)

    Surface(
        onClick = {
            clipboard.setText(AnnotatedString(result.clipboardValue))
            Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
        },
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Calculate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.expression,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = result.displayValue,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = stringResource(R.string.calculator_copy),
                tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                modifier = Modifier.size(20.dp),
            )
        }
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
            style = MaterialTheme.typography.bodyLarge.copy(
                color = Color.White.copy(alpha = 0.9f),
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = Color.Black.copy(alpha = 0.55f),
                    offset = androidx.compose.ui.geometry.Offset(0f, 2f),
                    blurRadius = 8f,
                ),
            ),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SearchResultsList(
    results: List<AppEntry>,
    contactResults: List<ContactEntry>,
    fileResults: List<FileEntry>,
    whatsappAvailable: Boolean,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenContact: (ContactEntry) -> Unit,
    onCallContact: (ContactEntry) -> Unit,
    onSmsContact: (ContactEntry) -> Unit,
    onWhatsAppContact: (ContactEntry) -> Unit,
    onOpenFile: (FileEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    // reverseLayout = true anchors results to the bottom: index 0 (#1 app match) sits directly
    // above the search bar/thumb, with contact and file groups stacked cleanly above apps.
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
                onLongClick = { onLongPressApp(app) },
            )
        }
        if (contactResults.isNotEmpty()) {
            item(key = "contacts_group") {
                ContactsResultGroup(
                    contacts = contactResults,
                    whatsappAvailable = whatsappAvailable,
                    onOpenContact = onOpenContact,
                    onCall = onCallContact,
                    onSms = onSmsContact,
                    onWhatsApp = onWhatsAppContact,
                )
            }
        }
        if (fileResults.isNotEmpty()) {
            item(key = "files_group") {
                FilesResultGroup(
                    files = fileResults,
                    onOpenFile = onOpenFile,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppResultRow(
    app: AppEntry,
    isTopMatch: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(20.dp)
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
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            ),
        shape = shape,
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
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchAction: () -> Unit,
    onClear: () -> Unit,
    onSettingsClick: () -> Unit,
    onAppsClick: () -> Unit,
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
                // Observe taps in the Initial pass without consuming them so a single tap always
                // re-requests focus and raises the keyboard after it was hidden, while taps on
                // the clear/settings buttons and text cursor placement still work.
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

            IconButton(onClick = onAppsClick) {
                Icon(
                    imageVector = Icons.Filled.Apps,
                    contentDescription = stringResource(R.string.apps_drawer_open),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
