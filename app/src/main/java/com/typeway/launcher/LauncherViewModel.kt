package com.typeway.launcher

import android.Manifest
import android.app.Application
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.typeway.launcher.backup.BackupError
import com.typeway.launcher.backup.BackupManager
import com.typeway.launcher.backup.BackupParseResult
import com.typeway.launcher.backup.BackupUiState
import com.typeway.launcher.calendar.CalendarRepository
import com.typeway.launcher.calendar.LocalCalendarInfo
import com.typeway.launcher.calendar.UpcomingEvent
import com.typeway.launcher.data.AppCustomization
import com.typeway.launcher.data.AppCustomizationCodec
import com.typeway.launcher.data.AppCustomizationOps
import com.typeway.launcher.data.AppCustomizationRepository
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.AppRepository
import com.typeway.launcher.data.AppShortcut
import com.typeway.launcher.data.AppShortcutsRepository
import com.typeway.launcher.data.FavoriteApp
import com.typeway.launcher.data.FavoritesConfig
import com.typeway.launcher.data.FavoritesOps
import com.typeway.launcher.data.FavoritesRepository
import com.typeway.launcher.data.FavoritesDisplayMode
import com.typeway.launcher.data.AToZRailSide
import com.typeway.launcher.data.AToZRailSize
import com.typeway.launcher.data.AToZTopStripMode
import com.typeway.launcher.data.AppThemeMode
import com.typeway.launcher.data.AtAGlanceAlignment
import com.typeway.launcher.data.ClockFontWeightOption
import com.typeway.launcher.data.ColorPaletteOption
import com.typeway.launcher.data.FrecencyCalculator
import com.typeway.launcher.data.HomeTextColor
import com.typeway.launcher.data.HomeButtonAction
import com.typeway.launcher.data.SettingsRepository
import com.typeway.launcher.data.ShortcutsUiState
import com.typeway.launcher.data.SupportReminderDecision
import com.typeway.launcher.data.SupportReminderManager
import com.typeway.launcher.data.UsageData
import com.typeway.launcher.data.UsageRepository
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.iconpack.IconPackInfo
import com.typeway.launcher.iconpack.IconPackManager
import com.typeway.launcher.media.NotificationAccess
import com.typeway.launcher.media.NowPlayingController
import com.typeway.launcher.media.NowPlayingState
import com.typeway.launcher.network.SimpleHttpClient
import com.typeway.launcher.search.AppSearchMatcher
import com.typeway.launcher.search.ContactEntry
import com.typeway.launcher.search.ContactPhoneUtils
import com.typeway.launcher.search.ContactSearchLogic
import com.typeway.launcher.search.ContactsSearchProvider
import com.typeway.launcher.search.FileEntry
import com.typeway.launcher.search.HiddenAppsAccess
import com.typeway.launcher.search.FileSearchLogic
import com.typeway.launcher.search.FilesSearchMode
import com.typeway.launcher.search.FilesSearchProvider
import com.typeway.launcher.search.SearchCandidate
import com.typeway.launcher.search.SearchNormalizer
import com.typeway.launcher.search.SystemActionId
import com.typeway.launcher.search.SystemActionsController
import com.typeway.launcher.search.WebSearchEngine
import com.typeway.launcher.update.ApkInstallOutcome
import com.typeway.launcher.update.ApkInstaller
import com.typeway.launcher.update.UpdateChecker
import com.typeway.launcher.ui.settings.SettingsCategory
import com.typeway.launcher.update.UpdateInstallState
import com.typeway.launcher.update.UpdateState
import com.typeway.launcher.weather.CoarseLocationProvider
import com.typeway.launcher.weather.MiWeatherDetector
import com.typeway.launcher.weather.WeatherError
import com.typeway.launcher.weather.WeatherLocation
import com.typeway.launcher.weather.WeatherMode
import com.typeway.launcher.weather.WeatherPlace
import com.typeway.launcher.weather.WeatherProviders
import com.typeway.launcher.weather.WeatherSnapshot
import com.typeway.launcher.weather.geocodeCity
import com.typeway.launcher.widget.LauncherWidgetHost
import com.typeway.launcher.widget.WidgetCatalog
import com.typeway.launcher.widget.clampWidgetHeightDp
import com.typeway.launcher.widget.WidgetHeight
import com.typeway.launcher.widget.WidgetProviderEntry
import com.typeway.launcher.widget.WidgetStackHeight
import com.typeway.launcher.widget.WidgetStackPlacement
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.UUID

enum class LauncherScreen {
    Home,
    Settings,
    FavoritesManager,
    HiddenAppsManager,
}

data class CitySearchUiState(
    val loading: Boolean = false,
    val results: List<WeatherPlace> = emptyList(),
    val failed: Boolean = false,
    val searched: Boolean = false,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Application
        get() = getApplication()

    private val appRepository = AppRepository(application)
    private val settingsRepository = SettingsRepository(application)
    private val favoritesRepository = FavoritesRepository(application)
    private val calendarRepository = CalendarRepository(application)
    private val locationProvider = CoarseLocationProvider(application)
    private val usageRepository = UsageRepository(application)
    private val customizationRepository = AppCustomizationRepository(application)
    private val shortcutsRepository = AppShortcutsRepository(application)
    private val contactsProvider = ContactsSearchProvider(application)
    private val filesProvider = FilesSearchProvider(application)
    private val iconPackManager = IconPackManager(application)
    private val nowPlayingController = NowPlayingController(application)
    private val systemActionsController = SystemActionsController(application)
    private val matcher = AppSearchMatcher()

    val nowPlaying: StateFlow<NowPlayingState?> = nowPlayingController.state
    val flashlightOn: StateFlow<Boolean> = systemActionsController.flashlightOn
    val flashlightAvailable: StateFlow<Boolean> = systemActionsController.flashlightAvailable

    private val _hiddenAppsUnlocked = MutableStateFlow(false)
    val hiddenAppsUnlocked: StateFlow<Boolean> = _hiddenAppsUnlocked.asStateFlow()

    val widgetHost: LauncherWidgetHost = LauncherWidgetHost(application)

    // --- Navigation, search, launch --------------------------------------------------------

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _screen = MutableStateFlow(LauncherScreen.Home)
    val screen: StateFlow<LauncherScreen> = _screen.asStateFlow()

    /** Optional requested Settings sub-screen (deep link), consumed by SettingsScreen. */
    private val _settingsCategoryRequest = MutableStateFlow<SettingsCategory?>(null)
    val settingsCategoryRequest: StateFlow<SettingsCategory?> = _settingsCategoryRequest.asStateFlow()

    private val _isLaunching = MutableStateFlow(false)
    val isLaunching: StateFlow<Boolean> = _isLaunching.asStateFlow()

    /** Monotonic event emitted on every system Home press (Home intent / returning Home). */
    private val _homeResetTick = MutableStateFlow(0L)
    val homeResetTick: StateFlow<Long> = _homeResetTick.asStateFlow()

    /** Pending voluntary support reminder to display on the idle Home screen, if any. */
    private val _supportReminderDecision = MutableStateFlow<SupportReminderDecision?>(null)
    val supportReminderDecision: StateFlow<SupportReminderDecision?> =
        _supportReminderDecision.asStateFlow()

    /** null while the persisted onboarding gate is loading; true = show first-run guide. */
    private val _onboardingGate = MutableStateFlow<Boolean?>(null)
    val onboardingGate: StateFlow<Boolean?> = _onboardingGate.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings(),
    )

    val apps: StateFlow<List<AppEntry>> = appRepository.apps

    val favorites: StateFlow<FavoritesConfig> = favoritesRepository.favorites.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = FavoritesConfig(),
    )

    val usageData: StateFlow<UsageData> = usageRepository.usageData.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UsageData(),
    )

    val customization: StateFlow<AppCustomization> = customizationRepository.customization.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppCustomization(),
    )

    private val _shortcutsState = MutableStateFlow<ShortcutsUiState?>(null)
    val shortcutsState: StateFlow<ShortcutsUiState?> = _shortcutsState.asStateFlow()

    /**
     * Ranked app results for the current query; #1 match is first. Hidden apps stay filtered out
     * unless the exact secret phrase is typed (and biometric unlock, if enabled, has succeeded),
     * in which case all hidden apps are revealed.
     */
    val searchResults: StateFlow<List<AppEntry>> = combine(
        appRepository.apps,
        _query,
        customization,
        usageData,
        combine(
            settingsRepository.settings
                .map { HiddenAccessSettings(it.hiddenAppsSecretPhrase, it.hiddenAppsBiometricEnabled) }
                .distinctUntilChanged(),
            _hiddenAppsUnlocked,
        ) { hiddenSettings, unlocked ->
            HiddenAccessState(
                secretPhrase = hiddenSettings.secretPhrase,
                biometricEnabled = hiddenSettings.biometricEnabled,
                unlocked = unlocked,
            )
        },
    ) { apps, rawQuery, custom, usage, hiddenAccess ->
        if (rawQuery.isBlank()) {
            emptyList()
        } else {
            val isSecretPhrase = HiddenAppsAccess.matchesSecretPhrase(rawQuery, hiddenAccess.secretPhrase)
            val canRevealHidden = isSecretPhrase &&
                (!hiddenAccess.biometricEnabled || hiddenAccess.unlocked)
            if (canRevealHidden) {
                apps.asSequence()
                    .filter { it.id in custom.hiddenKeys }
                    .sortedWith(
                        compareBy<AppEntry> { SearchNormalizer.normalize(it.label) }
                            .thenBy { it.id },
                    )
                    .toList()
            } else {
                val byId = apps.associateBy { it.id }
                val candidates = apps.asSequence()
                    .filter { it.id !in custom.hiddenKeys }
                    .map { app ->
                        SearchCandidate(
                            id = app.id,
                            label = app.label,
                            aliases = aliasesForSearch(app, custom),
                        )
                    }
                    .toList()
                val normalizedQuery = SearchNormalizer.normalize(rawQuery)
                val frecency = FrecencyCalculator.bonuses(usage, System.currentTimeMillis(), normalizedQuery)
                matcher.search(rawQuery, candidates, frecency)
                    .mapNotNull { result -> byId[result.candidate.id] }
            }
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList(),
    )

    /** Up to 8 apps shown in the A–Z drawer bottom section below Z (recently installed or most used). */
    val aToZTopStripApps: StateFlow<List<AppEntry>> = combine(
        appRepository.apps,
        usageData,
        settingsRepository.settings.map { it.aToZTopStripMode }.distinctUntilChanged(),
        customization,
    ) { apps, usage, mode, custom ->
        val visible = apps.filter { it.id !in custom.hiddenKeys }
        when (mode) {
            AToZTopStripMode.OFF -> emptyList()
            AToZTopStripMode.RECENTLY_INSTALLED -> visible
                .filter { it.firstInstallTime > 0L }
                .sortedWith(
                    compareByDescending<AppEntry> { it.firstInstallTime }
                        .thenBy { SearchNormalizer.normalize(it.label) }
                        .thenBy { it.id },
                )
                .take(TOP_STRIP_LIMIT)

            AToZTopStripMode.MOST_USED -> {
                val bonuses = FrecencyCalculator.bonuses(usage, System.currentTimeMillis())
                visible.asSequence()
                    .mapNotNull { app ->
                        val bonus = bonuses[app.id] ?: return@mapNotNull null
                        app to bonus
                    }
                    .sortedWith(
                        compareByDescending<Pair<AppEntry, Double>> { it.second }
                            .thenBy { SearchNormalizer.normalize(it.first.label) }
                            .thenBy { it.first.id },
                    )
                    .take(TOP_STRIP_LIMIT)
                    .map { it.first }
                    .toList()
            }
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList(),
    )

    private var lastAutoLaunchedQuery: String? = null
    private var shortcutsJob: Job? = null
    private var contactsJob: Job? = null
    private var filesJob: Job? = null
    private var backupJob: Job? = null

    // --- Universal search sources, connectors & backup -------------------------------------

    private val _contacts = MutableStateFlow<List<ContactEntry>>(emptyList())
    val contacts: StateFlow<List<ContactEntry>> = _contacts.asStateFlow()

    private val _files = MutableStateFlow<List<FileEntry>>(emptyList())
    val files: StateFlow<List<FileEntry>> = _files.asStateFlow()

    private val _filesIndexing = MutableStateFlow(false)
    val filesIndexing: StateFlow<Boolean> = _filesIndexing.asStateFlow()

    private val _whatsappAvailable = MutableStateFlow(false)
    val whatsappAvailable: StateFlow<Boolean> = _whatsappAvailable.asStateFlow()

    private val _backupState = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks.asStateFlow()
    private val _iconPacksLoading = MutableStateFlow(false)
    val iconPacksLoading: StateFlow<Boolean> = _iconPacksLoading.asStateFlow()
    private var iconPacksJob: Job? = null
    private var appInForeground = false

    /** Up to 4 contact matches for the current query (only when Search Contacts is enabled). */
    val contactResults: StateFlow<List<ContactEntry>> = combine(
        _query,
        _contacts,
        settingsRepository.settings.map { it.contactsSearchEnabled }.distinctUntilChanged(),
    ) { rawQuery, contacts, enabled ->
        if (!enabled) {
            emptyList()
        } else {
            ContactSearchLogic.matchContacts(rawQuery, contacts, limit = CONTACT_RESULT_LIMIT)
                .map { it.contact }
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList(),
    )

    /** Up to 5 local file matches for the current query (only when Files search is not OFF). */
    val fileResults: StateFlow<List<FileEntry>> = combine(
        _query,
        _files,
        settingsRepository.settings.map { it.filesSearchMode }.distinctUntilChanged(),
    ) { rawQuery, files, mode ->
        if (mode == FilesSearchMode.OFF) {
            emptyList()
        } else {
            FileSearchLogic.matchFiles(rawQuery, files, limit = FILE_RESULT_LIMIT)
                .map { it.file }
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList(),
    )

    // --- Calendar --------------------------------------------------------------------------

    private val _calendarEvents = MutableStateFlow<List<UpcomingEvent>>(emptyList())
    val calendarEvents: StateFlow<List<UpcomingEvent>> = _calendarEvents.asStateFlow()

    private val _availableCalendars = MutableStateFlow<List<LocalCalendarInfo>>(emptyList())
    val availableCalendars: StateFlow<List<LocalCalendarInfo>> = _availableCalendars.asStateFlow()

    private val _calendarPermissionGranted = MutableStateFlow(calendarRepository.hasPermission())
    val calendarPermissionGranted: StateFlow<Boolean> = _calendarPermissionGranted.asStateFlow()

    // --- Weather ---------------------------------------------------------------------------

    private val _weather = MutableStateFlow<WeatherSnapshot?>(null)
    val weather: StateFlow<WeatherSnapshot?> = _weather.asStateFlow()

    private val _weatherLoading = MutableStateFlow(false)
    val weatherLoading: StateFlow<Boolean> = _weatherLoading.asStateFlow()

    private val _weatherError = MutableStateFlow<WeatherError?>(null)
    val weatherError: StateFlow<WeatherError?> = _weatherError.asStateFlow()

    private val _citySearchState = MutableStateFlow(CitySearchUiState())
    val citySearchState: StateFlow<CitySearchUiState> = _citySearchState.asStateFlow()

    private var weatherJob: Job? = null
    private var weatherRequestGeneration = 0
    private var previousWeatherTrigger: WeatherTrigger? = null
    private var citySearchJob: Job? = null

    // --- Widgets ---------------------------------------------------------------------------

    private val _widgetProviders = MutableStateFlow<List<WidgetProviderEntry>>(emptyList())
    val widgetProviders: StateFlow<List<WidgetProviderEntry>> = _widgetProviders.asStateFlow()

    private val _widgetProvidersLoading = MutableStateFlow(false)
    val widgetProvidersLoading: StateFlow<Boolean> = _widgetProvidersLoading.asStateFlow()

    private var widgetProvidersJob: Job? = null

    // --- Updates ---------------------------------------------------------------------------

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _updateInstallState = MutableStateFlow<UpdateInstallState>(UpdateInstallState.Idle)
    val updateInstallState: StateFlow<UpdateInstallState> = _updateInstallState.asStateFlow()

    private var updateJob: Job? = null
    private var updateInstallJob: Job? = null
    private var pendingUpdateApkFile: File? = null
    private var pendingUpdateAssetName: String? = null

    init {
        // Persist the first-use timestamp once so the voluntary support reminder schedule is stable.
        viewModelScope.launch { settingsRepository.ensureFirstUseTimestamp() }

        // Resolve the selected external icon pack whenever the persisted preference changes.
        viewModelScope.launch {
            settingsRepository.settings
                .map { it.iconPackPackage }
                .distinctUntilChanged()
                .collect { pkg -> appRepository.setActiveIconPack(pkg) }
        }
        appRepository.onActiveIconPackUnavailable = { missingPackage ->
            viewModelScope.launch {
                val current = settingsRepository.settings.first()
                if (current.iconPackPackage == missingPackage) {
                    settingsRepository.setIconPackPackage(null)
                    refreshIconPacks()
                }
            }
        }

        // First-run onboarding gate: existing users with saved favorites are auto-marked done.
        viewModelScope.launch {
            val current = settingsRepository.settings.first()
            if (current.onboardingCompleted) {
                _onboardingGate.value = false
            } else {
                val savedFavorites = favoritesRepository.favorites.first()
                if (savedFavorites.items.isNotEmpty()) {
                    settingsRepository.setOnboardingCompleted(true)
                    _onboardingGate.value = false
                } else {
                    _onboardingGate.value = true
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.settings
                .map { it.onboardingCompleted }
                .distinctUntilChanged()
                .collect { completed -> if (completed) _onboardingGate.value = false }
        }

        // Changing/clearing the secret phrase or biometric protection re-locks hidden apps.
        viewModelScope.launch {
            settingsRepository.settings
                .map { it.hiddenAppsSecretPhrase to it.hiddenAppsBiometricEnabled }
                .distinctUntilChanged()
                .collect { _hiddenAppsUnlocked.value = false }
        }

        // "Now Playing" follows its toggle and only runs while Typeway is in the foreground.
        viewModelScope.launch {
            settingsRepository.settings
                .map { it.nowPlayingEnabled }
                .distinctUntilChanged()
                .collect { enabled -> syncNowPlaying(enabled) }
        }
        refreshIconPacks()

        // Auto-launch a single search match (default OFF).
        viewModelScope.launch {
            combine(
                appRepository.apps,
                _query,
                settingsRepository.settings,
                customization,
            ) { apps, rawQuery, userSettings, custom ->
                AutoLaunchInput(
                    apps = apps,
                    query = rawQuery,
                    settings = userSettings,
                    customization = custom,
                )
            }.collectLatest { input ->
                maybeAutoLaunch(input)
            }
        }

        // Calendar settings (enable toggle / calendar selection) are the single source of truth
        // for refreshing the At a Glance events.
        viewModelScope.launch {
            // Use the DataStore flow directly (not the StateFlow with its default value) so the
            // first emitted value reflects persisted settings and never triggers a spurious fetch.
            settingsRepository.settings
                .map { CalendarTrigger(enabled = it.calendarEnabled, selectedIds = it.selectedCalendarIds) }
                .distinctUntilChanged()
                .collect { trigger -> refreshCalendarEventsFor(trigger) }
        }

        // Weather source/location changes refresh immediately; the first persisted emission
        // (including after app restarts) respects the 30-minute cache TTL.
        viewModelScope.launch {
            settingsRepository.settings
                .map { WeatherTrigger(mode = it.weatherMode, city = it.weatherCity, useCoarse = it.weatherUseCoarseLocation) }
                .distinctUntilChanged()
                .collect { trigger ->
                    val force = previousWeatherTrigger != null
                    previousWeatherTrigger = trigger
                    refreshWeather(force = force)
                }
        }

        // Opt-in contacts search: reload whenever the toggle changes or permission is granted.
        viewModelScope.launch {
            settingsRepository.settings
                .map { it.contactsSearchEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) {
                        refreshContacts(force = true)
                    } else {
                        contactsJob?.cancel()
                        contactsProvider.clearCache()
                        _contacts.value = emptyList()
                    }
                }
        }

        // Opt-in files search: rebuild the lightweight index when mode or SAF folders change.
        viewModelScope.launch {
            settingsRepository.settings
                .map { FilesTrigger(mode = it.filesSearchMode, folderUris = it.filesFolderUris) }
                .distinctUntilChanged()
                .collect { trigger ->
                    if (trigger.mode == FilesSearchMode.OFF) {
                        filesJob?.cancel()
                        filesProvider.clearCache()
                        _files.value = emptyList()
                        _filesIndexing.value = false
                    } else {
                        refreshFiles(force = true)
                    }
                }
        }

        _whatsappAvailable.value = detectWhatsApp()
    }

    // --- Lifecycle hooks (called by MainActivity / HomeScreen) -----------------------------

    /** Called from Activity.onStart: connects widgets and resumes foreground media observation. */
    fun onAppStart() {
        appInForeground = true
        widgetHost.startListeningSafely()
        syncNowPlaying()
    }

    /** Called from Activity.onStop: stops widget updates and clears Now Playing while backgrounded. */
    fun onAppStop() {
        appInForeground = false
        widgetHost.stopListeningSafely()
        nowPlayingController.stop()
    }

    /** Called from Activity.onResume: refresh calendar, weather, statuses and media access. */
    fun onAppResume() {
        _isLaunching.value = false
        refreshCalendarOnResume()
        refreshWeather(force = false)
        refreshContacts(force = true)
        refreshFiles(force = false)
        _whatsappAvailable.value = detectWhatsApp()
        resumePendingUpdateInstall()
        nowPlayingController.onPermissionMaybeChanged()
        refreshIconPacks()
    }

    private fun syncNowPlaying(enabled: Boolean = settings.value.nowPlayingEnabled) {
        if (appInForeground && enabled) {
            nowPlayingController.start()
        } else {
            nowPlayingController.stop()
        }
    }

    /** Called by HomeScreen on ON_RESUME to reset the launch guard. */
    fun onResume() {
        _isLaunching.value = false
    }

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
        if (_hiddenAppsUnlocked.value &&
            !HiddenAppsAccess.matchesSecretPhrase(newQuery, settings.value.hiddenAppsSecretPhrase)
        ) {
            _hiddenAppsUnlocked.value = false
        }
    }

    fun clearQuery() {
        _query.value = ""
        _hiddenAppsUnlocked.value = false
    }

    fun unlockHiddenApps() {
        _hiddenAppsUnlocked.value = true
    }

    fun resetHiddenAppsUnlocked() {
        _hiddenAppsUnlocked.value = false
    }

    fun openSettings(category: SettingsCategory? = null) {
        _query.value = ""
        _hiddenAppsUnlocked.value = false
        _supportReminderDecision.value = null
        _settingsCategoryRequest.value = category
        _screen.value = LauncherScreen.Settings
    }

    fun consumeSettingsCategoryRequest() {
        _settingsCategoryRequest.value = null
    }

    fun closeSettings() {
        _settingsCategoryRequest.value = null
        _screen.value = LauncherScreen.Home
    }

    fun openFavoritesManager() {
        _screen.value = LauncherScreen.FavoritesManager
    }

    fun closeFavoritesManager() {
        _screen.value = LauncherScreen.Settings
    }

    fun openHiddenAppsManager() {
        _screen.value = LauncherScreen.HiddenAppsManager
    }

    fun closeHiddenAppsManager() {
        _screen.value = LauncherScreen.Settings
    }

    /**
     * Handles the system Home intent: returns to Home from other in-launcher screens and always
     * emits a fresh monotonic reset event so HomeScreen can clear overlays, reset the query and
     * run the configured Home-button action (default: reset everything & show keyboard).
     */
    fun handleHomeIntent() {
        if (_onboardingGate.value != false) return
        if (_screen.value != LauncherScreen.Home) {
            _query.value = ""
            _hiddenAppsUnlocked.value = false
            _settingsCategoryRequest.value = null
            _screen.value = LauncherScreen.Home
        }
        _supportReminderDecision.value = null
        _homeResetTick.value += 1L
    }

    // --- Voluntary support reminder --------------------------------------------------------

    /** Evaluates the reminder schedule; call only when the idle Home screen is visible. */
    fun evaluateSupportReminder(nowMs: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            settingsRepository.ensureFirstUseTimestamp(nowMs)
            if (_onboardingGate.value != false || _screen.value != LauncherScreen.Home) return@launch
            val current = settingsRepository.settings.first()
            val decision = SupportReminderManager.evaluateSupportReminder(
                nowMs = nowMs,
                firstInstallOrUseTimestampMs = current.firstInstallOrUseTimestampMs,
                supportReminderStage = current.supportReminderStage,
                lastSupportReminderShownMs = current.lastSupportReminderShownMs,
                neverShowAgain = current.supportReminderNeverShowAgain,
            )
            if (decision.shouldShow) {
                _supportReminderDecision.value = decision
            }
        }
    }

    /** Saves the reminder outcome once and dismisses the dialog. */
    fun completeSupportReminder(neverShowAgain: Boolean) {
        val decision = _supportReminderDecision.value ?: return
        _supportReminderDecision.value = null
        viewModelScope.launch {
            settingsRepository.recordSupportReminderShown(
                targetStage = decision.targetStage,
                shownAtMs = System.currentTimeMillis(),
                neverShowAgain = neverShowAgain && decision.showNeverShowAgain,
            )
        }
    }

    // --- Basic settings --------------------------------------------------------------------

    fun setAllowHidingKeyboard(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAllowHidingKeyboard(enabled) }
    }

    fun setAutoLaunchSingleMatch(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoLaunchSingleMatch(enabled) }
    }

    fun setWebSearchEngine(engine: WebSearchEngine) {
        viewModelScope.launch { settingsRepository.setWebSearchEngine(engine) }
    }

    fun setWallpaperScrimAlpha(alpha: Float) {
        viewModelScope.launch { settingsRepository.setWallpaperScrimAlpha(alpha) }
    }

    fun setFavoriteIconSizeDp(sizeDp: Int) {
        viewModelScope.launch { settingsRepository.setFavoriteIconSizeDp(sizeDp) }
    }

    fun setFavoriteColumns(columns: Int) {
        viewModelScope.launch { settingsRepository.setFavoriteColumns(columns) }
    }

    fun setFavoritesRowCount(rows: Int) {
        viewModelScope.launch { settingsRepository.setFavoritesRowCount(rows) }
    }

    fun setWidgetStackHeight(height: WidgetStackHeight) {
        viewModelScope.launch { settingsRepository.setWidgetStackHeight(height) }
    }

    fun setWidgetStackPlacement(placement: WidgetStackPlacement) {
        viewModelScope.launch { settingsRepository.setWidgetStackPlacement(placement) }
    }

    fun setShowFavoriteLabels(show: Boolean) {
        viewModelScope.launch { settingsRepository.setShowFavoriteLabels(show) }
    }

    fun setThemedIconsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setThemedIconsEnabled(enabled) }
    }

    fun setClearSearchOnAppLaunch(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setClearSearchOnAppLaunch(enabled) }
    }

    fun setHomeButtonAction(action: HomeButtonAction) {
        viewModelScope.launch { settingsRepository.setHomeButtonAction(action) }
    }

    fun setHideKeyboardOnAllApps(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHideKeyboardOnAllApps(enabled) }
    }

    fun setHideKeyboardOnScroll(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHideKeyboardOnScroll(enabled) }
    }

    fun setSwipeDownNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSwipeDownNotificationsEnabled(enabled) }
    }

    fun setSwipeUpDrawerEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSwipeUpDrawerEnabled(enabled) }
    }

    fun setDoubleTapLockEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDoubleTapLockEnabled(enabled) }
    }

    fun lockScreen(): Boolean = com.typeway.launcher.service.TypewayAccessibilityService.lockScreen()

    fun setEnterLaunchesTopResult(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setEnterLaunchesTopResult(enabled) }
    }

    fun setQuickActionsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setQuickActionsEnabled(enabled) }
    }

    fun setHiddenAppsSecretPhrase(phrase: String) {
        viewModelScope.launch { settingsRepository.setHiddenAppsSecretPhrase(phrase) }
    }

    fun setHiddenAppsBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHiddenAppsBiometricEnabled(enabled) }
    }

    fun setAppThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settingsRepository.setAppThemeMode(mode) }
    }

    fun setColorPalette(palette: ColorPaletteOption) {
        viewModelScope.launch { settingsRepository.setColorPalette(palette) }
    }

    fun setAmoledBlack(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAmoledBlack(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun setHomeTextColor(color: HomeTextColor) {
        viewModelScope.launch { settingsRepository.setHomeTextColor(color) }
    }

    fun setAtAGlanceAlignment(alignment: AtAGlanceAlignment) {
        viewModelScope.launch { settingsRepository.setAtAGlanceAlignment(alignment) }
    }

    fun setClockFontWeight(weight: ClockFontWeightOption) {
        viewModelScope.launch { settingsRepository.setClockFontWeight(weight) }
    }

    fun setAToZTopStripMode(mode: AToZTopStripMode) {
        viewModelScope.launch { settingsRepository.setAToZTopStripMode(mode) }
    }

    fun setAToZRailSize(size: AToZRailSize) {
        viewModelScope.launch { settingsRepository.setAToZRailSize(size) }
    }

    fun setAToZRailSide(side: AToZRailSide) {
        viewModelScope.launch { settingsRepository.setAToZRailSide(side) }
    }

    fun moveWidgetSlot(appWidgetId: Int, delta: Int) {
        viewModelScope.launch { settingsRepository.moveWidgetSlot(appWidgetId, delta) }
    }


    fun setSupportCardCollapsed(collapsed: Boolean) {
        viewModelScope.launch { settingsRepository.setSupportCardCollapsed(collapsed) }
    }

    fun setNowPlayingEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setNowPlayingEnabled(enabled) }
    }

    fun setIconPackPackage(packageName: String?) {
        viewModelScope.launch { settingsRepository.setIconPackPackage(packageName) }
    }

    fun refreshIconPacks() {
        iconPacksJob?.cancel()
        iconPacksJob = viewModelScope.launch {
            _iconPacksLoading.value = true
            try {
                val packs = withContext(Dispatchers.IO) { iconPackManager.discoverIconPacks() }
                _iconPacks.value = packs
            } finally {
                _iconPacksLoading.value = false
            }
        }
    }

    fun completeOnboarding() {
        _onboardingGate.value = false
        viewModelScope.launch { settingsRepository.setOnboardingCompleted(true) }
    }

    fun restartOnboarding() {
        _onboardingGate.value = true
        _screen.value = LauncherScreen.Home
        _settingsCategoryRequest.value = null
        _supportReminderDecision.value = null
        viewModelScope.launch { settingsRepository.setOnboardingCompleted(false) }
    }

    fun hasNotificationAccess(): Boolean = NotificationAccess.isGranted(appContext)

    fun nowPlayingPrevious() = nowPlayingController.previous()

    fun nowPlayingToggle() = nowPlayingController.togglePlayPause()

    fun nowPlayingNext() = nowPlayingController.next()

    fun openNowPlayingPlayer(activityContext: Context) =
        nowPlayingController.openPlayer(activityContext)

    fun toggleFlashlight(): Boolean = systemActionsController.toggleFlashlight()

    fun performSystemAction(action: SystemActionId): Boolean = systemActionsController.perform(action)

    fun setShowAtAGlance(show: Boolean) {
        viewModelScope.launch { settingsRepository.setShowAtAGlance(show) }
    }

    fun setFavoritesDisplayMode(mode: FavoritesDisplayMode) {
        viewModelScope.launch { settingsRepository.setFavoritesDisplayMode(mode) }
    }

    fun setClockAppPackage(packageName: String?) {
        viewModelScope.launch { settingsRepository.setClockAppPackage(packageName) }
    }

    fun setCalendarAppPackage(packageName: String?) {
        viewModelScope.launch { settingsRepository.setCalendarAppPackage(packageName) }
    }

    fun setWeatherAppPackage(packageName: String?) {
        viewModelScope.launch { settingsRepository.setWeatherAppPackage(packageName) }
    }

    // --- Launching apps & system targets ---------------------------------------------------

    /**
     * Launches [app] and resets the search state so returning to Typeway starts from a clean,
     * idle search bar. Launch failures are swallowed (never crash) and timers are reset.
     */
    fun launchApp(app: AppEntry) {
        val querySnapshot = _query.value
        if (settings.value.clearSearchOnAppLaunch) {
            _query.value = ""
        }
        _hiddenAppsUnlocked.value = false
        _isLaunching.value = true
        val launched = appRepository.launch(app)
        if (!launched) {
            _isLaunching.value = false
            return
        }
        recordLaunch(app.id, querySnapshot)
        // Guards the locked-keyboard IME listener while the target app takes focus.
        viewModelScope.launch {
            delay(LAUNCH_GUARD_MS)
            _isLaunching.value = false
        }
    }

    private fun recordLaunch(componentKey: String, querySnapshot: String) {
        viewModelScope.launch {
            usageRepository.recordLaunch(
                componentKey = componentKey,
                query = querySnapshot.takeIf { it.isNotBlank() },
            )
        }
    }

    fun openWebUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }

    // --- Usage history, aliases, hidden apps & shortcuts -----------------------------------

    fun clearUsageHistory() {
        viewModelScope.launch { usageRepository.clearHistory() }
    }

    fun setAppAliases(componentKey: String, rawInput: String) {
        val aliases = AppCustomizationCodec.parseAliases(rawInput)
        updateCustomization { config -> AppCustomizationOps.setAliases(config, componentKey, aliases) }
    }

    fun hideApp(componentKey: String) {
        updateCustomization { config -> AppCustomizationOps.hideApp(config, componentKey) }
    }

    fun unhideApp(componentKey: String) {
        updateCustomization { config -> AppCustomizationOps.unhideApp(config, componentKey) }
    }

    fun toggleAppHidden(componentKey: String) {
        updateCustomization { config -> AppCustomizationOps.toggleHidden(config, componentKey) }
    }

    private fun updateCustomization(transform: (AppCustomization) -> AppCustomization) {
        viewModelScope.launch { customizationRepository.update(transform) }
    }

    fun loadShortcuts(app: AppEntry) {
        shortcutsJob?.cancel()
        if (!shortcutsRepository.canQueryShortcuts()) {
            // Not the default Home app yet: never query shortcuts (avoids SecurityException).
            _shortcutsState.value = ShortcutsUiState(appId = app.id, shortcuts = emptyList(), loading = false)
            return
        }
        _shortcutsState.value = ShortcutsUiState(appId = app.id, loading = true)
        shortcutsJob = viewModelScope.launch {
            val loaded = shortcutsRepository.loadShortcuts(app)
            if (_shortcutsState.value?.appId == app.id) {
                _shortcutsState.value = ShortcutsUiState(
                    appId = app.id,
                    shortcuts = loaded,
                    loading = false,
                )
            }
        }
    }

    fun clearShortcuts() {
        shortcutsJob?.cancel()
        shortcutsJob = null
        _shortcutsState.value = null
    }

    fun launchShortcut(app: AppEntry, shortcut: AppShortcut) {
        val querySnapshot = _query.value
        if (settings.value.clearSearchOnAppLaunch) {
            _query.value = ""
        }
        _hiddenAppsUnlocked.value = false
        _isLaunching.value = true
        val launched = shortcutsRepository.launchShortcut(shortcut, app.userHandle ?: Process.myUserHandle())
        if (!launched) {
            _isLaunching.value = false
            return
        }
        recordLaunch(app.id, querySnapshot)
        viewModelScope.launch {
            delay(LAUNCH_GUARD_MS)
            _isLaunching.value = false
        }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }

    /** True only for removable (non-system, non-Typeway) packages with an uninstall entry point. */
    fun canUninstallPackage(packageName: String): Boolean {
        if (packageName == appContext.packageName) return false
        val info = runCatching { appContext.packageManager.getApplicationInfo(packageName, 0) }.getOrNull()
            ?: return false
        val systemFlags = ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
        return (info.flags and systemFlags) == 0
    }

    fun uninstallPackage(packageName: String) {
        if (!canUninstallPackage(packageName)) return
        val intent = Intent(
            Intent.ACTION_DELETE,
            Uri.fromParts("package", packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }

    fun openWeatherApp() {
        val saved = settings.value.weatherAppPackage
        val savedApp = saved?.let { packageName -> apps.value.firstOrNull { it.packageName == packageName } }
        val targetApp = savedApp ?: MiWeatherDetector.find(apps.value)
        if (targetApp != null) {
            appRepository.launch(targetApp)
        } else if (saved != null) {
            launchPackage(saved)
        }
    }

    fun openClockApp() {
        val chosen = settings.value.clockAppPackage
        if (chosen != null && launchPackage(chosen)) return

        // Smart default: system clock's alarm screen, then a safe set-alarm fallback.
        val showAlarms = Intent(AlarmClock.ACTION_SHOW_ALARMS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { appContext.startActivity(showAlarms) }.isSuccess) return

        val setAlarm = Intent(AlarmClock.ACTION_SET_ALARM)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(setAlarm) }
    }

    fun openCalendarApp(atMillis: Long? = null) {
        val chosen = settings.value.calendarAppPackage
        if (chosen != null && launchPackage(chosen)) return

        val time = atMillis ?: System.currentTimeMillis()
        val uri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath(time.toString())
            .build()
        val viewIntent = Intent(Intent.ACTION_VIEW, uri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { appContext.startActivity(viewIntent) }.isSuccess) return

        val fallback = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(fallback) }
    }

    private fun launchPackage(packageName: String): Boolean {
        val entry = apps.value.firstOrNull { it.packageName == packageName }
        if (entry != null && appRepository.launch(entry)) return true

        val intent = appContext.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false
        return runCatching { appContext.startActivity(intent) }.isSuccess
    }

    // --- Favorites & folders ---------------------------------------------------------------

    fun pinFavorite(app: AppEntry) {
        updateFavorites { config -> FavoritesOps.pinApp(config, app.toFavoriteApp()) }
    }

    fun removeFavorite(componentKey: String) {
        updateFavorites { config -> FavoritesOps.removeApp(config, componentKey) }
    }

    fun toggleFavorite(app: AppEntry) {
        updateFavorites { config ->
            if (FavoritesOps.isPinned(config, app.id)) {
                FavoritesOps.removeApp(config, app.id)
            } else {
                FavoritesOps.pinApp(config, app.toFavoriteApp())
            }
        }
    }

    fun pinFavoriteByComponentKey(componentKey: String) {
        val app = apps.value.firstOrNull { it.id == componentKey } ?: return
        pinFavorite(app)
    }

    fun createFolder(name: String, initialAppKey: String? = null) {
        val folderId = UUID.randomUUID().toString()
        updateFavorites { config ->
            FavoritesOps.createFolder(
                config = config,
                folderId = folderId,
                name = name,
                initialAppKeys = listOfNotNull(initialAppKey),
            )
        }
    }

    fun renameFolder(folderId: String, newName: String) {
        updateFavorites { config -> FavoritesOps.renameFolder(config, folderId, newName) }
    }

    fun toggleAppInFolder(folderId: String, componentKey: String) {
        updateFavorites { config -> FavoritesOps.toggleAppInFolder(config, folderId, componentKey) }
    }

    fun removeAppFromFolder(folderId: String, componentKey: String) {
        updateFavorites { config -> FavoritesOps.removeAppFromFolder(config, folderId, componentKey) }
    }

    fun removeFavoriteItem(itemId: String) {
        updateFavorites { config -> FavoritesOps.removeItem(config, itemId) }
    }

    fun moveFavoriteItem(itemId: String, delta: Int) {
        updateFavorites { config -> FavoritesOps.moveItem(config, itemId, delta) }
    }

    private fun updateFavorites(transform: (FavoritesConfig) -> FavoritesConfig) {
        viewModelScope.launch { favoritesRepository.update(transform) }
    }

    private fun AppEntry.toFavoriteApp(): FavoriteApp = FavoriteApp(
        componentKey = id,
        packageName = packageName,
        className = activityName,
        userSerialNumber = userSerialNumber,
    )

    private fun aliasesForSearch(app: AppEntry, custom: AppCustomization): List<String> {
        val customAliases = custom.aliases[app.id].orEmpty()
        return if (app.packageName == appContext.packageName &&
            app.activityName == SettingsActivity::class.java.name
        ) {
            (customAliases + SETTINGS_SEARCH_ALIASES).distinct()
        } else {
            customAliases
        }
    }

    // --- Calendar (strictly opt-in) --------------------------------------------------------

    private suspend fun refreshCalendarEventsFor(trigger: CalendarTrigger) {
        val granted = calendarRepository.hasPermission()
        _calendarPermissionGranted.value = granted
        if (trigger.enabled && granted) {
            _calendarEvents.value = calendarRepository.loadUpcomingEvents(trigger.selectedIds)
        } else {
            _calendarEvents.value = emptyList()
        }
    }

    /** Loads device calendars and, on first enable, selects all calendars by default. */
    fun refreshCalendars() {
        viewModelScope.launch { loadCalendarsAndInitializeIfNeeded() }
    }

    private suspend fun loadCalendarsAndInitializeIfNeeded() {
        if (!calendarRepository.hasPermission()) {
            _calendarPermissionGranted.value = false
            _availableCalendars.value = emptyList()
            return
        }
        _calendarPermissionGranted.value = true
        val calendars = calendarRepository.loadCalendars()
        _availableCalendars.value = calendars

        val current = settingsRepository.settings.first()
        if (current.calendarEnabled && !current.calendarSelectionInitialized) {
            settingsRepository.setCalendarSelection(calendars.map { it.id }.toSet(), initialized = true)
        }
    }

    /** Call only after READ_CALENDAR has been granted (Settings permission flow). */
    fun enableCalendarFromSettings() {
        if (!calendarRepository.hasPermission()) {
            _calendarPermissionGranted.value = false
            return
        }
        _calendarPermissionGranted.value = true
        viewModelScope.launch {
            settingsRepository.setCalendarEnabled(true)
            loadCalendarsAndInitializeIfNeeded()
        }
    }

    fun disableCalendarFromSettings() {
        _calendarEvents.value = emptyList()
        viewModelScope.launch { settingsRepository.setCalendarEnabled(false) }
    }

    fun setCalendarSelected(calendarId: Long, selected: Boolean) {
        viewModelScope.launch {
            val current = settingsRepository.settings.first()
            val ids = if (selected) {
                current.selectedCalendarIds + calendarId
            } else {
                current.selectedCalendarIds - calendarId
            }
            settingsRepository.setCalendarSelection(ids, initialized = true)
        }
    }

    fun setAllCalendarsSelected(selected: Boolean) {
        viewModelScope.launch {
            val ids = if (selected) _availableCalendars.value.map { it.id }.toSet() else emptySet()
            settingsRepository.setCalendarSelection(ids, initialized = true)
        }
    }

    private fun refreshCalendarOnResume() {
        viewModelScope.launch {
            val granted = calendarRepository.hasPermission()
            _calendarPermissionGranted.value = granted
            val current = settingsRepository.settings.first()
            if (granted && current.calendarEnabled) {
                if (_availableCalendars.value.isEmpty() || !current.calendarSelectionInitialized) {
                    loadCalendarsAndInitializeIfNeeded()
                }
                val latest = settingsRepository.settings.first()
                _calendarEvents.value = calendarRepository.loadUpcomingEvents(latest.selectedCalendarIds)
            } else {
                if (!granted && current.calendarEnabled) {
                    // Permission was revoked outside the app: disable the opt-in feature cleanly.
                    settingsRepository.setCalendarEnabled(false)
                }
                _calendarEvents.value = emptyList()
            }
        }
    }

    // --- Weather ---------------------------------------------------------------------------

    fun setWeatherMode(mode: WeatherMode) {
        viewModelScope.launch { settingsRepository.setWeatherMode(mode) }
    }

    fun setWeatherUseCoarseLocation(useLocation: Boolean) {
        viewModelScope.launch { settingsRepository.setWeatherUseCoarseLocation(useLocation) }
    }

    fun setWeatherCity(place: WeatherPlace) {
        viewModelScope.launch {
            settingsRepository.setWeatherCity(place)
            _citySearchState.value = CitySearchUiState()
        }
    }

    /** Manual refresh action (Settings button, pill refresh button, long-press). */
    fun refreshWeatherNow() {
        refreshWeather(force = true)
    }

    private fun refreshWeather(force: Boolean) {
        weatherJob?.cancel()
        val generation = ++weatherRequestGeneration

        weatherJob = viewModelScope.launch {
            _weatherLoading.value = true
            _weatherError.value = null
            try {
                // Always read persisted settings (not the StateFlow's default initial value) so
                // startup/resume refreshes see the real mode even before the UI flow catches up.
                val currentSettings = settingsRepository.settings.first()
                val mode = currentSettings.weatherMode
                if (mode != WeatherMode.OPEN_METEO && mode != WeatherMode.MET_NORWAY) {
                    _weather.value = null
                    _weatherError.value = null
                    return@launch
                }

                val cached = runCatching { settingsRepository.weatherCache.first() }.getOrNull()
                val now = System.currentTimeMillis()
                if (!force && cached != null &&
                    cached.source == mode &&
                    now - cached.fetchedAtMillis in 0..WEATHER_CACHE_TTL_MS
                ) {
                    _weather.value = cached
                    return@launch
                }

                // Show matching cached data while refreshing (or when offline), never another mode.
                if (cached != null && cached.source == mode) {
                    _weather.value = cached
                } else if (_weather.value?.source != mode) {
                    _weather.value = null
                }

                val location = resolveWeatherLocation(currentSettings)
                if (location == null) {
                    _weatherError.value = when {
                        currentSettings.weatherUseCoarseLocation && !locationProvider.hasPermission() ->
                            WeatherError.PERMISSION_REQUIRED
                        currentSettings.weatherUseCoarseLocation -> WeatherError.LOCATION_UNAVAILABLE
                        else -> WeatherError.NOT_CONFIGURED
                    }
                    return@launch
                }

                val provider = WeatherProviders.create(mode) ?: return@launch
                val snapshot = provider.fetchCurrent(location, System.currentTimeMillis())
                if (generation != weatherRequestGeneration) return@launch
                settingsRepository.saveWeatherCache(snapshot)
                _weather.value = snapshot
                _weatherError.value = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                if (generation == weatherRequestGeneration) _weatherError.value = WeatherError.OFFLINE
            } catch (_: Exception) {
                if (generation == weatherRequestGeneration) _weatherError.value = WeatherError.PROVIDER_ERROR
            } finally {
                if (generation == weatherRequestGeneration) _weatherLoading.value = false
            }
        }
    }

    private suspend fun resolveWeatherLocation(current: UserSettings): WeatherLocation? =
        if (current.weatherUseCoarseLocation) {
            locationProvider.getCoarseLocation()
        } else {
            current.weatherCity?.let { place ->
                WeatherLocation(
                    name = place.displayName,
                    latitude = place.latitude,
                    longitude = place.longitude,
                )
            }
        }

    fun searchCities(query: String) {
        val trimmed = query.trim()
        citySearchJob?.cancel()
        if (trimmed.isEmpty()) {
            _citySearchState.value = CitySearchUiState()
            return
        }
        _citySearchState.value = CitySearchUiState(loading = true, searched = true)
        citySearchJob = viewModelScope.launch {
            try {
                val language = if (Locale.getDefault().language.equals("pl", ignoreCase = true)) "pl" else "en"
                val results = geocodeCity(trimmed, language)
                _citySearchState.value = CitySearchUiState(loading = false, results = results, searched = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _citySearchState.value = CitySearchUiState(loading = false, failed = true, searched = true)
            }
        }
    }

    fun clearCitySearch() {
        citySearchJob?.cancel()
        _citySearchState.value = CitySearchUiState()
    }

    // --- Widgets ---------------------------------------------------------------------------

    fun addWidgetSlot(appWidgetId: Int, heightDp: Int? = null) {
        viewModelScope.launch {
            settingsRepository.addWidgetSlot(
                appWidgetId = appWidgetId,
                heightDp = heightDp?.let(::clampWidgetHeightDp),
            )
        }
    }

    fun removeWidgetSlot(appWidgetId: Int) {
        widgetHost.deleteAppWidgetIdSafely(appWidgetId)
        viewModelScope.launch { settingsRepository.removeWidgetSlots(setOf(appWidgetId)) }
    }

    fun updateWidgetHeight(appWidgetId: Int, height: WidgetHeight) {
        viewModelScope.launch { settingsRepository.updateWidgetHeight(appWidgetId, height) }
    }

    fun setWidgetHeightDp(appWidgetId: Int, heightDp: Int) {
        viewModelScope.launch { settingsRepository.updateWidgetHeightDp(appWidgetId, heightDp) }
    }

    fun refreshWidgetProviders() {
        widgetProvidersJob?.cancel()
        widgetProvidersJob = viewModelScope.launch {
            _widgetProvidersLoading.value = true
            val loaded = withContext(Dispatchers.IO) { WidgetCatalog.loadInstalledProviders(appContext) }
            _widgetProviders.value = loaded
            _widgetProvidersLoading.value = false
        }
    }

    // --- Updates ---------------------------------------------------------------------------

    fun checkForUpdates() {
        if (!BuildConfig.ENABLE_IN_APP_UPDATER) return
        updateJob?.cancel()
        updateInstallJob?.cancel()
        updateInstallJob = null
        pendingUpdateApkFile = null
        pendingUpdateAssetName = null
        _updateInstallState.value = UpdateInstallState.Idle
        _updateState.value = UpdateState.Checking
        updateJob = viewModelScope.launch {
            try {
                val current = currentAppVersion()
                val state = withContext(Dispatchers.IO) { UpdateChecker.check(current) }
                _updateState.value = state
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _updateState.value = UpdateState.Failed
            }
        }
    }

    /**
     * Downloads the release APK selected by [UpdateChecker] (signed `-release.apk` preferred,
     * never `-unsigned.apk`) into the FileProvider cache and hands it to the package installer.
     * If Android requires "Install unknown apps" permission first, opens that settings screen
     * and retries automatically when the app resumes with the permission granted.
     */
    fun downloadAndInstallUpdate() {
        if (!BuildConfig.ENABLE_IN_APP_UPDATER) return
        val available = _updateState.value as? UpdateState.UpdateAvailable ?: return
        val apkName = available.apkName
        val apkUrl = available.apkDownloadUrl
        if (apkName.isNullOrBlank() || apkUrl.isNullOrBlank()) {
            _updateInstallState.value = UpdateInstallState.NoApkAsset
            return
        }

        // Reuse a verified download from a previous attempt for the same release asset.
        val pending = pendingUpdateApkFile
        if (pendingUpdateAssetName == apkName &&
            pending != null &&
            pending.isFile &&
            pending.length() > 0L
        ) {
            attemptInstallPendingUpdate(pending)
            return
        }

        updateInstallJob?.cancel()
        _updateInstallState.value = UpdateInstallState.Downloading
        updateInstallJob = viewModelScope.launch {
            val downloaded = withContext(Dispatchers.IO) {
                runCatching {
                    ApkInstaller.clearCachedApks(appContext)
                    val destination = ApkInstaller.apkFile(appContext, apkName)
                    SimpleHttpClient.download(apkUrl, destination)
                }.getOrNull()
            }
            if (downloaded == null || !downloaded.isFile || downloaded.length() == 0L) {
                _updateInstallState.value = UpdateInstallState.Failed
                return@launch
            }
            pendingUpdateApkFile = downloaded
            pendingUpdateAssetName = apkName
            attemptInstallPendingUpdate(downloaded)
        }
    }

    /** Retries a pending update install after returning from the "Install unknown apps" screen. */
    private fun resumePendingUpdateInstall() {
        if (!BuildConfig.ENABLE_IN_APP_UPDATER) return
        val pending = pendingUpdateApkFile ?: return
        if (_updateInstallState.value != UpdateInstallState.PermissionRequired) return
        if (pending.isFile && ApkInstaller.canRequestPackageInstalls(appContext)) {
            attemptInstallPendingUpdate(pending)
        }
    }

    private fun attemptInstallPendingUpdate(apkFile: File) {
        when (ApkInstaller.install(appContext, apkFile)) {
            ApkInstallOutcome.InstallerLaunched -> {
                pendingUpdateApkFile = apkFile
                _updateInstallState.value = UpdateInstallState.InstallerLaunched
            }

            ApkInstallOutcome.PermissionRequired -> {
                pendingUpdateApkFile = apkFile
                _updateInstallState.value = UpdateInstallState.PermissionRequired
                ApkInstaller.openUnknownSourcesSettings(appContext)
            }

            ApkInstallOutcome.Failed -> {
                _updateInstallState.value = UpdateInstallState.Failed
            }
        }
    }

    private fun currentAppVersion(): String = runCatching {
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: FALLBACK_VERSION_NAME

    // --- Contacts, local files & backup ----------------------------------------------------

    fun hasContactsPermission(): Boolean = contactsProvider.hasPermission()

    fun setContactsSearchEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setContactsSearchEnabled(enabled)
            if (enabled) {
                refreshContacts(force = true)
            } else {
                contactsProvider.clearCache()
                _contacts.value = emptyList()
            }
        }
    }

    private fun refreshContacts(force: Boolean) {
        contactsJob?.cancel()
        contactsJob = viewModelScope.launch {
            val current = settingsRepository.settings.first()
            val granted = contactsProvider.hasPermission()
            if (!granted) {
                contactsProvider.clearCache()
                _contacts.value = emptyList()
                if (current.contactsSearchEnabled) settingsRepository.setContactsSearchEnabled(false)
                return@launch
            }
            if (!current.contactsSearchEnabled) {
                contactsProvider.clearCache()
                _contacts.value = emptyList()
                return@launch
            }
            _contacts.value = contactsProvider.loadContacts(force = force)
        }
    }

    fun hasAllFilesAccess(): Boolean = filesProvider.hasAllFilesAccess()

    fun setFilesSearchMode(mode: FilesSearchMode) {
        viewModelScope.launch {
            settingsRepository.setFilesSearchMode(mode)
            if (mode == FilesSearchMode.OFF) {
                filesProvider.clearCache()
                _files.value = emptyList()
                _filesIndexing.value = false
            } else {
                refreshFiles(force = true)
            }
        }
    }

    fun addFileFolder(uri: Uri) {
        filesProvider.takePersistableReadPermission(uri)
        viewModelScope.launch {
            settingsRepository.addFileFolderUri(uri.toString())
            refreshFiles(force = true)
        }
    }

    fun removeFileFolder(uriString: String) {
        filesProvider.releasePersistedReadPermission(uriString)
        viewModelScope.launch {
            settingsRepository.removeFileFolderUri(uriString)
            refreshFiles(force = true)
        }
    }

    fun refreshFilesNow() {
        refreshFiles(force = true)
    }

    private fun refreshFiles(force: Boolean) {
        filesJob?.cancel()
        filesJob = viewModelScope.launch {
            val current = settingsRepository.settings.first()
            val mode = current.filesSearchMode
            if (mode == FilesSearchMode.OFF) {
                filesProvider.clearCache()
                _files.value = emptyList()
                _filesIndexing.value = false
                return@launch
            }
            if (mode == FilesSearchMode.ALL_FILES && !filesProvider.hasAllFilesAccess()) {
                filesProvider.clearCache()
                _files.value = emptyList()
                _filesIndexing.value = false
                return@launch
            }
            _filesIndexing.value = true
            try {
                _files.value = filesProvider.loadIndex(mode, current.filesFolderUris, force = force)
            } finally {
                _filesIndexing.value = false
            }
        }
    }

    fun openIndexedFile(entry: FileEntry): Boolean = FilesSearchProvider.openFile(appContext, entry)

    fun openContactCard(contact: ContactEntry) {
        val uri = contact.lookupUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
            ?: ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contact.contactId)
        startExternalActivity(Intent(Intent.ACTION_VIEW, uri))
    }

    fun dialContact(contact: ContactEntry) {
        val uri = ContactPhoneUtils.telUri(contact.phoneNumber) ?: return
        startExternalActivity(Intent(Intent.ACTION_DIAL, Uri.parse(uri)))
    }

    fun smsContact(contact: ContactEntry) {
        val uri = ContactPhoneUtils.smsUri(contact.phoneNumber) ?: return
        startExternalActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(uri)))
    }

    fun openWhatsApp(contact: ContactEntry) {
        val url = ContactPhoneUtils.whatsappUrl(contact.phoneNumber) ?: return
        val packageName = WHATSAPP_PACKAGES.firstOrNull { isPackageInstalled(it) } ?: return
        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(packageName)
        if (!startExternalActivity(appIntent)) {
            startExternalActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    private fun startExternalActivity(intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { appContext.startActivity(intent) }.isSuccess
    }

    private fun isPackageInstalled(packageName: String): Boolean =
        runCatching { appContext.packageManager.getPackageInfo(packageName, 0) }.isSuccess

    private fun detectWhatsApp(): Boolean = WHATSAPP_PACKAGES.any { isPackageInstalled(it) }

    // --- Backup & Restore (SAF) ------------------------------------------------------------

    fun exportBackup(uri: Uri, includeUsage: Boolean) {
        backupJob?.cancel()
        backupJob = viewModelScope.launch {
            _backupState.value = BackupUiState.Working
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    val backup = BackupManager.createBackup(
                        appVersion = currentAppVersion(),
                        exportedAtEpochMs = System.currentTimeMillis(),
                        settings = settingsRepository.settings.first(),
                        favorites = favoritesRepository.favorites.first(),
                        customization = customizationRepository.customization.first(),
                        usage = if (includeUsage) usageRepository.usageData.first() else null,
                        includeUsage = includeUsage,
                    )
                    val bytes = BackupManager.encode(backup).toByteArray(Charsets.UTF_8)
                    val resolver = appContext.contentResolver
                    val output = runCatching { resolver.openOutputStream(uri, "wt") }.getOrNull()
                        ?: resolver.openOutputStream(uri)
                        ?: throw IOException("Unable to open backup file for writing")
                    output.use { stream -> stream.write(bytes) }
                    true
                }.getOrDefault(false)
            }
            _backupState.value = if (success) BackupUiState.Exported else BackupUiState.Error(BackupError.WRITE)
        }
    }

    fun importBackup(uri: Uri, includeUsage: Boolean) {
        backupJob?.cancel()
        backupJob = viewModelScope.launch {
            _backupState.value = BackupUiState.Working
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = appContext.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { reader -> reader.readText() }
                        ?: throw IOException("Unable to open backup file for reading")
                    when (val parsed = BackupManager.parse(raw)) {
                        BackupParseResult.Invalid -> BackupUiState.Error(BackupError.INVALID)
                        is BackupParseResult.UnsupportedVersion -> BackupUiState.Error(BackupError.UNSUPPORTED_VERSION)
                        is BackupParseResult.Success -> {
                            val backup = parsed.backup
                            val accessibleFolders = backup.keyboardAndSearch.filesFolderUris
                                .filter { filesProvider.hasPersistedReadPermission(it) }
                                .toSet()
                            val importedSettings = BackupManager.toImportedSettings(backup, accessibleFolders)
                            settingsRepository.applyBackupSettings(importedSettings)
                            favoritesRepository.update { backup.favorites }
                            customizationRepository.update { backup.customization }
                            if (includeUsage) {
                                backup.usage?.let { usage -> usageRepository.replaceData(usage) }
                            }
                            BackupUiState.Imported
                        }
                    }
                }.getOrElse { BackupUiState.Error(BackupError.READ) }
            }
            _backupState.value = outcome
            if (outcome == BackupUiState.Imported) {
                _supportReminderDecision.value = null
                settingsRepository.ensureFirstUseTimestamp()
                refreshCalendarOnResume()
                refreshContacts(force = true)
                refreshFiles(force = true)
            }
        }
    }

    // --- Auto-launch -----------------------------------------------------------------------

    private suspend fun maybeAutoLaunch(input: AutoLaunchInput) {
        val rawQuery = input.query
        if (rawQuery.isBlank()) {
            lastAutoLaunchedQuery = null
            return
        }
        if (!input.settings.autoLaunchSingleMatch) return
        // Do not relaunch the same query if an unrelated flow emission (e.g. app refresh) occurs.
        if (rawQuery == lastAutoLaunchedQuery) return

        val candidates = input.apps.asSequence()
            .filter { it.id !in input.customization.hiddenKeys }
            .map { app ->
                SearchCandidate(
                    id = app.id,
                    label = app.label,
                    aliases = aliasesForSearch(app, input.customization),
                )
            }
            .toList()
        val matches = matcher.search(rawQuery, candidates)
        if (matches.size != 1) return

        val matchId = matches.first().candidate.id
        val app = input.apps.firstOrNull { it.id == matchId } ?: return

        // Debounce so fast typing through transient single matches does not launch accidentally.
        delay(AUTO_LAUNCH_DEBOUNCE_MS)
        lastAutoLaunchedQuery = rawQuery
        launchApp(app)
    }

    override fun onCleared() {
        weatherJob?.cancel()
        citySearchJob?.cancel()
        widgetProvidersJob?.cancel()
        updateJob?.cancel()
        updateInstallJob?.cancel()
        shortcutsJob?.cancel()
        contactsJob?.cancel()
        filesJob?.cancel()
        backupJob?.cancel()
        iconPacksJob?.cancel()
        nowPlayingController.stop()
        systemActionsController.close()
        contactsProvider.clearCache()
        filesProvider.clearCache()
        widgetHost.stopListeningSafely()
        appRepository.close()
        super.onCleared()
    }

    private data class AutoLaunchInput(
        val apps: List<AppEntry>,
        val query: String,
        val settings: UserSettings,
        val customization: AppCustomization,
    )

    private data class CalendarTrigger(
        val enabled: Boolean,
        val selectedIds: Set<Long>,
    )

    private data class WeatherTrigger(
        val mode: WeatherMode,
        val city: WeatherPlace?,
        val useCoarse: Boolean,
    )

    private data class FilesTrigger(
        val mode: FilesSearchMode,
        val folderUris: Set<String>,
    )

    private data class HiddenAccessSettings(
        val secretPhrase: String,
        val biometricEnabled: Boolean,
    )

    private data class HiddenAccessState(
        val secretPhrase: String,
        val biometricEnabled: Boolean,
        val unlocked: Boolean,
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val AUTO_LAUNCH_DEBOUNCE_MS = 320L
        const val LAUNCH_GUARD_MS = 1_200L
        const val WEATHER_CACHE_TTL_MS = 30L * 60L * 1000L
        const val FALLBACK_VERSION_NAME = "1.0.0"
        const val CONTACT_RESULT_LIMIT = 4
        const val FILE_RESULT_LIMIT = 5
        const val TOP_STRIP_LIMIT = 8
        val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")
        val SETTINGS_SEARCH_ALIASES = listOf("settings", "ustawienia", "typeway settings", "ustawienia typeway")
    }
}
