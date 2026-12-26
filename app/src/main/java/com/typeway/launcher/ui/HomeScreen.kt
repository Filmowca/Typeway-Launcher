package com.typeway.launcher.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.LauncherViewModel
import com.typeway.launcher.R
import com.typeway.launcher.calendar.UpcomingEvent
import com.typeway.launcher.data.AppCustomization
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.AppEntryKind
import com.typeway.launcher.data.CustomWebShortcut
import com.typeway.launcher.data.FavoriteFolder
import com.typeway.launcher.data.FavoriteItemType
import com.typeway.launcher.data.FavoritesConfig
import com.typeway.launcher.data.FavoritesOps
import com.typeway.launcher.data.HomeButtonAction
import com.typeway.launcher.data.HomeSwipeAction
import com.typeway.launcher.data.QuickNote
import com.typeway.launcher.data.QuickNotesOps
import com.typeway.launcher.data.SupportReminderDecision
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.data.WebShortcutUrlUtils
import com.typeway.launcher.media.NowPlayingState
import com.typeway.launcher.search.ContactEntry
import com.typeway.launcher.search.DirectCommand
import com.typeway.launcher.search.DirectCommandParser
import com.typeway.launcher.search.FileEntry
import com.typeway.launcher.search.InlineCalculator
import com.typeway.launcher.search.HiddenAppsAccess
import com.typeway.launcher.search.InlineResult
import com.typeway.launcher.search.ResolvedSearchBang
import com.typeway.launcher.search.SearchBangParser
import com.typeway.launcher.search.SearchOrderInput
import com.typeway.launcher.search.SearchOrderPlanner
import com.typeway.launcher.search.SearchResultGroup
import com.typeway.launcher.search.SearchSlot
import com.typeway.launcher.search.SearchableAppShortcut
import com.typeway.launcher.search.SystemActionId
import com.typeway.launcher.search.SystemActionMatch
import com.typeway.launcher.search.SystemActionsProvider
import com.typeway.launcher.search.WebSearch
import com.typeway.launcher.search.WebSearchEngine
import com.typeway.launcher.security.rememberHiddenAppsUnlockRequest
import com.typeway.launcher.service.AccessibilityStatus
import com.typeway.launcher.service.NotificationShadeHelper
import com.typeway.launcher.ui.components.AppIcon
import com.typeway.launcher.ui.components.LocalFrostedGlassEnabled
import com.typeway.launcher.ui.components.LocalTextOnlyMode
import com.typeway.launcher.ui.components.NotificationBadge
import com.typeway.launcher.ui.components.rememberTypewayHaptics
import com.typeway.launcher.ui.home.AddToFolderDialog
import com.typeway.launcher.ui.home.AppDrawerOverlay
import com.typeway.launcher.ui.home.AppContextMenuSheet
import com.typeway.launcher.ui.home.AtAGlanceSection
import com.typeway.launcher.ui.home.CalendarEventSearchRow
import com.typeway.launcher.ui.home.ContactSearchResultRow
import com.typeway.launcher.ui.home.CustomIconPickerSheet
import com.typeway.launcher.ui.home.DirectCommandResultCard
import com.typeway.launcher.ui.home.EditAliasesDialog
import com.typeway.launcher.ui.home.EditAppLabelDialog
import com.typeway.launcher.ui.home.FavoriteDisplayItem
import com.typeway.launcher.ui.home.FavoriteItemActionsSheet
import com.typeway.launcher.ui.home.FavoritesIdleZone
import com.typeway.launcher.ui.home.FileSearchResultRow
import com.typeway.launcher.ui.home.FolderSheet
import com.typeway.launcher.ui.home.HomeFocusPolicy
import com.typeway.launcher.ui.home.HomeFocusState
import com.typeway.launcher.ui.home.HomeQuickMenuSheet
import com.typeway.launcher.ui.home.MindfulDelayDialog
import com.typeway.launcher.ui.home.MindfulDelayPolicy
import com.typeway.launcher.ui.home.QuickNoteCreateCard
import com.typeway.launcher.ui.home.QuickNoteResultRow
import com.typeway.launcher.ui.home.SearchBangResultCard
import com.typeway.launcher.ui.home.SearchGroupLabel
import com.typeway.launcher.ui.home.SearchableShortcutRow
import com.typeway.launcher.ui.home.SupportReminderDialog
import com.typeway.launcher.ui.home.SystemActionResultRow
import com.typeway.launcher.ui.home.TextInputDialog
import com.typeway.launcher.ui.home.UsageAccessPermissionDialog
import com.typeway.launcher.ui.home.WIDGET_STACK_INDICATOR_SPACE
import com.typeway.launcher.ui.home.WeatherWidgetOnlyPrompt
import com.typeway.launcher.ui.home.WebShortcutDialog
import com.typeway.launcher.ui.home.HomeStackPlanner
import com.typeway.launcher.ui.home.HomeWidgetStackPanel
import com.typeway.launcher.ui.home.WidgetOptionsSheet
import com.typeway.launcher.ui.home.desiredHeightDp
import com.typeway.launcher.ui.home.isHomeStackPanelVisible
import com.typeway.launcher.ui.home.computeFavoritesLayoutMetrics
import com.typeway.launcher.ui.settings.AppPickerSheet
import com.typeway.launcher.ui.settings.SettingsCategory
import com.typeway.launcher.ui.system.KeyboardUtils
import com.typeway.launcher.ui.system.OverlayBackHandler
import com.typeway.launcher.ui.theme.LocalAmoledBlack
import com.typeway.launcher.ui.theme.LocalHomeOverlayPalette
import com.typeway.launcher.ui.theme.rememberHomeOverlayPalette
import com.typeway.launcher.usage.UsageStatsAccess
import com.typeway.launcher.weather.WeatherError
import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.weather.WeatherSnapshot
import com.typeway.launcher.widget.WidgetStackPlacement
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun HomeRoute(
    viewModel: LauncherViewModel,
    settings: UserSettings,
    rootOverlayOpen: Boolean,
    homeResetTick: Long,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
    onShowIme: () -> Unit = {},
    onAllAppsOpenChanged: (Boolean) -> Unit = {},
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
    val flashlightOn by viewModel.flashlightOn.collectAsStateWithLifecycle()
    val hiddenAppsUnlocked by viewModel.hiddenAppsUnlocked.collectAsStateWithLifecycle()
    val aToZTopStripApps by viewModel.aToZTopStripApps.collectAsStateWithLifecycle()
    val supportReminderDecision by viewModel.supportReminderDecision.collectAsStateWithLifecycle()
    val homeOverlayPalette = rememberHomeOverlayPalette(settings.homeTextColor)

    CompositionLocalProvider(LocalHomeOverlayPalette provides homeOverlayPalette) {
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
            flashlightOn = flashlightOn,
            hiddenAppsUnlocked = hiddenAppsUnlocked,
            aToZTopStripApps = aToZTopStripApps,
            rootOverlayOpen = rootOverlayOpen,
            homeResetTick = homeResetTick,
            supportReminderDecision = supportReminderDecision,
            onShowIme = onShowIme,
            onAllAppsOpenChanged = onAllAppsOpenChanged,
            onAddWidget = onAddWidget,
            modifier = modifier,
        )
    }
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
    flashlightOn: Boolean,
    hiddenAppsUnlocked: Boolean,
    aToZTopStripApps: List<AppEntry>,
    rootOverlayOpen: Boolean,
    homeResetTick: Long,
    supportReminderDecision: SupportReminderDecision?,
    onShowIme: () -> Unit,
    onAllAppsOpenChanged: (Boolean) -> Unit,
    onAddWidget: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val currentOnResume by rememberUpdatedState(viewModel::onResume)
    val currentOnShowIme by rememberUpdatedState(onShowIme)
    val typewayHaptics = rememberTypewayHaptics()
    val imeVisible = WindowInsets.isImeVisible
    val shortcutsState by viewModel.shortcutsState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val calculatorCopiedMessage = stringResource(R.string.calculator_copied_to_clipboard)
    val noAppMessage = stringResource(R.string.files_no_app_to_open)
    val quickActionUnavailableMessage = stringResource(R.string.quick_action_unavailable)
    val flashlightUnavailableMessage = stringResource(R.string.quick_action_flashlight_unavailable)
    val hiddenAuthNoLockMessage = stringResource(R.string.hidden_apps_auth_no_lock)
    val hiddenAuthFailedMessage = stringResource(R.string.hidden_apps_auth_failed)
    val shadeHintMessage = stringResource(R.string.notification_shade_hint)
    val shadeHintAction = stringResource(R.string.notification_shade_hint_action)
    val lockScreenUnavailableMessage = stringResource(R.string.gesture_lock_screen_unavailable)
    val snackbarHostState = remember { SnackbarHostState() }
    var resumeTick by remember { mutableIntStateOf(0) }

    // --- Overlay state (sheets, dialogs). While any overlay is open we pause keyboard lock. ---
    var folderSheetRequest by remember { mutableStateOf<FolderSheetRequest?>(null) }
    var appMenuApp by remember { mutableStateOf<AppEntry?>(null) }
    var favoriteMenuTarget by remember { mutableStateOf<FavoriteMenuTarget?>(null) }
    var addToFolderApp by remember { mutableStateOf<AppEntry?>(null) }
    var editAliasesApp by remember { mutableStateOf<AppEntry?>(null) }
    var renameFolderTarget by remember { mutableStateOf<FavoriteFolder?>(null) }
    var widgetOptionsId by remember { mutableStateOf<Int?>(null) }
    var isAllAppsOpen by remember { mutableStateOf(false) }
    var showHomeMenu by remember { mutableStateOf(false) }
    var showCreateWebShortcutDialog by remember { mutableStateOf(false) }
    var editingWebShortcut by remember { mutableStateOf<CustomWebShortcut?>(null) }
    var showUsageAccessDialog by remember { mutableStateOf(false) }
    var mindfulDelayTargetApp by remember { mutableStateOf<AppEntry?>(null) }
    var renameAppTarget by remember { mutableStateOf<AppEntry?>(null) }
    var customIconTarget by remember { mutableStateOf<AppEntry?>(null) }
    var swipeUpPickerItemId by remember { mutableStateOf<String?>(null) }
    val installedBrowsers by viewModel.installedBrowsers.collectAsStateWithLifecycle()
    val quickNotes by viewModel.quickNotes.collectAsStateWithLifecycle()
    val customSearchBangs by viewModel.customSearchBangs.collectAsStateWithLifecycle()
    val currencyRates by viewModel.currencyRates.collectAsStateWithLifecycle()
    val activeNotifications by viewModel.activeNotifications.collectAsStateWithLifecycle()
    val notificationCounts by viewModel.notificationCounts.collectAsStateWithLifecycle()
    val shortcutResults by viewModel.shortcutResults.collectAsStateWithLifecycle()
    val calendarEventResults by viewModel.calendarEventResults.collectAsStateWithLifecycle()
    val quickNoteResults by viewModel.quickNoteResults.collectAsStateWithLifecycle()
    val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()
    val shortcutPinnedToast = stringResource(R.string.pin_shortcut_added_toast)
    val usageReminderOnToast = stringResource(R.string.usage_reminder_enabled_toast)
    val usageReminderOffToast = stringResource(R.string.usage_reminder_disabled_toast)
    val quickNoteSavedToast = stringResource(R.string.quick_note_saved_toast)
    val quickNoteCopiedToast = stringResource(R.string.quick_note_copied_toast)
    val appSuspendedToast = stringResource(R.string.app_suspended_toast)
    val mindfulOnToast = stringResource(R.string.mindful_delay_enabled_toast)
    val mindfulOffToast = stringResource(R.string.mindful_delay_disabled_toast)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ ->
        if (!UsageStatsAccess.isUsageAccessGranted(context) && !AccessibilityStatus.isEnabled(context)) {
            showUsageAccessDialog = true
        }
    }

    fun handleToggleUsageReminder(app: AppEntry) {
        val pkg = app.packageName
        if (pkg.isBlank() || pkg == context.packageName) return
        val currentlyActive = pkg in settings.usageReminderPackages
        if (currentlyActive) {
            viewModel.toggleUsageReminderForPackage(pkg)
            Toast.makeText(context, usageReminderOffToast, Toast.LENGTH_SHORT).show()
            return
        }
        if (!settings.usageRemindersEnabled) {
            viewModel.setUsageRemindersEnabled(true)
        }
        viewModel.toggleUsageReminderForPackage(pkg)
        Toast.makeText(context, usageReminderOnToast, Toast.LENGTH_SHORT).show()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !UsageStatsAccess.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (!UsageStatsAccess.isUsageAccessGranted(context) &&
            !AccessibilityStatus.isEnabled(context)
        ) {
            showUsageAccessDialog = true
        }
    }

    val overlayOpen = folderSheetRequest != null ||
        appMenuApp != null ||
        favoriteMenuTarget != null ||
        addToFolderApp != null ||
        editAliasesApp != null ||
        renameFolderTarget != null ||
        widgetOptionsId != null ||
        isAllAppsOpen ||
        showHomeMenu ||
        showCreateWebShortcutDialog ||
        editingWebShortcut != null ||
        showUsageAccessDialog ||
        mindfulDelayTargetApp != null ||
        renameAppTarget != null ||
        customIconTarget != null ||
        swipeUpPickerItemId != null
    val anyOverlayOpen = overlayOpen || rootOverlayOpen
    val currentFocusState by rememberUpdatedState(
        HomeFocusState(isAllAppsOpen = isAllAppsOpen, isAnyOverlayOpen = anyOverlayOpen),
    )

    fun canAutoFocusSearch(): Boolean = HomeFocusPolicy.shouldRequestSearchFocus(currentFocusState)

    fun canAutoShowKeyboard(): Boolean = HomeFocusPolicy.shouldShowKeyboard(currentFocusState)

    fun hideKeyboardCompletely() {
        focusManager.clearFocus(force = true)
        KeyboardUtils.hideKeyboard(view, keyboardController)
    }

    fun prepareOverlay() {
        hideKeyboardCompletely()
    }

    fun openAppDrawer() {
        // Unconditional, triple-layer keyboard dismissal + disabled search focus before showing
        // the A–Z drawer. Never gated by a preference so SwiftKey/Samsung Keyboard cannot stay up.
        hideKeyboardCompletely()
        isAllAppsOpen = true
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
        showCreateWebShortcutDialog = false
        editingWebShortcut = null
        showUsageAccessDialog = false
        mindfulDelayTargetApp = null
        renameAppTarget = null
        customIconTarget = null
        swipeUpPickerItemId = null
    }

    fun closeOverlayForLaunch() {
        clearOverlayStates()
        isAllAppsOpen = false
        focusManager.clearFocus(force = true)
    }

    fun requestLaunchApp(app: AppEntry) {
        if (settings.showAppStatusBadgesEnabled && app.isSuspended) {
            Toast.makeText(context, appSuspendedToast, Toast.LENGTH_SHORT).show()
        }
        if (MindfulDelayPolicy.shouldIntercept(
                enabled = settings.mindfulDelayEnabled,
                selectedPackages = settings.mindfulDelayPackages,
                packageName = app.packageName,
            )
        ) {
            closeOverlayForLaunch()
            hideKeyboardCompletely()
            mindfulDelayTargetApp = app
            return
        }
        focusManager.clearFocus(force = true)
        viewModel.launchApp(app)
    }

    fun restoreSearchFocusAndKeyboard(forceSystemIme: Boolean = false) {
        scope.launch {
            delay(FOCUS_DELAY_MS)
            if (!canAutoFocusSearch()) return@launch
            runCatching { focusRequester.requestFocus() }
            delay(KEYBOARD_DELAY_MS)
            if (!canAutoShowKeyboard()) return@launch
            keyboardController?.show()
            if (forceSystemIme) {
                delay(KEYBOARD_DELAY_MS)
                if (!canAutoShowKeyboard()) return@launch
                runCatching { currentOnShowIme() }
            }
        }
    }

    fun closeOverlayAndRestoreKeyboard() {
        clearOverlayStates()
        restoreSearchFocusAndKeyboard()
    }

    fun closeDrawerAndRestoreKeyboard() {
        isAllAppsOpen = false
        restoreSearchFocusAndKeyboard()
    }

    fun closeAllOverlays() {
        clearOverlayStates()
        isAllAppsOpen = false
    }

    // Every system Home press emits a fresh tick: always close overlays first, then run the
    // configured action. The default resets the search/query state and raises the keyboard.
    LaunchedEffect(homeResetTick) {
        if (homeResetTick <= 0L) return@LaunchedEffect
        closeAllOverlays()
        when (settings.homeButtonAction) {
            HomeButtonAction.RESET_AND_SHOW_KEYBOARD -> {
                viewModel.clearQuery()
                restoreSearchFocusAndKeyboard(forceSystemIme = true)
            }

            HomeButtonAction.OPEN_AZ_DRAWER -> {
                openAppDrawer()
            }

            HomeButtonAction.NOTHING -> Unit
        }
    }

    // Safety net: once the A–Z drawer is composed, dismiss the IME again after a short frame so
    // third-party keyboards cannot bounce back on top of the drawer. Also inform MainActivity so
    // the pre-IME Back interceptor (API 26–32) never steals Back while the drawer is open.
    LaunchedEffect(isAllAppsOpen) {
        onAllAppsOpenChanged(isAllAppsOpen)
        if (isAllAppsOpen) {
            hideKeyboardCompletely()
            delay(DRAWER_IME_SETTLE_DELAY_MS)
            if (isAllAppsOpen) {
                hideKeyboardCompletely()
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { onAllAppsOpenChanged(false) }
    }

    // Focus the search bar and raise the IME on every ON_RESUME (including returning from apps),
    // but never while the A–Z drawer or another overlay is open.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        currentOnResume()
        resumeTick += 1
        if (canAutoFocusSearch()) {
            restoreSearchFocusAndKeyboard()
        }
    }

    // First launch, or returning from Settings while the Activity itself never paused.
    LaunchedEffect(Unit) {
        if (canAutoFocusSearch()) {
            restoreSearchFocusAndKeyboard()
        }
    }

    // Restore the keyboard after the root widget-picker dialog closes on Home.
    var wasRootOverlayOpen by remember { mutableStateOf(rootOverlayOpen) }
    LaunchedEffect(rootOverlayOpen) {
        if (wasRootOverlayOpen && !rootOverlayOpen && canAutoFocusSearch()) {
            restoreSearchFocusAndKeyboard()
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
        if (canAutoFocusSearch()) {
            restoreSearchFocusAndKeyboard()
        }
    }

    // Locked mode safety net: re-show the IME if it disappears for another reason.
    var wasImeVisible by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible, settings.allowHidingKeyboard, isLaunching, anyOverlayOpen, isAllAppsOpen) {
        val focusState = HomeFocusState(isAllAppsOpen = isAllAppsOpen, isAnyOverlayOpen = anyOverlayOpen)
        val shouldKeepKeyboardOpen = wasImeVisible &&
            !imeVisible &&
            !settings.allowHidingKeyboard &&
            !isLaunching &&
            HomeFocusPolicy.shouldShowKeyboard(focusState) &&
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

        if (shouldKeepKeyboardOpen) {
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        }
        wasImeVisible = imeVisible
    }

    fun tryExpandNotificationShade() {
        if (NotificationShadeHelper.expandNotifications(context)) return
        if (snackbarHostState.currentSnackbarData != null) return
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = shadeHintMessage,
                actionLabel = shadeHintAction,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.openSettings(SettingsCategory.GESTURES_AND_PERMISSIONS)
            }
        }
    }

    // Downward swipe: hide the IME when allowed (existing M1 behavior); otherwise on idle Home
    // expand the notification shade when enabled. Horizontal swipes on widgets/favorites never
    // trigger it.
    val swipeDownModifier = Modifier.pointerInput(
        settings.allowHidingKeyboard,
        settings.swipeDownNotificationsEnabled,
        imeVisible,
        anyOverlayOpen,
        query.isEmpty(),
    ) {
        val hideIme = settings.allowHidingKeyboard && imeVisible
        val allowShade = settings.swipeDownNotificationsEnabled &&
            query.isEmpty() && !anyOverlayOpen && !hideIme
        if (!hideIme && !allowShade) return@pointerInput

        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val pointerId = down.id
            val startX = down.position.x
            val startY = down.position.y
            val hideThreshold = SWIPE_HIDE_THRESHOLD.toPx()
            val shadeThreshold = SWIPE_OPEN_SHADE_THRESHOLD.toPx()

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (!change.pressed) break

                val dx = change.position.x - startX
                val dy = change.position.y - startY

                if (hideIme) {
                    if (dy > hideThreshold && dy > abs(dx) * 1.2f) {
                        hideKeyboardCompletely()
                        break
                    }
                } else if (allowShade) {
                    if (dy > shadeThreshold && dy > abs(dx) * 1.3f) {
                        tryExpandNotificationShade()
                        break
                    }
                }
                if (abs(dx) > hideThreshold && abs(dx) > abs(dy)) break
            }
        }
    }

    // Upward swipe on idle Home opens the A–Z drawer, running in PointerEventPass.Final so any
    // Favorite icon with a configured swipe-up action consumes its upward drag first.
    val swipeUpForDrawerModifier = Modifier.pointerInput(
        anyOverlayOpen,
        query.isNotBlank(),
        settings.swipeUpDrawerEnabled,
    ) {
        if (anyOverlayOpen || query.isNotBlank() || !settings.swipeUpDrawerEnabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            val pointerId = down.id
            val startX = down.position.x
            val startY = down.position.y
            val threshold = SWIPE_OPEN_DRAWER_THRESHOLD.toPx()
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (change.isConsumed) break
                if (!change.pressed) break
                val dx = change.position.x - startX
                val dy = change.position.y - startY
                if (dy < -threshold && abs(dy) > abs(dx) * 1.2f) {
                    change.consume()
                    openAppDrawer()
                    break
                }
                if (abs(dx) > threshold && abs(dx) > abs(dy)) break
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

    val resolvedBang = remember(query, settings.searchBangsEnabled, customSearchBangs) {
        if (settings.searchBangsEnabled) SearchBangParser.parse(query, customSearchBangs) else null
    }
    val quickNoteDraft = remember(query, settings.quickNotesEnabled) {
        if (settings.quickNotesEnabled) QuickNotesOps.parseCreateCommand(query) else null
    }
    val directCommand = remember(query, settings.directPhoneAndTimerEnabled) {
        if (settings.directPhoneAndTimerEnabled) DirectCommandParser.parse(query) else null
    }
    val inlineResult = remember(query, settings.currencyConversionEnabled, currencyRates) {
        InlineCalculator.evaluate(
            input = query,
            currencyRates = if (settings.currencyConversionEnabled) currencyRates else null,
        )
    }
    val quickActionMatches = remember(query, settings.quickActionsEnabled) {
        if (settings.quickActionsEnabled) {
            SystemActionsProvider.match(query, limit = QUICK_ACTION_RESULT_LIMIT)
        } else {
            emptyList()
        }
    }
    val webSearchUrl = remember(settings.webSearchEngine, query) {
        WebSearch.searchUrl(settings.webSearchEngine, query)
    }
    val searchPlan = remember(
        query,
        results,
        quickActionMatches,
        contactResults,
        fileResults,
        inlineResult,
        webSearchUrl,
        resolvedBang,
        quickNoteDraft,
        directCommand,
        shortcutResults,
        calendarEventResults,
        quickNoteResults,
    ) {
        SearchOrderPlanner.plan(
            SearchOrderInput(
                hasCalculator = inlineResult != null,
                appIds = results.map { it.id },
                quickActionIds = quickActionMatches.map { it.action.name },
                exactQuickActionId = quickActionMatches.firstOrNull { it.exact }?.action?.name,
                contactIds = contactResults.map { it.contactId.toString() },
                fileIds = fileResults.map { it.uri },
                hasWebFallback = webSearchUrl != null,
                hasSearchBang = resolvedBang != null,
                hasQuickNoteCreate = quickNoteDraft != null,
                hasDirectCommand = directCommand != null,
                shortcutIds = shortcutResults.map { it.key },
                calendarEventIds = calendarEventResults.map { "${it.eventId}:${it.beginMillis}" },
                quickNoteIds = quickNoteResults.map { it.id },
            ),
        )
    }
    val appsByIdSearch = remember(results) { results.associateBy { it.id } }
    val quickMatchesById = remember(quickActionMatches) {
        quickActionMatches.associateBy { it.action.name }
    }
    val contactsById = remember(contactResults) { contactResults.associateBy { it.contactId.toString() } }
    val filesByUri = remember(fileResults) { fileResults.associateBy { it.uri } }
    val shortcutsByKey = remember(shortcutResults) { shortcutResults.associateBy { it.key } }
    val calendarEventsByKey = remember(calendarEventResults) {
        calendarEventResults.associateBy { "${it.eventId}:${it.beginMillis}" }
    }
    val quickNotesById = remember(quickNoteResults) { quickNoteResults.associateBy { it.id } }

    fun copyCalculatorResult(result: InlineResult) {
        clipboard.setText(AnnotatedString(result.clipboardValue))
        Toast.makeText(context, calculatorCopiedMessage, Toast.LENGTH_SHORT).show()
        typewayHaptics.confirm()
    }

    fun copyQuickNote(note: QuickNote) {
        clipboard.setText(AnnotatedString(note.text))
        Toast.makeText(context, quickNoteCopiedToast, Toast.LENGTH_SHORT).show()
        typewayHaptics.confirm()
    }

    fun saveQuickNoteDraft(text: String) {
        viewModel.addQuickNote(text)
        viewModel.clearQuery()
        Toast.makeText(context, quickNoteSavedToast, Toast.LENGTH_SHORT).show()
        typewayHaptics.confirm()
    }

    fun executeDirectCommand(cmd: DirectCommand) {
        when (cmd) {
            is DirectCommand.PhoneNumber -> {
                hideKeyboardCompletely()
                viewModel.dialPhoneNumber(cmd.dialNumber)
            }

            is DirectCommand.SetTimer -> {
                val ok = viewModel.setSystemTimer(cmd.durationSeconds, cmd.label)
                if (ok) {
                    if (settings.clearSearchOnAppLaunch) viewModel.clearQuery()
                    hideKeyboardCompletely()
                } else {
                    Toast.makeText(context, quickActionUnavailableMessage, Toast.LENGTH_SHORT).show()
                }
            }

            is DirectCommand.SetAlarm -> {
                val ok = viewModel.setSystemAlarm(cmd.hour, cmd.minute, cmd.label)
                if (ok) {
                    if (settings.clearSearchOnAppLaunch) viewModel.clearQuery()
                    hideKeyboardCompletely()
                } else {
                    Toast.makeText(context, quickActionUnavailableMessage, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun performQuickAction(action: SystemActionId) {
        val success = if (action == SystemActionId.FLASHLIGHT) {
            viewModel.toggleFlashlight()
        } else {
            viewModel.performSystemAction(action)
        }
        if (success) {
            if (action == SystemActionId.FLASHLIGHT) {
                typewayHaptics.confirm()
            } else {
                typewayHaptics.contextClick()
                hideKeyboardCompletely()
            }
        } else {
            Toast.makeText(
                context,
                if (action == SystemActionId.FLASHLIGHT) flashlightUnavailableMessage else quickActionUnavailableMessage,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun executeHomeSwipe(action: HomeSwipeAction, appPackage: String?) {
        when (action) {
            HomeSwipeAction.NONE -> Unit
            HomeSwipeAction.CAMERA -> {
                if (!viewModel.launchCamera()) {
                    Toast.makeText(context, quickActionUnavailableMessage, Toast.LENGTH_SHORT).show()
                }
            }

            HomeSwipeAction.FLASHLIGHT -> performQuickAction(SystemActionId.FLASHLIGHT)
            HomeSwipeAction.CALCULATOR -> {
                if (!viewModel.launchCalculatorApp()) {
                    Toast.makeText(context, quickActionUnavailableMessage, Toast.LENGTH_SHORT).show()
                }
            }

            HomeSwipeAction.AZ_DRAWER -> openAppDrawer()
            HomeSwipeAction.QUICK_NOTE -> {
                viewModel.onQueryChange("+ ")
                restoreSearchFocusAndKeyboard(forceSystemIme = true)
            }

            HomeSwipeAction.LAUNCH_APP -> {
                if (!viewModel.launchPackageFromSwipe(appPackage)) {
                    Toast.makeText(context, quickActionUnavailableMessage, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Horizontal swipe on idle Home background (D15), running in PointerEventPass.Final so
    // HorizontalPager (widgets/Now Playing) and LazyHorizontalGrid (Favorites) consume their
    // horizontal scrolls first without conflict.
    val hasHorizontalHomeSwipe = settings.swipeLeftAction != HomeSwipeAction.NONE ||
        settings.swipeRightAction != HomeSwipeAction.NONE
    val swipeHorizontalModifier = Modifier.pointerInput(
        anyOverlayOpen,
        query.isEmpty(),
        hasHorizontalHomeSwipe,
        settings.swipeLeftAction,
        settings.swipeLeftAppPackage,
        settings.swipeRightAction,
        settings.swipeRightAppPackage,
    ) {
        if (anyOverlayOpen || query.isNotEmpty() || !hasHorizontalHomeSwipe) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            val pointerId = down.id
            val startX = down.position.x
            val startY = down.position.y
            val threshold = SWIPE_HORIZONTAL_THRESHOLD.toPx()
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (change.isConsumed) break
                if (!change.pressed) break
                val dx = change.position.x - startX
                val dy = change.position.y - startY
                if (abs(dy) > threshold && abs(dy) > abs(dx)) break
                if (abs(dx) >= threshold && abs(dx) > abs(dy) * 1.3f) {
                    if (dx < 0f && settings.swipeLeftAction != HomeSwipeAction.NONE) {
                        change.consume()
                        typewayHaptics.confirm()
                        executeHomeSwipe(settings.swipeLeftAction, settings.swipeLeftAppPackage)
                        break
                    } else if (dx > 0f && settings.swipeRightAction != HomeSwipeAction.NONE) {
                        change.consume()
                        typewayHaptics.confirm()
                        executeHomeSwipe(settings.swipeRightAction, settings.swipeRightAppPackage)
                        break
                    }
                }
            }
        }
    }

    fun executeTopSearchResult() {
        if (!settings.enterLaunchesTopResult) return
        val top = searchPlan.firstOrNull() ?: return
        when (top) {
            SearchSlot.SearchBang -> resolvedBang?.let { bang ->
                if (settings.clearSearchOnAppLaunch) viewModel.clearQuery()
                viewModel.openWebUrl(bang.url)
            }

            SearchSlot.QuickNoteCreate -> quickNoteDraft?.let { saveQuickNoteDraft(it) }
            SearchSlot.DirectCommand -> directCommand?.let { executeDirectCommand(it) }
            SearchSlot.Calculator -> inlineResult?.let { copyCalculatorResult(it) }
            is SearchSlot.App -> appsByIdSearch[top.id]?.let { app -> requestLaunchApp(app) }
            is SearchSlot.AppShortcut -> shortcutsByKey[top.id]?.let { item ->
                appsById[item.appId]?.let { parent -> viewModel.launchShortcut(parent, item.shortcut) }
            }

            is SearchSlot.CalendarEvent -> calendarEventsByKey[top.id]?.let { ev ->
                viewModel.openCalendarApp(ev.beginMillis)
            }

            is SearchSlot.QuickNoteItem -> quickNotesById[top.id]?.let { copyQuickNote(it) }
            is SearchSlot.QuickAction -> quickMatchesById[top.id]?.let { match ->
                performQuickAction(match.action)
            }

            is SearchSlot.Contact -> contactsById[top.id]?.let { contact ->
                viewModel.openContactCard(contact)
            }

            is SearchSlot.File -> filesByUri[top.id]?.let { file ->
                if (!viewModel.openIndexedFile(file)) {
                    Toast.makeText(context, noAppMessage, Toast.LENGTH_SHORT).show()
                }
            }

            SearchSlot.WebFallback -> webSearchUrl?.let { url -> viewModel.openWebUrl(url) }
            is SearchSlot.GroupHeader -> Unit
        }
    }

    // Hidden apps secret phrase: trigger biometric/PIN unlock once per phrase entry when enabled.
    val secretQueryActive = HiddenAppsAccess.matchesSecretPhrase(query, settings.hiddenAppsSecretPhrase)
    var hiddenAuthPromptedForQuery by remember { mutableStateOf<String?>(null) }
    val requestHiddenUnlock = rememberHiddenAppsUnlockRequest(
        onUnlocked = { viewModel.unlockHiddenApps() },
        onFailure = { noDeviceLock ->
            Toast.makeText(
                context,
                if (noDeviceLock) hiddenAuthNoLockMessage else hiddenAuthFailedMessage,
                Toast.LENGTH_SHORT,
            ).show()
            hiddenAuthPromptedForQuery = null
            viewModel.clearQuery()
        },
    )
    val currentRequestHiddenUnlock by rememberUpdatedState(requestHiddenUnlock)
    LaunchedEffect(
        query,
        settings.hiddenAppsSecretPhrase,
        settings.hiddenAppsBiometricEnabled,
        hiddenAppsUnlocked,
    ) {
        if (secretQueryActive && settings.hiddenAppsBiometricEnabled && !hiddenAppsUnlocked) {
            if (hiddenAuthPromptedForQuery != query) {
                hiddenAuthPromptedForQuery = query
                currentRequestHiddenUnlock()
            }
        } else if (!secretQueryActive) {
            hiddenAuthPromptedForQuery = null
        }
    }

    val isSearching = query.isNotBlank()
    val showTopArea = !isSearching && (
        settings.showAtAGlance ||
            settings.weatherMode == WeatherMode.WIDGET_ONLY
        )

    // Show the voluntary support reminder only on the idle Home screen: never while searching,
    // while the A–Z drawer / folder / sheet / widget picker is open. One evaluation per idle entry
    // or app resume avoids re-prompting immediately after dismissal.
    val idleForSupportReminder = query.isEmpty() && !overlayOpen && !rootOverlayOpen
    LaunchedEffect(idleForSupportReminder, resumeTick) {
        if (idleForSupportReminder) {
            viewModel.evaluateSupportReminder()
        }
    }

    val openSettingsAction: () -> Unit = {
        hideKeyboardCompletely()
        viewModel.openSettings()
    }

    val openWidgetPickerFromHome: (String?) -> Unit = { filter ->
        prepareOverlay()
        onAddWidget(filter)
    }

    // Transparent root over the system wallpaper + a single configurable dim scrim.
    // All Home gestures live in ONE parent-child hierarchy (never competing sibling Boxes) so
    // child interactive views (Favorites, Widgets pager, SearchBar) get Main pass first while
    // empty-space taps/double-taps/long-presses and unconsumed swipes work reliably everywhere.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = settings.wallpaperScrimAlpha))
            .pointerInput(anyOverlayOpen, settings.doubleTapLockEnabled) {
                if (!anyOverlayOpen) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (settings.doubleTapLockEnabled) {
                                if (viewModel.lockScreen()) {
                                    typewayHaptics.confirm()
                                } else {
                                    Toast.makeText(
                                        context,
                                        lockScreenUnavailableMessage,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            }
                        },
                        onLongPress = {
                            typewayHaptics.longPress()
                            prepareOverlay()
                            showHomeMenu = true
                        },
                    )
                }
            }
            .then(swipeDownModifier)
            .then(swipeUpForDrawerModifier)
            .then(swipeHorizontalModifier),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                var searchBarHeightDp by remember { mutableStateOf(72.dp) }
                val showWidgetPrompt = settings.weatherMode == WeatherMode.WIDGET_ONLY
                var topHeaderHeightDp by remember {
                    mutableStateOf(
                        when {
                            settings.showAtAGlance -> 108.dp
                            showWidgetPrompt -> 96.dp
                            else -> 0.dp
                        },
                    )
                }
                val hasHeaderContent = settings.showAtAGlance || showWidgetPrompt
                val effectiveHeaderHeight = if (hasHeaderContent) topHeaderHeightDp else 0.dp

                val favoritesRows = settings.favoritesRowCount.coerceIn(
                    UserSettings.MIN_FAVORITE_ROWS,
                    UserSettings.MAX_FAVORITE_ROWS,
                )
                val effectiveFavDisplayMode = if (settings.textOnlyMode) {
                    com.typeway.launcher.data.FavoritesDisplayMode.COMPACT_PILLS
                } else {
                    settings.favoritesDisplayMode
                }
                val favoritesMetrics = remember(
                    effectiveFavDisplayMode,
                    settings.favoriteIconSizeDp,
                    settings.favoriteColumns,
                    settings.showFavoriteLabels,
                    favoritesRows,
                    maxWidth,
                    density,
                ) {
                    computeFavoritesLayoutMetrics(
                        displayMode = effectiveFavDisplayMode,
                        iconSize = settings.favoriteIconSizeDp.dp,
                        columns = settings.favoriteColumns,
                        showLabels = settings.showFavoriteLabels,
                        rowCount = favoritesRows,
                        itemCount = resolvedFavorites.size,
                        availableWidth = (maxWidth - 24.dp).coerceAtLeast(1.dp),
                        labelLineHeight = with(density) { 13.sp.toDp() },
                    )
                }
                val favoritesZoneHeight = if (resolvedFavorites.isNotEmpty() && !isSearching) {
                    favoritesMetrics.totalHeight
                } else {
                    0.dp
                }

                // Unified left-right Home panel: Now Playing + optional Quick Notes + native widgets
                // share one pager. Its items never reserve space when empty, and its height clamps
                // safely inside the remaining middle budget so Favorites and Search never clip.
                val homeStackItems = remember(
                    nowPlaying,
                    settings.nowPlayingEnabled,
                    settings.widgets,
                    quickNotes,
                    settings.quickNotesEnabled,
                    settings.quickNotesCardInPanel,
                ) {
                    HomeStackPlanner.plan(
                        nowPlaying = nowPlaying,
                        nowPlayingEnabled = settings.nowPlayingEnabled,
                        widgetSlots = settings.widgets,
                        quickNotes = quickNotes,
                        showQuickNotesCard = settings.quickNotesEnabled && settings.quickNotesCardInPanel,
                    )
                }
                val isWideScreen = settings.adaptiveLayoutEnabled && maxWidth >= 600.dp
                val useLandscapeTwoColumn = settings.adaptiveLayoutEnabled &&
                    maxWidth >= 500.dp &&
                    maxWidth > maxHeight &&
                    !isSearching
                val desiredStackIndicatorSpace =
                    if (homeStackItems.size >= 2) WIDGET_STACK_INDICATOR_SPACE else 0.dp
                val desiredPanelTotal = if (homeStackItems.isNotEmpty()) {
                    val maxPageHeight = homeStackItems.maxOf { item ->
                        item.desiredHeightDp(settings.widgetStackHeight.heightDp)
                    }.dp
                    maxPageHeight + desiredStackIndicatorSpace
                } else {
                    0.dp
                }
                val compactTop = imeVisible ||
                    (maxHeight - searchBarHeightDp - favoritesZoneHeight - desiredPanelTotal) < 250.dp
                val topPadding = if (compactTop) 6.dp else 14.dp
                val topBottomPadding = if (compactTop) 2.dp else 4.dp
                val headerTotalHeight = if (showTopArea) {
                    topPadding + effectiveHeaderHeight + topBottomPadding
                } else {
                    0.dp
                }
                val middleBudget = (maxHeight - searchBarHeightDp - headerTotalHeight).coerceAtLeast(0.dp)
                val panelGap = if (favoritesZoneHeight > 0.dp && homeStackItems.isNotEmpty()) 8.dp else 0.dp
                val panelBudget = (middleBudget - favoritesZoneHeight - panelGap).coerceAtLeast(0.dp)
                val stackVisible = isHomeStackPanelVisible(
                    itemCount = homeStackItems.size,
                    availableHeight = panelBudget,
                    indicatorSpace = WIDGET_STACK_INDICATOR_SPACE,
                )

                val favoritesColumnsEffective = if (isWideScreen && !useLandscapeTwoColumn) {
                    (settings.favoriteColumns + 1).coerceAtMost(7)
                } else {
                    settings.favoriteColumns
                }

                val renderFavoritesIdle: @Composable (Modifier) -> Unit = { favMod ->
                    FavoritesIdleZone(
                        items = resolvedFavorites,
                        displayMode = settings.favoritesDisplayMode,
                        iconSize = settings.favoriteIconSizeDp.dp,
                        columns = favoritesColumnsEffective,
                        rowCount = favoritesRows,
                        showLabels = settings.showFavoriteLabels,
                        resetTick = homeResetTick,
                        notificationCounts = notificationCounts,
                        favoriteSwipeEnabled = settings.favoriteIconSwipeEnabled,
                        favoriteSwipeActions = settings.favoriteSwipeActions,
                        onSwipeUpFavorite = { favItem ->
                            val targetKey = settings.favoriteSwipeActions[favItem.itemId]
                            if (!targetKey.isNullOrBlank()) {
                                val targetApp = appsById[targetKey]
                                if (targetApp != null) {
                                    requestLaunchApp(targetApp)
                                } else {
                                    viewModel.launchComponentKey(targetKey)
                                }
                            }
                        },
                        onLaunchApp = { app -> requestLaunchApp(app) },
                        onOpenFolder = { folderItem ->
                            typewayHaptics.contextClick()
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
                        modifier = favMod,
                    )
                }
                val renderHomePanel: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { budget ->
                    HomeWidgetStackPanel(
                        items = homeStackItems,
                        availableHeight = budget,
                        defaultWidgetHeightDp = settings.widgetStackHeight.heightDp,
                        widgetHost = viewModel.widgetHost,
                        onLongPressWidget = { slot ->
                            prepareOverlay()
                            widgetOptionsId = slot.appWidgetId
                        },
                        onInvalidSlot = { invalidId -> viewModel.removeWidgetSlot(invalidId) },
                        onOpenMediaPlayer = { viewModel.openNowPlayingPlayer(context) },
                        onNowPlayingPrevious = viewModel::nowPlayingPrevious,
                        onNowPlayingToggle = viewModel::nowPlayingToggle,
                        onNowPlayingNext = viewModel::nowPlayingNext,
                        onCopyQuickNote = { note -> copyQuickNote(note) },
                        onDeleteQuickNote = viewModel::removeQuickNote,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                val renderSearchBarBox: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { size ->
                                searchBarHeightDp = with(density) { size.height.toDp() }
                            },
                    ) {
                        SearchBar(
                            query = query,
                            onQueryChange = viewModel::onQueryChange,
                            onSearchAction = { executeTopSearchResult() },
                            onClear = {
                                viewModel.clearQuery()
                                restoreSearchFocusAndKeyboard()
                            },
                            onSettingsClick = openSettingsAction,
                            onAppsClick = { openAppDrawer() },
                            onSearchBarTap = {
                                restoreSearchFocusAndKeyboard()
                            },
                            focusRequester = focusRequester,
                            searchEnabled = !isAllAppsOpen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(top = 6.dp, bottom = 10.dp),
                        )
                    }
                }

                if (useLandscapeTwoColumn) {
                    val landscapePanelBudget = (maxHeight - 130.dp).coerceAtLeast(0.dp)
                    // D18: Responsive landscape / tablet / foldable two-column idle layout.
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.46f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            if (hasHeaderContent) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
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
                                            compact = true,
                                        )
                                    }
                                    if (showWidgetPrompt) {
                                        WeatherWidgetOnlyPrompt(
                                            onAddWidget = openWidgetPickerFromHome,
                                            compact = true,
                                        )
                                    }
                                }
                            }
                            if (isHomeStackPanelVisible(homeStackItems.size, landscapePanelBudget)) {
                                renderHomePanel(landscapePanelBudget)
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.54f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            val favMod = if (favoritesZoneHeight > 0.dp) {
                                Modifier
                                    .fillMaxWidth()
                                    .height(favoritesZoneHeight)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            }
                            renderFavoritesIdle(favMod)
                            renderSearchBarBox()
                        }
                    }
                } else {
                    val columnContentMod = if (isWideScreen) {
                        Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxHeight()
                            .align(Alignment.Center)
                    } else {
                        Modifier.fillMaxSize()
                    }
                    Column(modifier = columnContentMod) {
                        AnimatedVisibility(
                            visible = showTopArea,
                            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                            exit = fadeOut(tween(120)) + shrinkVertically(tween(180)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .padding(top = topPadding, bottom = topBottomPadding),
                            ) {
                                if (hasHeaderContent) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .onSizeChanged { size ->
                                                topHeaderHeightDp = with(density) { size.height.toDp() }
                                            },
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
                                                compact = compactTop,
                                            )
                                        }
                                        if (showWidgetPrompt) {
                                            WeatherWidgetOnlyPrompt(
                                                onAddWidget = openWidgetPickerFromHome,
                                                compact = compactTop,
                                            )
                                        }
                                    }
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
                                val activeUsagePackages = if (settings.usageRemindersEnabled) {
                                    settings.usageReminderPackages
                                } else {
                                    emptySet()
                                }
                                SearchModeContent(
                                    query = query,
                                    plan = searchPlan,
                                    inlineResult = inlineResult,
                                    resolvedBang = resolvedBang,
                                    quickNoteDraft = quickNoteDraft,
                                    directCommand = directCommand,
                                    appsById = appsByIdSearch,
                                    shortcutsByKey = shortcutsByKey,
                                    calendarEventsByKey = calendarEventsByKey,
                                    quickNotesById = quickNotesById,
                                    notificationCounts = notificationCounts,
                                    monitoredUsagePackages = activeUsagePackages,
                                    quickMatchesById = quickMatchesById,
                                    contactsById = contactsById,
                                    filesByUri = filesByUri,
                                    webSearchUrl = webSearchUrl,
                                    webEngine = settings.webSearchEngine,
                                    whatsappAvailable = whatsappAvailable,
                                    flashlightOn = flashlightOn,
                                    showEnterHint = settings.enterLaunchesTopResult,
                                    hideKeyboardOnScroll = settings.hideKeyboardOnScroll && settings.allowHidingKeyboard,
                                    imeVisible = imeVisible,
                                    onHideKeyboard = { hideKeyboardCompletely() },
                                    onLaunchApp = { app -> requestLaunchApp(app) },
                                    onLongPressApp = { app ->
                                        prepareOverlay()
                                        appMenuApp = app
                                    },
                                    onLaunchSearchShortcut = { item ->
                                        appsById[item.appId]?.let { parent ->
                                            focusManager.clearFocus(force = true)
                                            viewModel.launchShortcut(parent, item.shortcut)
                                        }
                                    },
                                    onOpenCalendarEvent = { ev -> viewModel.openCalendarApp(ev.beginMillis) },
                                    onSaveQuickNote = { text -> saveQuickNoteDraft(text) },
                                    onCopyQuickNote = { note -> copyQuickNote(note) },
                                    onDeleteQuickNote = viewModel::removeQuickNote,
                                    onExecuteDirectCommand = { cmd -> executeDirectCommand(cmd) },
                                    onSmsNumber = viewModel::smsPhoneNumber,
                                    onWhatsAppNumber = viewModel::openWhatsAppNumber,
                                    onOpenQuickAction = { match -> performQuickAction(match.action) },
                                    onCopyCalculator = { result -> copyCalculatorResult(result) },
                                    onOpenWebUrl = { url ->
                                        if (settings.clearSearchOnAppLaunch) viewModel.clearQuery()
                                        viewModel.openWebUrl(url)
                                    },
                                    onOpenContact = viewModel::openContactCard,
                                    onCallContact = viewModel::dialContact,
                                    onSmsContact = viewModel::smsContact,
                                    onWhatsAppContact = viewModel::openWhatsApp,
                                    onOpenFile = viewModel::openIndexedFile,
                                )
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Bottom,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    val favoritesModifier = if (favoritesZoneHeight > 0.dp) {
                                        Modifier
                                            .fillMaxWidth()
                                            .height(favoritesZoneHeight)
                                    } else {
                                        Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    }
                                    when (settings.widgetStackPlacement) {
                                        WidgetStackPlacement.ABOVE_FAVORITES -> {
                                            if (stackVisible) {
                                                renderHomePanel(panelBudget)
                                                if (favoritesZoneHeight > 0.dp) {
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                }
                                            }
                                            renderFavoritesIdle(favoritesModifier)
                                        }

                                        WidgetStackPlacement.BELOW_FAVORITES -> {
                                            renderFavoritesIdle(favoritesModifier)
                                            if (stackVisible) {
                                                if (favoritesZoneHeight > 0.dp) {
                                                    Spacer(modifier = Modifier.height(8.dp))
                                                }
                                                renderHomePanel(panelBudget)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        renderSearchBarBox()
                    }
                }
            }
        }

        if (isAllAppsOpen) {
            val activeUsagePackages = if (settings.usageRemindersEnabled) {
                settings.usageReminderPackages
            } else {
                emptySet()
            }
            AppDrawerOverlay(
                apps = drawerApps,
                topStripApps = aToZTopStripApps,
                topStripMode = settings.aToZTopStripMode,
                railSize = settings.aToZRailSize,
                railSide = settings.aToZRailSide,
                monitoredUsagePackages = activeUsagePackages,
                notificationCounts = notificationCounts,
                showCategoryBar = settings.aToZCategoryBarEnabled,
                appAliases = customization.aliases,
                onLaunchApp = { app ->
                    isAllAppsOpen = false
                    requestLaunchApp(app)
                },
                onLongPressApp = { app -> appMenuApp = app },
                onClose = { closeDrawerAndRestoreKeyboard() },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 84.dp),
        )

        val activeReminder = supportReminderDecision
        if (activeReminder != null && idleForSupportReminder) {
            SupportReminderDialog(
                showNeverShowAgain = activeReminder.showNeverShowAgain,
                onClose = { neverShowAgain -> viewModel.completeSupportReminder(neverShowAgain) },
                onSupportClicked = { neverShowAgain -> viewModel.completeSupportReminder(neverShowAgain) },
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
                onDismiss = {
                    typewayHaptics.contextClick()
                    closeOverlayAndRestoreKeyboard()
                },
                onLaunchApp = { app ->
                    closeOverlayForLaunch()
                    requestLaunchApp(app)
                },
                onLongPressApp = { app ->
                    folderSheetRequest = null
                    appMenuApp = app
                },
                onRename = { name -> viewModel.renameFolder(folder.id, name) },
                onToggleApp = { componentKey -> viewModel.toggleAppInFolder(folder.id, componentKey) },
            )
        }
    }

    val menuApp = appMenuApp
    if (menuApp != null) {
        val canRemind = menuApp.packageName.isNotBlank() && menuApp.packageName != context.packageName
        val reminderActive = settings.usageRemindersEnabled &&
            menuApp.packageName in settings.usageReminderPackages
        AppContextMenuSheet(
            app = menuApp,
            isFavorite = FavoritesOps.isPinned(favorites, menuApp.id),
            shortcuts = activeShortcuts,
            shortcutsLoading = shortcutsLoading,
            onShortcutClick = { shortcut ->
                closeOverlayForLaunch()
                viewModel.launchShortcut(menuApp, shortcut)
            },
            onPinShortcut = { shortcut ->
                viewModel.pinNativeShortcutToFavorites(menuApp, shortcut)
                Toast.makeText(context, shortcutPinnedToast, Toast.LENGTH_SHORT).show()
                closeOverlayAndRestoreKeyboard()
            },
            onToggleFavorite = {
                viewModel.toggleFavorite(menuApp)
                closeOverlayAndRestoreKeyboard()
            },
            onAddToFolder = {
                appMenuApp = null
                addToFolderApp = menuApp
            },
            isUsageReminderActive = reminderActive,
            onToggleUsageReminder = if (canRemind) {
                {
                    appMenuApp = null
                    handleToggleUsageReminder(menuApp)
                    if (!showUsageAccessDialog && !isAllAppsOpen) {
                        restoreSearchFocusAndKeyboard()
                    }
                }
            } else {
                null
            },
            isMindfulDelayActive = settings.mindfulDelayEnabled &&
                menuApp.packageName in settings.mindfulDelayPackages,
            onToggleMindfulDelay = if (canRemind) {
                {
                    val wasOn = menuApp.packageName in settings.mindfulDelayPackages
                    if (!wasOn && !settings.mindfulDelayEnabled) {
                        viewModel.setMindfulDelayEnabled(true)
                    }
                    viewModel.toggleMindfulDelayForPackage(menuApp.packageName)
                    Toast.makeText(
                        context,
                        if (wasOn) mindfulOffToast else mindfulOnToast,
                        Toast.LENGTH_SHORT,
                    ).show()
                    closeOverlayAndRestoreKeyboard()
                }
            } else {
                null
            },
            activeNotifications = activeNotifications[menuApp.packageName].orEmpty(),
            onOpenNotification = { notif ->
                closeOverlayForLaunch()
                viewModel.openActiveNotification(notif)
            },
            onDismissNotification = { key -> viewModel.dismissNotification(key) },
            onRenameApp = {
                appMenuApp = null
                renameAppTarget = menuApp
            },
            onPickCustomIcon = if (menuApp.kind == AppEntryKind.APP) {
                {
                    appMenuApp = null
                    viewModel.refreshIconPacks()
                    customIconTarget = menuApp
                }
            } else {
                null
            },
            onEditWebShortcut = if (menuApp.kind == AppEntryKind.WEB_SHORTCUT) {
                {
                    val found = viewModel.findCustomWebShortcut(menuApp)
                    appMenuApp = null
                    if (found != null) editingWebShortcut = found
                }
            } else {
                null
            },
            onEditAliases = {
                appMenuApp = null
                editAliasesApp = menuApp
            },
            onHideApp = {
                closeOverlayAndRestoreKeyboard()
                viewModel.hideApp(menuApp.id)
            },
            onAppInfo = if (menuApp.packageName.isNotBlank()) {
                {
                    closeOverlayForLaunch()
                    viewModel.openAppDetails(context, menuApp)
                }
            } else {
                null
            },
            onDismiss = { closeOverlayAndRestoreKeyboard() },
            onRemoveShortcut = when (menuApp.kind) {
                AppEntryKind.WEB_SHORTCUT -> {
                    {
                        closeOverlayAndRestoreKeyboard()
                        viewModel.deleteWebShortcut(menuApp)
                    }
                }

                AppEntryKind.PINNED_SHORTCUT -> {
                    {
                        closeOverlayAndRestoreKeyboard()
                        viewModel.removePinnedShortcut(menuApp)
                    }
                }

                AppEntryKind.APP -> null
            },
            onUninstall = if (viewModel.canUninstallApp(menuApp)) {
                {
                    closeOverlayForLaunch()
                    viewModel.uninstallApp(context, menuApp)
                }
            } else {
                null
            },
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
            val subtitle = when {
                isFolder -> stringResource(R.string.favorite_kind_folder)
                favoriteApp?.kind == AppEntryKind.WEB_SHORTCUT ->
                    favoriteApp.webUrl?.let(WebShortcutUrlUtils::extractDisplayHost)
                        ?.takeIf { it.isNotEmpty() }
                        ?: stringResource(R.string.favorite_kind_web_shortcut)
                favoriteApp?.kind == AppEntryKind.PINNED_SHORTCUT ->
                    stringResource(R.string.favorite_kind_pinned_shortcut)
                else -> stringResource(R.string.favorite_kind_app)
            }
            val canRemindFav = favoriteApp != null &&
                favoriteApp.packageName.isNotBlank() &&
                favoriteApp.packageName != context.packageName
            val favReminderActive = favoriteApp != null &&
                settings.usageRemindersEnabled &&
                favoriteApp.packageName in settings.usageReminderPackages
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
                onPinShortcut = favoriteApp?.let { app ->
                    { shortcut ->
                        viewModel.pinNativeShortcutToFavorites(app, shortcut)
                        Toast.makeText(context, shortcutPinnedToast, Toast.LENGTH_SHORT).show()
                        closeOverlayAndRestoreKeyboard()
                    }
                },
                onAddToFolder = favoriteApp?.let { app ->
                    {
                        favoriteMenuTarget = null
                        addToFolderApp = app
                    }
                },
                isUsageReminderActive = favReminderActive,
                onToggleUsageReminder = favoriteApp?.takeIf { canRemindFav }?.let { app ->
                    {
                        favoriteMenuTarget = null
                        handleToggleUsageReminder(app)
                        if (!showUsageAccessDialog) {
                            restoreSearchFocusAndKeyboard()
                        }
                    }
                },
                isMindfulDelayActive = favoriteApp != null &&
                    settings.mindfulDelayEnabled &&
                    favoriteApp.packageName in settings.mindfulDelayPackages,
                onToggleMindfulDelay = favoriteApp?.takeIf { canRemindFav }?.let { app ->
                    {
                        val wasOn = app.packageName in settings.mindfulDelayPackages
                        if (!wasOn && !settings.mindfulDelayEnabled) {
                            viewModel.setMindfulDelayEnabled(true)
                        }
                        viewModel.toggleMindfulDelayForPackage(app.packageName)
                        Toast.makeText(
                            context,
                            if (wasOn) mindfulOffToast else mindfulOnToast,
                            Toast.LENGTH_SHORT,
                        ).show()
                        closeOverlayAndRestoreKeyboard()
                    }
                },
                activeNotifications = favoriteApp?.let { activeNotifications[it.packageName].orEmpty() }
                    .orEmpty(),
                onOpenNotification = { notif ->
                    closeOverlayForLaunch()
                    viewModel.openActiveNotification(notif)
                },
                onDismissNotification = { key -> viewModel.dismissNotification(key) },
                onRenameApp = favoriteApp?.let { app ->
                    {
                        favoriteMenuTarget = null
                        renameAppTarget = app
                    }
                },
                onPickCustomIcon = favoriteApp?.takeIf { it.kind == AppEntryKind.APP }?.let { app ->
                    {
                        favoriteMenuTarget = null
                        viewModel.refreshIconPacks()
                        customIconTarget = app
                    }
                },
                swipeUpActionLabel = settings.favoriteSwipeActions[favItem.id]?.let { targetKey ->
                    appsById[targetKey]?.label
                },
                onConfigureSwipeUpAction = if (settings.favoriteIconSwipeEnabled) {
                    {
                        favoriteMenuTarget = null
                        swipeUpPickerItemId = favItem.id
                    }
                } else {
                    null
                },
                onEditWebShortcut = favoriteApp?.takeIf { it.kind == AppEntryKind.WEB_SHORTCUT }?.let { app ->
                    {
                        val found = viewModel.findCustomWebShortcut(app)
                        favoriteMenuTarget = null
                        if (found != null) editingWebShortcut = found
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
                onAppInfo = favoriteApp?.takeIf { it.packageName.isNotBlank() }?.let { app ->
                    {
                        closeOverlayForLaunch()
                        viewModel.openAppDetails(context, app)
                    }
                },
                onDeleteShortcutPermanently = favoriteApp?.let { app ->
                    when (app.kind) {
                        AppEntryKind.WEB_SHORTCUT -> {
                            {
                                closeOverlayAndRestoreKeyboard()
                                viewModel.deleteWebShortcut(app)
                            }
                        }

                        AppEntryKind.PINNED_SHORTCUT -> {
                            {
                                closeOverlayAndRestoreKeyboard()
                                viewModel.removePinnedShortcut(app)
                            }
                        }

                        AppEntryKind.APP -> null
                    }
                },
                onUninstall = favoriteApp?.let { app ->
                    if (viewModel.canUninstallApp(app)) {
                        {
                            closeOverlayForLaunch()
                            viewModel.uninstallApp(context, app)
                        }
                    } else {
                        null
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
            onAddWebShortcut = {
                showHomeMenu = false
                showCreateWebShortcutDialog = true
            },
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

    if (showCreateWebShortcutDialog || editingWebShortcut != null) {
        val targetShortcut = editingWebShortcut
        WebShortcutDialog(
            initialShortcut = targetShortcut,
            installedBrowsers = installedBrowsers,
            onSave = { label, url, browserPkg, pinToFavs ->
                val ok = viewModel.saveWebShortcut(
                    existingId = targetShortcut?.id,
                    rawLabel = label,
                    rawUrl = url,
                    browserPackage = browserPkg,
                    pinToFavorites = pinToFavs,
                )
                if (ok) {
                    Toast.makeText(context, shortcutPinnedToast, Toast.LENGTH_SHORT).show()
                    closeOverlayAndRestoreKeyboard()
                }
                ok
            },
            onDismiss = { closeOverlayAndRestoreKeyboard() },
        )
    }

    if (showUsageAccessDialog) {
        UsageAccessPermissionDialog(
            onOpenUsageAccess = {
                showUsageAccessDialog = false
                UsageStatsAccess.openUsageAccessSettings(context)
            },
            onDismiss = { closeOverlayAndRestoreKeyboard() },
        )
    }

    val delayApp = mindfulDelayTargetApp
    if (delayApp != null) {
        MindfulDelayDialog(
            app = delayApp,
            delaySeconds = settings.mindfulDelaySeconds,
            onCancel = {
                mindfulDelayTargetApp = null
                restoreSearchFocusAndKeyboard()
            },
            onContinue = {
                mindfulDelayTargetApp = null
                focusManager.clearFocus(force = true)
                viewModel.launchApp(delayApp)
            },
        )
    }

    val appToRename = renameAppTarget
    if (appToRename != null) {
        EditAppLabelDialog(
            originalLabel = appToRename.originalLabel,
            currentCustomLabel = customization.customLabels[appToRename.id],
            onSave = { custom ->
                viewModel.setAppCustomLabel(appToRename.id, custom)
                closeOverlayAndRestoreKeyboard()
            },
            onDismiss = { closeOverlayAndRestoreKeyboard() },
        )
    }

    val iconApp = customIconTarget
    if (iconApp != null) {
        CustomIconPickerSheet(
            appLabel = iconApp.label,
            installedPacks = iconPacks,
            installedApps = apps,
            initialPackPackage = settings.iconPackPackage,
            hasCustomIcon = customization.customIcons.containsKey(iconApp.id),
            loadDrawableNames = viewModel::listIconPackDrawables,
            loadDrawableBitmap = viewModel::loadIconPackDrawable,
            onSelectIcon = { packPkg, drawableName ->
                viewModel.setAppCustomIcon(iconApp.id, packPkg, drawableName)
                closeOverlayAndRestoreKeyboard()
            },
            onSelectAppIcon = { chosenApp ->
                viewModel.setAppCustomIconFromApp(iconApp.id, chosenApp)
                closeOverlayAndRestoreKeyboard()
            },
            onResetIcon = {
                viewModel.setAppCustomIcon(iconApp.id, null, null)
                closeOverlayAndRestoreKeyboard()
            },
            onDismiss = { closeOverlayAndRestoreKeyboard() },
        )
    }

    val swipeTargetFavId = swipeUpPickerItemId
    if (swipeTargetFavId != null) {
        val currentTargetKey = settings.favoriteSwipeActions[swipeTargetFavId]
        val currentTargetPkg = currentTargetKey?.let { appsById[it]?.packageName }
        AppPickerSheet(
            title = stringResource(R.string.favorite_swipe_up_picker_title),
            apps = apps,
            selectedPackage = currentTargetPkg,
            allowDefault = true,
            defaultTitle = stringResource(R.string.swipe_action_none),
            onSelectPackage = { selectedPkg ->
                if (selectedPkg == null) {
                    viewModel.setFavoriteSwipeAction(swipeTargetFavId, null)
                    closeOverlayAndRestoreKeyboard()
                }
            },
            onSelectApp = { selectedApp ->
                viewModel.setFavoriteSwipeAction(swipeTargetFavId, selectedApp.id)
                closeOverlayAndRestoreKeyboard()
            },
            onDismiss = { closeOverlayAndRestoreKeyboard() },
        )
    }

    val activeWidgetId = widgetOptionsId
    if (activeWidgetId != null) {
        val slot = settings.widgets.firstOrNull { it.appWidgetId == activeWidgetId }
        if (slot == null) {
            LaunchedEffect(activeWidgetId) { widgetOptionsId = null }
        } else {
            WidgetOptionsSheet(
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
    plan: List<SearchSlot>,
    inlineResult: InlineResult?,
    resolvedBang: ResolvedSearchBang?,
    quickNoteDraft: String?,
    directCommand: DirectCommand?,
    appsById: Map<String, AppEntry>,
    shortcutsByKey: Map<String, SearchableAppShortcut>,
    calendarEventsByKey: Map<String, UpcomingEvent>,
    quickNotesById: Map<String, QuickNote>,
    notificationCounts: Map<String, Int>,
    monitoredUsagePackages: Set<String>,
    quickMatchesById: Map<String, SystemActionMatch>,
    contactsById: Map<String, ContactEntry>,
    filesByUri: Map<String, FileEntry>,
    webSearchUrl: String?,
    webEngine: WebSearchEngine,
    whatsappAvailable: Boolean,
    flashlightOn: Boolean,
    showEnterHint: Boolean,
    hideKeyboardOnScroll: Boolean,
    imeVisible: Boolean,
    onHideKeyboard: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onLaunchSearchShortcut: (SearchableAppShortcut) -> Unit,
    onOpenCalendarEvent: (UpcomingEvent) -> Unit,
    onSaveQuickNote: (String) -> Unit,
    onCopyQuickNote: (QuickNote) -> Unit,
    onDeleteQuickNote: (String) -> Unit,
    onExecuteDirectCommand: (DirectCommand) -> Unit,
    onSmsNumber: (String) -> Unit,
    onWhatsAppNumber: (String) -> Unit,
    onOpenQuickAction: (SystemActionMatch) -> Unit,
    onCopyCalculator: (InlineResult) -> Unit,
    onOpenWebUrl: (String) -> Unit,
    onOpenContact: (ContactEntry) -> Unit,
    onCallContact: (ContactEntry) -> Unit,
    onSmsContact: (ContactEntry) -> Unit,
    onWhatsAppContact: (ContactEntry) -> Unit,
    onOpenFile: (FileEntry) -> Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (webEngine != WebSearchEngine.OFF && resolvedBang == null) {
            WebSearchPillsRow(
                engine = webEngine,
                query = query,
                onOpenUrl = onOpenWebUrl,
            )
        }

        if (plan.isNotEmpty()) {
            SearchResultsList(
                query = query,
                plan = plan,
                inlineResult = inlineResult,
                resolvedBang = resolvedBang,
                quickNoteDraft = quickNoteDraft,
                directCommand = directCommand,
                appsById = appsById,
                shortcutsByKey = shortcutsByKey,
                calendarEventsByKey = calendarEventsByKey,
                quickNotesById = quickNotesById,
                notificationCounts = notificationCounts,
                monitoredUsagePackages = monitoredUsagePackages,
                quickMatchesById = quickMatchesById,
                contactsById = contactsById,
                filesByUri = filesByUri,
                webSearchUrl = webSearchUrl,
                webEngine = webEngine,
                whatsappAvailable = whatsappAvailable,
                flashlightOn = flashlightOn,
                showEnterHint = showEnterHint,
                hideKeyboardOnScroll = hideKeyboardOnScroll,
                imeVisible = imeVisible,
                onHideKeyboard = onHideKeyboard,
                onLaunchApp = onLaunchApp,
                onLongPressApp = onLongPressApp,
                onLaunchSearchShortcut = onLaunchSearchShortcut,
                onOpenCalendarEvent = onOpenCalendarEvent,
                onSaveQuickNote = onSaveQuickNote,
                onCopyQuickNote = onCopyQuickNote,
                onDeleteQuickNote = onDeleteQuickNote,
                onExecuteDirectCommand = onExecuteDirectCommand,
                onSmsNumber = onSmsNumber,
                onWhatsAppNumber = onWhatsAppNumber,
                onOpenQuickAction = onOpenQuickAction,
                onCopyCalculator = onCopyCalculator,
                onOpenWebUrl = onOpenWebUrl,
                onOpenContact = onOpenContact,
                onCallContact = onCallContact,
                onSmsContact = onSmsContact,
                onWhatsAppContact = onWhatsAppContact,
                onOpenFile = onOpenFile,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                NoResults(query = query)
            }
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
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        contentColor = contentColor,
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
                    color = contentColor.copy(alpha = 0.75f),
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
                tint = contentColor.copy(alpha = 0.8f),
                modifier = Modifier.size(20.dp),
            )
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

@Composable
private fun NoResults(query: String, modifier: Modifier = Modifier) {
    val palette = LocalHomeOverlayPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.no_results, query.trim()),
            style = MaterialTheme.typography.bodyLarge.copy(
                color = palette.textColor.copy(alpha = 0.92f),
                shadow = palette.shadow,
            ),
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchResultsList(
    query: String,
    plan: List<SearchSlot>,
    inlineResult: InlineResult?,
    resolvedBang: ResolvedSearchBang?,
    quickNoteDraft: String?,
    directCommand: DirectCommand?,
    appsById: Map<String, AppEntry>,
    shortcutsByKey: Map<String, SearchableAppShortcut>,
    calendarEventsByKey: Map<String, UpcomingEvent>,
    quickNotesById: Map<String, QuickNote>,
    notificationCounts: Map<String, Int>,
    monitoredUsagePackages: Set<String>,
    quickMatchesById: Map<String, SystemActionMatch>,
    contactsById: Map<String, ContactEntry>,
    filesByUri: Map<String, FileEntry>,
    webSearchUrl: String?,
    webEngine: WebSearchEngine,
    whatsappAvailable: Boolean,
    flashlightOn: Boolean,
    showEnterHint: Boolean,
    hideKeyboardOnScroll: Boolean,
    imeVisible: Boolean,
    onHideKeyboard: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onLaunchSearchShortcut: (SearchableAppShortcut) -> Unit,
    onOpenCalendarEvent: (UpcomingEvent) -> Unit,
    onSaveQuickNote: (String) -> Unit,
    onCopyQuickNote: (QuickNote) -> Unit,
    onDeleteQuickNote: (String) -> Unit,
    onExecuteDirectCommand: (DirectCommand) -> Unit,
    onSmsNumber: (String) -> Unit,
    onWhatsAppNumber: (String) -> Unit,
    onOpenQuickAction: (SystemActionMatch) -> Unit,
    onCopyCalculator: (InlineResult) -> Unit,
    onOpenWebUrl: (String) -> Unit,
    onOpenContact: (ContactEntry) -> Unit,
    onCallContact: (ContactEntry) -> Unit,
    onSmsContact: (ContactEntry) -> Unit,
    onWhatsAppContact: (ContactEntry) -> Unit,
    onOpenFile: (FileEntry) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val noAppMessage = stringResource(R.string.files_no_app_to_open)
    val listState = rememberLazyListState()

    // Always keep index 0 (the #1 match / calculator / web fallback) anchored above the keyboard.
    LaunchedEffect(query) {
        if (plan.isNotEmpty()) {
            runCatching { listState.scrollToItem(0) }
        }
    }

    val currentHideOnScroll by rememberUpdatedState(hideKeyboardOnScroll)
    val currentImeVisible by rememberUpdatedState(imeVisible)
    val currentOnHideKeyboard by rememberUpdatedState(onHideKeyboard)
    val hideKeyboardOnScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (currentHideOnScroll && currentImeVisible && abs(available.y) > 0f) {
                    currentOnHideKeyboard()
                }
                return Offset.Zero
            }
        }
    }

    // reverseLayout = true anchors index 0 at the very bottom immediately above the search bar and
    // keyboard; higher indices stack upwards (#2, #3, quick actions, contacts, files, web fallback).
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(hideKeyboardOnScrollConnection),
        reverseLayout = true,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
    ) {
        itemsIndexed(
            items = plan,
            key = { _, slot -> searchSlotKey(slot) },
        ) { index, slot ->
            when (slot) {
                SearchSlot.SearchBang -> resolvedBang?.let { bang ->
                    SearchBangResultCard(
                        bang = bang,
                        showEnterHint = showEnterHint && index == 0,
                        onClick = { onOpenWebUrl(bang.url) },
                    )
                }

                SearchSlot.QuickNoteCreate -> quickNoteDraft?.let { text ->
                    QuickNoteCreateCard(
                        noteText = text,
                        showEnterHint = showEnterHint && index == 0,
                        onSave = { onSaveQuickNote(text) },
                    )
                }

                SearchSlot.DirectCommand -> directCommand?.let { cmd ->
                    DirectCommandResultCard(
                        command = cmd,
                        whatsappAvailable = whatsappAvailable,
                        showEnterHint = showEnterHint && index == 0,
                        onExecutePrimary = { onExecuteDirectCommand(cmd) },
                        onSms = onSmsNumber,
                        onWhatsApp = onWhatsAppNumber,
                    )
                }

                SearchSlot.Calculator -> inlineResult?.let { result ->
                    InlineCalculatorCard(
                        result = result,
                        isTopMatch = index == 0,
                        showEnterHint = showEnterHint && index == 0,
                        onClick = { onCopyCalculator(result) },
                    )
                }

                is SearchSlot.App -> appsById[slot.id]?.let { app ->
                    AppResultRow(
                        app = app,
                        isTopMatch = slot.isTopMatch,
                        showEnterHint = showEnterHint && slot.isTopMatch,
                        hasUsageReminder = app.packageName.isNotBlank() &&
                            app.packageName in monitoredUsagePackages,
                        notificationCount = notificationCounts[app.packageName] ?: 0,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onLongPressApp(app) },
                        modifier = Modifier.animateItem(),
                    )
                }

                is SearchSlot.AppShortcut -> shortcutsByKey[slot.id]?.let { item ->
                    SearchableShortcutRow(
                        item = item,
                        onClick = { onLaunchSearchShortcut(item) },
                    )
                }

                is SearchSlot.CalendarEvent -> calendarEventsByKey[slot.id]?.let { ev ->
                    CalendarEventSearchRow(
                        event = ev,
                        onClick = { onOpenCalendarEvent(ev) },
                    )
                }

                is SearchSlot.QuickNoteItem -> quickNotesById[slot.id]?.let { note ->
                    QuickNoteResultRow(
                        note = note,
                        onCopy = { onCopyQuickNote(note) },
                        onDelete = { onDeleteQuickNote(note.id) },
                    )
                }

                is SearchSlot.QuickAction -> quickMatchesById[slot.id]?.let { match ->
                    SystemActionResultRow(
                        match = match,
                        flashlightOn = flashlightOn,
                        isTopMatch = slot.isTopMatch,
                        showEnterHint = showEnterHint && slot.isTopMatch,
                        onClick = { onOpenQuickAction(match) },
                    )
                }

                is SearchSlot.Contact -> contactsById[slot.id]?.let { contact ->
                    ContactSearchResultRow(
                        contact = contact,
                        whatsappAvailable = whatsappAvailable,
                        onOpenContact = { onOpenContact(contact) },
                        onCall = { onCallContact(contact) },
                        onSms = { onSmsContact(contact) },
                        onWhatsApp = { onWhatsAppContact(contact) },
                    )
                }

                is SearchSlot.File -> filesByUri[slot.id]?.let { file ->
                    FileSearchResultRow(
                        file = file,
                        onClick = {
                            if (!onOpenFile(file)) {
                                Toast.makeText(context, noAppMessage, Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                }

                is SearchSlot.GroupHeader -> {
                    val labelRes = when (slot.group) {
                        SearchResultGroup.APP_SHORTCUTS -> R.string.search_group_shortcuts
                        SearchResultGroup.CALENDAR_EVENTS -> R.string.search_group_calendar
                        SearchResultGroup.QUICK_NOTES -> R.string.search_group_quick_notes
                        SearchResultGroup.QUICK_ACTIONS -> R.string.search_group_actions
                        SearchResultGroup.CONTACTS -> R.string.search_group_contacts
                        SearchResultGroup.FILES -> R.string.search_group_files
                    }
                    SearchGroupLabel(
                        text = stringResource(labelRes),
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                SearchSlot.WebFallback -> if (webSearchUrl != null) {
                    WebSearchFallbackRow(
                        query = query,
                        engine = webEngine,
                        isTopMatch = index == 0,
                        showEnterHint = showEnterHint && index == 0,
                        onClick = { onOpenWebUrl(webSearchUrl) },
                    )
                }
            }
        }
    }
}

private fun searchSlotKey(slot: SearchSlot): String = when (slot) {
    SearchSlot.SearchBang -> "slot_search_bang"
    SearchSlot.QuickNoteCreate -> "slot_quick_note_create"
    SearchSlot.DirectCommand -> "slot_direct_command"
    SearchSlot.Calculator -> "slot_calculator"
    is SearchSlot.App -> "slot_app_${slot.id}"
    is SearchSlot.AppShortcut -> "slot_shortcut_${slot.id}"
    is SearchSlot.CalendarEvent -> "slot_calendar_${slot.id}"
    is SearchSlot.QuickNoteItem -> "slot_quick_note_${slot.id}"
    is SearchSlot.QuickAction -> "slot_quick_${slot.id}"
    is SearchSlot.Contact -> "slot_contact_${slot.id}"
    is SearchSlot.File -> "slot_file_${slot.id}"
    is SearchSlot.GroupHeader -> "slot_header_${slot.group.name}"
    SearchSlot.WebFallback -> "slot_web_fallback"
}

@Composable
private fun WebSearchFallbackRow(
    query: String,
    engine: WebSearchEngine,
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
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.search_web_for_query, query.trim()),
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.search_web_fallback_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppResultRow(
    app: AppEntry,
    isTopMatch: Boolean,
    showEnterHint: Boolean,
    hasUsageReminder: Boolean,
    notificationCount: Int = 0,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typewayHaptics = rememberTypewayHaptics()
    val textOnly = LocalTextOnlyMode.current
    val frosted = LocalFrostedGlassEnabled.current
    val shape = RoundedCornerShape(20.dp)
    val containerColor = if (isTopMatch) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (frosted) 0.82f else 1f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (frosted) 0.74f else 0.94f)
    }
    val contentColor = if (isTopMatch) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val border = when {
        isTopMatch -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        frosted -> BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f))
        else -> null
    }
    val subtitle = remember(app.kind, app.webUrl) {
        if (app.kind == AppEntryKind.WEB_SHORTCUT) {
            app.webUrl?.let(WebShortcutUrlUtils::extractDisplayHost)?.takeIf { it.isNotEmpty() }
        } else {
            null
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    typewayHaptics.longPress()
                    onLongClick()
                },
            ),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (textOnly) 12.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!textOnly) {
                AppIcon(app = app, size = 44.dp, notificationCount = notificationCount)
                Spacer(modifier = Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isTopMatch) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.72f),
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
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = stringResource(R.string.usage_reminder_active_cd),
                    tint = if (isTopMatch) {
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                    },
                    modifier = Modifier.size(16.dp),
                )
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
    searchEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val currentOnSearchBarTap by rememberUpdatedState(onSearchBarTap)
    val amoled = LocalAmoledBlack.current
    val frosted = LocalFrostedGlassEnabled.current
    val searchBorder = BorderStroke(
        width = 1.dp,
        color = if (frosted) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(
                alpha = if (amoled) 0.55f else 0.28f,
            )
        },
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
            alpha = if (frosted) 0.74f else 1f,
        ),
        border = searchBorder,
        tonalElevation = if (frosted) 0.dp else 2.dp,
        shadowElevation = if (frosted) 0.dp else 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                // Observe taps in the Initial pass without consuming them so a single tap always
                // re-requests focus and raises the keyboard after it was hidden, while taps on
                // the clear/settings buttons and text cursor placement still work. While the A–Z
                // drawer is open the search bar is completely inert (never requests focus).
                .pointerInput(searchEnabled) {
                    if (!searchEnabled) return@pointerInput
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

                        if (released && !moved && searchEnabled) {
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
                enabled = searchEnabled,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .focusProperties { canFocus = searchEnabled },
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

            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(tween(120)) + scaleIn(tween(140)),
                exit = fadeOut(tween(90)) + scaleOut(tween(110)),
            ) {
                IconButton(onClick = onClear, enabled = searchEnabled) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            IconButton(onClick = onAppsClick, enabled = searchEnabled) {
                Icon(
                    imageVector = Icons.Filled.Apps,
                    contentDescription = stringResource(R.string.apps_drawer_open),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(onClick = onSettingsClick, enabled = searchEnabled) {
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
private const val DRAWER_IME_SETTLE_DELAY_MS = 80L
private const val QUICK_ACTION_RESULT_LIMIT = 4
private val SWIPE_HIDE_THRESHOLD = 56.dp
private val SWIPE_OPEN_SHADE_THRESHOLD = 64.dp
private val SWIPE_OPEN_DRAWER_THRESHOLD = 64.dp
private val SWIPE_HORIZONTAL_THRESHOLD = 72.dp
