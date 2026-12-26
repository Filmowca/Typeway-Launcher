package com.typeway.launcher

import android.app.Application
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Process
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.typeway.launcher.backup.BackupError
import com.typeway.launcher.backup.BackupManager
import com.typeway.launcher.backup.BackupParseResult
import com.typeway.launcher.backup.BackupUiState
import com.typeway.launcher.calendar.CalendarRepository
import com.typeway.launcher.calendar.LocalCalendarInfo
import com.typeway.launcher.calendar.UpcomingEvent
import com.typeway.launcher.data.AToZRailSide
import com.typeway.launcher.data.AToZRailSize
import com.typeway.launcher.data.AToZTopStripMode
import com.typeway.launcher.data.AppCategory
import com.typeway.launcher.data.AppCustomization
import com.typeway.launcher.data.AppCustomizationCodec
import com.typeway.launcher.data.AppCustomizationOps
import com.typeway.launcher.data.AppCustomizationRepository
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.AppEntryKind
import com.typeway.launcher.data.AppRepository
import com.typeway.launcher.data.AppShortcut
import com.typeway.launcher.data.AppShortcutsRepository
import com.typeway.launcher.data.AppThemeMode
import com.typeway.launcher.data.AtAGlanceAlignment
import com.typeway.launcher.data.BrowserAppInfo
import com.typeway.launcher.data.ClockFontWeightOption
import com.typeway.launcher.data.ColorPaletteOption
import com.typeway.launcher.data.CustomWebShortcut
import com.typeway.launcher.data.FavoriteApp
import com.typeway.launcher.data.FavoritesConfig
import com.typeway.launcher.data.FavoritesDisplayMode
import com.typeway.launcher.data.FavoritesOps
import com.typeway.launcher.data.FavoritesRepository
import com.typeway.launcher.data.FrecencyCalculator
import com.typeway.launcher.data.HomeButtonAction
import com.typeway.launcher.data.HomeSwipeAction
import com.typeway.launcher.data.HomeTextColor
import com.typeway.launcher.data.IconShapeOption
import com.typeway.launcher.data.NotificationBadgeStyle
import com.typeway.launcher.data.PinnedShortcutRecord
import com.typeway.launcher.data.QuickNote
import com.typeway.launcher.data.QuickNotesOps
import com.typeway.launcher.data.QuickNotesRepository
import com.typeway.launcher.data.SettingsRepository
import com.typeway.launcher.data.ShortcutsUiState
import com.typeway.launcher.data.SupportReminderDecision
import com.typeway.launcher.data.SupportReminderManager
import com.typeway.launcher.data.UsageData
import com.typeway.launcher.data.UsageRepository
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.data.WebShortcutUrlUtils
import com.typeway.launcher.data.WebShortcutsData
import com.typeway.launcher.data.WebShortcutsRepository
import com.typeway.launcher.iconpack.IconPackInfo
import com.typeway.launcher.iconpack.IconPackManager
import com.typeway.launcher.media.NotificationAccess
import com.typeway.launcher.media.NowPlayingController
import com.typeway.launcher.media.NowPlayingState
import com.typeway.launcher.network.SimpleHttpClient
import com.typeway.launcher.search.AppSearchMatcher
import com.typeway.launcher.search.CalendarSearchLogic
import com.typeway.launcher.search.ContactEntry
import com.typeway.launcher.search.ContactPhoneUtils
import com.typeway.launcher.search.ContactSearchLogic
import com.typeway.launcher.search.ContactsSearchProvider
import com.typeway.launcher.search.CurrencyRatesRepository
import com.typeway.launcher.search.CurrencyRatesSnapshot
import com.typeway.launcher.search.CustomSearchBang
import com.typeway.launcher.search.CustomSearchBangsRepository
import com.typeway.launcher.search.FileEntry
import com.typeway.launcher.search.FileSearchLogic
import com.typeway.launcher.search.FilesSearchMode
import com.typeway.launcher.search.FilesSearchProvider
import com.typeway.launcher.search.HiddenAppsAccess
import com.typeway.launcher.search.PreparedSearchCandidate
import com.typeway.launcher.search.SearchCandidate
import com.typeway.launcher.search.SearchNormalizer
import com.typeway.launcher.search.SearchableAppShortcut
import com.typeway.launcher.search.ShortcutSearchLogic
import com.typeway.launcher.search.SystemActionId
import com.typeway.launcher.search.SystemActionsController
import com.typeway.launcher.search.WebSearchEngine
import com.typeway.launcher.service.ActiveAppNotification
import com.typeway.launcher.service.NotificationBadgesStore
import com.typeway.launcher.ui.settings.SettingsCategory
import com.typeway.launcher.update.ApkInstallOutcome
import com.typeway.launcher.update.ApkInstaller
import com.typeway.launcher.update.UpdateChecker
import com.typeway.launcher.update.UpdateInstallState
import com.typeway.launcher.update.UpdateState
import com.typeway.launcher.usage.AppUsageReminderMonitor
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
import com.typeway.launcher.widget.WidgetHeight
import com.typeway.launcher.widget.WidgetProviderEntry
import com.typeway.launcher.widget.WidgetStackHeight
import com.typeway.launcher.widget.WidgetStackPlacement
import com.typeway.launcher.widget.clampWidgetHeightDp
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
    private val webShortcutsRepository = WebShortcutsRepository(application)
    private val calendarRepository = CalendarRepository(application)
    private val locationProvider = CoarseLocationProvider(application)
    private val usageRepository = UsageRepository(application)
    private val customizationRepository = AppCustomizationRepository(application)
    private val shortcutsRepository = AppShortcutsRepository(application)
    private val quickNotesRepository = QuickNotesRepository(application)
    private val customSearchBangsRepository = CustomSearchBangsRepository(application)
    private val currencyRatesRepository = CurrencyRatesRepository(application)
    private val contactsProvider = ContactsSearchProvider(application)
    private val filesProvider = FilesSearchProvider(application)
    private val iconPackManager = IconPackManager(application)
    private val nowPlayingController = NowPlayingController(application)
    private val systemActionsController = SystemActionsController(application)
    private val usageReminderMonitor = AppUsageReminderMonitor.getInstance(application)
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

    /** True once the first persisted UserSettings snapshot has been emitted from DataStore. */
    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings(),
    )

    val webShortcutsData: StateFlow<WebShortcutsData> = webShortcutsRepository.shortcutsData.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = WebShortcutsData(),
    )

    private val _installedBrowsers = MutableStateFlow<List<BrowserAppInfo>>(emptyList())
    val installedBrowsers: StateFlow<List<BrowserAppInfo>> = _installedBrowsers.asStateFlow()

    val customization: StateFlow<AppCustomization> = customizationRepository.customization.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppCustomization(),
    )

    val quickNotes: StateFlow<List<QuickNote>> = quickNotesRepository.notes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList(),
    )

    val customSearchBangs: StateFlow<List<CustomSearchBang>> =
        customSearchBangsRepository.customBangs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    val currencyRates: StateFlow<CurrencyRatesSnapshot?> = currencyRatesRepository.snapshot.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    /** In-memory active notifications per package when Notification Badges are enabled. */
    val activeNotifications: StateFlow<Map<String, List<ActiveAppNotification>>> = combine(
        NotificationBadgesStore.byPackage,
        settingsRepository.settings.map { it.notificationBadgesEnabled }.distinctUntilChanged(),
    ) { map, enabled ->
        if (enabled) map else emptyMap()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyMap(),
    )

    val notificationCounts: StateFlow<Map<String, Int>> = activeNotifications
        .map { map -> map.mapValues { (_, list) -> list.size } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyMap(),
        )

    /**
     * Unified catalog of installed apps, OS-pinned shortcuts (e.g. Chrome / Samsung Internet /
     * Firefox "Add to Home screen"), and custom browser URL shortcuts, with per-app custom display
     * labels applied while keeping original system labels searchable.
     */
    val apps: StateFlow<List<AppEntry>> = combine(
        appRepository.apps,
        webShortcutsData,
        customization.map { it.customLabels }.distinctUntilChanged(),
    ) { installedApps, shortcutsData, customLabels ->
        val pinnedLabels = shortcutsData.pinnedShortcuts.associate { record ->
            WebShortcutUrlUtils.pinnedComponentKey(
                packageName = record.packageName,
                shortcutId = record.shortcutId,
                userSerialNumber = record.userSerialNumber,
            ) to record.customLabel
        }
        val iconByPackage = HashMap<String, androidx.compose.ui.graphics.ImageBitmap?>()
        for (entry in installedApps) {
            if (entry.kind == AppEntryKind.APP && entry.icon != null && entry.packageName !in iconByPackage) {
                iconByPackage[entry.packageName] = entry.icon
            }
        }

        val adjustedInstalled = installedApps.map { entry ->
            val labelOverride = customLabels[entry.id]?.trim()?.takeIf { it.isNotEmpty() }
                ?: if (entry.kind == AppEntryKind.PINNED_SHORTCUT) {
                    pinnedLabels[entry.id]?.trim()?.takeIf { it.isNotEmpty() }
                } else {
                    null
                }
            if (labelOverride != null && labelOverride != entry.label) {
                entry.copy(label = labelOverride, originalLabel = entry.originalLabel)
            } else {
                entry
            }
        }

        val customWebEntries = shortcutsData.webShortcuts.mapNotNull { shortcut ->
            val cleanUrl = WebShortcutUrlUtils.normalizeUrl(shortcut.url) ?: return@mapNotNull null
            val browserPkg = shortcut.browserPackage?.trim()?.takeIf { it.isNotEmpty() }
            val id = WebShortcutUrlUtils.webComponentKey(shortcut.id)
            val baseLabel = WebShortcutUrlUtils.suggestLabel(shortcut.label, cleanUrl)
            val customLabel = customLabels[id]?.trim()?.takeIf { it.isNotEmpty() }
            AppEntry(
                id = id,
                label = customLabel ?: baseLabel,
                componentName = ComponentName(appContext.packageName, "web.${shortcut.id}"),
                packageName = browserPkg.orEmpty(),
                activityName = cleanUrl,
                icon = browserPkg?.let { iconByPackage[it] },
                monochromeIcon = null,
                iconFromPack = false,
                firstInstallTime = shortcut.createdAtEpochMs,
                kind = AppEntryKind.WEB_SHORTCUT,
                webUrl = cleanUrl,
                originalLabel = baseLabel,
                category = AppCategory.SHORTCUTS,
            )
        }

        (adjustedInstalled + customWebEntries).sortedWith(
            compareBy<AppEntry> { it.label.lowercase(Locale.getDefault()) }
                .thenBy { it.packageName }
                .thenBy { it.activityName }
                .thenBy { it.userSerialNumber },
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList(),
    )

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

    private val _shortcutsState = MutableStateFlow<ShortcutsUiState?>(null)
    val shortcutsState: StateFlow<ShortcutsUiState?> = _shortcutsState.asStateFlow()

    /**
     * Pre-normalized search index rebuilt ONLY when the app catalog or custom aliases/hidden list
     * changes — never on keystrokes. Eliminates per-keystroke normalization across 200+ apps.
     */
    private val preparedSearchIndex = combine(
        apps,
        customization,
    ) { catalog, custom ->
        val byId = catalog.associateBy { it.id }
        val visibleCandidates = catalog.asSequence()
            .filter { it.id !in custom.hiddenKeys }
            .map { app ->
                SearchCandidate(
                    id = app.id,
                    label = app.label,
                    aliases = aliasesForSearch(app, custom),
                )
            }
            .toList()
        val hiddenSorted = if (custom.hiddenKeys.isEmpty()) {
            emptyList()
        } else {
            catalog.asSequence()
                .filter { it.id in custom.hiddenKeys }
                .sortedWith(
                    compareBy<AppEntry> { SearchNormalizer.normalize(it.label) }
                        .thenBy { it.id },
                )
                .toList()
        }
        PreparedCatalogIndex(
            byId = byId,
            preparedVisible = matcher.prepare(visibleCandidates),
            hiddenAppsSorted = hiddenSorted,
        )
    }.flowOn(Dispatchers.Default)

    /**
     * Ranked app & shortcut results for the current query; #1 match is first. Hidden apps stay
     * filtered out unless the exact secret phrase is typed (and biometric unlock, if enabled, has
     * succeeded), in which case all hidden apps are revealed.
     */
    val searchResults: StateFlow<List<AppEntry>> = combine(
        preparedSearchIndex,
        _query,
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
    ) { index, rawQuery, usage, hiddenAccess ->
        if (rawQuery.isBlank()) {
            emptyList()
        } else {
            val isSecretPhrase = HiddenAppsAccess.matchesSecretPhrase(rawQuery, hiddenAccess.secretPhrase)
            val canRevealHidden = isSecretPhrase &&
                (!hiddenAccess.biometricEnabled || hiddenAccess.unlocked)
            if (canRevealHidden) {
                index.hiddenAppsSorted
            } else {
                val normalizedQuery = SearchNormalizer.normalize(rawQuery)
                val frecency = FrecencyCalculator.bonuses(usage, System.currentTimeMillis(), normalizedQuery)
                matcher.searchPrepared(rawQuery, index.preparedVisible, frecency)
                    .mapNotNull { result -> index.byId[result.candidate.id] }
            }
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList(),
    )

    /** Up to 8 apps shown in the A–Z drawer bottom section below Z (recently installed or most used). */
    val aToZTopStripApps: StateFlow<List<AppEntry>> = combine(
        apps,
        usageData,
        settingsRepository.settings.map { it.aToZTopStripMode }.distinctUntilChanged(),
        customization,
    ) { catalog, usage, mode, custom ->
        val visible = catalog.filter { it.id !in custom.hiddenKeys }
        when (mode) {
            AToZTopStripMode.OFF -> emptyList()
            AToZTopStripMode.RECENTLY_INSTALLED -> visible
                .filter { it.kind == AppEntryKind.APP && it.firstInstallTime > 0L }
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

    private val _searchableShortcuts = MutableStateFlow<List<SearchableAppShortcut>>(emptyList())
    private val _searchableCalendarEvents = MutableStateFlow<List<UpcomingEvent>>(emptyList())

    /** Up to 4 matching app shortcuts for Universal Search (A1). */
    val shortcutResults: StateFlow<List<SearchableAppShortcut>> = combine(
        _query,
        _searchableShortcuts,
        settingsRepository.settings.map { it.searchAppShortcutsEnabled }.distinctUntilChanged(),
    ) { rawQuery, allShortcuts, enabled ->
        if (!enabled || rawQuery.isBlank()) {
            emptyList()
        } else {
            ShortcutSearchLogic.match(allShortcuts, rawQuery, limit = 4)
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList(),
    )

    /** Up to 4 matching local calendar events for Universal Search (A3, memory-only). */
    val calendarEventResults: StateFlow<List<UpcomingEvent>> = combine(
        _query,
        _searchableCalendarEvents,
        settingsRepository.settings.map { it.searchCalendarEventsEnabled }.distinctUntilChanged(),
    ) { rawQuery, allEvents, enabled ->
        if (!enabled || rawQuery.isBlank()) {
            emptyList()
        } else {
            CalendarSearchLogic.match(allEvents, rawQuery, limit = 4)
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList(),
    )

    /** Up to 4 matching local quick notes for Universal Search (A6). */
    val quickNoteResults: StateFlow<List<QuickNote>> = combine(
        _query,
        quickNotes,
        settingsRepository.settings.map { it.quickNotesEnabled }.distinctUntilChanged(),
    ) { rawQuery, allNotes, enabled ->
        if (!enabled || rawQuery.isBlank() || QuickNotesOps.parseCreateCommand(rawQuery) != null) {
            emptyList()
        } else {
            QuickNotesOps.search(allNotes, rawQuery, limit = 4)
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList(),
    )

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
    private var browsersJob: Job? = null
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
        viewModelScope.launch { settingsRepository.ensureFirstUseTimestamp() }
        viewModelScope.launch {
            settingsRepository.settings.first()
            _settingsLoaded.value = true
        }
        viewModelScope.launch {
            settingsRepository.settings
                .map { it.notificationBadgesEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) NotificationBadgesStore.requestRefresh(appContext)
                }
        }

        viewModelScope.launch {
            settingsRepository.settings
                .map { it.iconPackPackage }
                .distinctUntilChanged()
                .collect { pkg -> appRepository.setActiveIconPack(pkg) }
        }
        viewModelScope.launch {
            customization
                .map { it.customIcons }
                .distinctUntilChanged()
                .collect { overrides -> appRepository.setCustomIcons(overrides) }
        }
        viewModelScope.launch {
            combine(
                apps,
                settingsRepository.settings.map { it.searchAppShortcutsEnabled }.distinctUntilChanged(),
            ) { catalog, enabled -> catalog to enabled }.collectLatest { (catalog, enabled) ->
                _searchableShortcuts.value = if (enabled) {
                    shortcutsRepository.loadAllSearchableShortcuts(catalog)
                } else {
                    emptyList()
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.settings
                .map { it.currencyConversionEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) currencyRatesRepository.refreshIfStale(force = false)
                }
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

        // Refresh installed browsers, WhatsApp presence, and icon packs ONLY when installed
        // packages actually change (instead of querying PackageManager on every Home press).
        viewModelScope.launch {
            appRepository.apps
                .map { list -> list.size to list.hashCode() }
                .distinctUntilChanged()
                .collect {
                    _whatsappAvailable.value = detectWhatsApp()
                    refreshInstalledBrowsers()
                    refreshIconPacks()
                }
        }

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

        viewModelScope.launch {
            settingsRepository.settings
                .map { it.hiddenAppsSecretPhrase to it.hiddenAppsBiometricEnabled }
                .distinctUntilChanged()
                .collect { _hiddenAppsUnlocked.value = false }
        }

        viewModelScope.launch {
            settingsRepository.settings
                .map { it.nowPlayingEnabled }
                .distinctUntilChanged()
                .collect { enabled -> syncNowPlaying(enabled) }
        }

        // Auto-launch a single search match (default OFF): reuses pre-indexed searchResults
        // instead of running a duplicate full-catalog search on the Main thread.
        viewModelScope.launch {
            combine(
                _query,
                searchResults,
                settingsRepository.settings
                    .map { it.autoLaunchSingleMatch to it.hiddenAppsSecretPhrase }
                    .distinctUntilChanged(),
            ) { rawQuery, currentResults, (autoLaunchEnabled, secretPhrase) ->
                AutoLaunchSnapshot(
                    query = rawQuery,
                    results = currentResults,
                    enabled = autoLaunchEnabled,
                    secretPhrase = secretPhrase,
                )
            }.collectLatest { snapshot ->
                maybeAutoLaunch(snapshot)
            }
        }

        viewModelScope.launch {
            settingsRepository.settings
                .map {
                    CalendarTrigger(
                        enabled = it.calendarEnabled,
                        searchEnabled = it.searchCalendarEventsEnabled,
                        selectedIds = it.selectedCalendarIds,
                    )
                }
                .distinctUntilChanged()
                .collect { trigger -> refreshCalendarEventsFor(trigger) }
        }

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
    }

    // --- Lifecycle hooks (called by MainActivity / SettingsActivity / HomeScreen) ----------

    fun onAppStart() {
        appInForeground = true
        widgetHost.startListeningSafely()
        syncNowPlaying()
    }

    fun onAppStop() {
        appInForeground = false
        widgetHost.stopListeningSafely()
        nowPlayingController.stop()
        usageReminderMonitor.onLauncherStopped()
    }

    fun onAppResume() {
        _isLaunching.value = false
        usageReminderMonitor.onLauncherResumed()
        refreshCalendarOnResume()
        refreshWeather(force = false)
        // Use cached contacts on routine Home resumes; full reload happens on permission/toggle change.
        refreshContacts(force = false)
        refreshFiles(force = false)
        if (settings.value.currencyConversionEnabled) {
            viewModelScope.launch { currencyRatesRepository.refreshIfStale(force = false) }
        }
        if (settings.value.notificationBadgesEnabled) {
            NotificationBadgesStore.requestRefresh(appContext)
        }
        if (settings.value.searchAppShortcutsEnabled &&
            _searchableShortcuts.value.isEmpty() &&
            shortcutsRepository.canQueryShortcuts()
        ) {
            viewModelScope.launch {
                _searchableShortcuts.value = shortcutsRepository.loadAllSearchableShortcuts(apps.value)
            }
        }
        resumePendingUpdateInstall()
        nowPlayingController.onPermissionMaybeChanged()
    }

    private fun syncNowPlaying(enabled: Boolean = settings.value.nowPlayingEnabled) {
        if (appInForeground && enabled) {
            nowPlayingController.start()
        } else {
            nowPlayingController.stop()
        }
    }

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

    fun refreshInstalledBrowsers() {
        browsersJob?.cancel()
        browsersJob = viewModelScope.launch {
            _installedBrowsers.value = appRepository.discoverInstalledBrowsers()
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

    // --- Opt-in app usage time reminders (5 / 15 / 30 / 60 min) ---------------------------

    fun setUsageRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setUsageRemindersEnabled(enabled) }
    }

    fun toggleUsageReminderForPackage(packageName: String) {
        if (packageName.isBlank() || packageName == appContext.packageName) return
        viewModelScope.launch { settingsRepository.toggleUsageReminderPackage(packageName) }
    }

    fun setUsageReminderPackages(packages: Set<String>) {
        viewModelScope.launch {
            settingsRepository.setUsageReminderPackages(packages - appContext.packageName)
        }
    }

    fun isUsageReminderEnabledFor(app: AppEntry): Boolean =
        app.packageName.isNotBlank() &&
            app.packageName != appContext.packageName &&
            app.packageName in settings.value.usageReminderPackages

    // --- New feature settings & actions (v1.2.0) -------------------------------------------

    fun setSearchAppShortcutsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSearchAppShortcutsEnabled(enabled) }
    }

    fun setSearchBangsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSearchBangsEnabled(enabled) }
    }

    fun setSearchCalendarEventsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSearchCalendarEventsEnabled(enabled)
            refreshCalendarOnResume()
        }
    }

    fun setCurrencyConversionEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setCurrencyConversionEnabled(enabled) }
    }

    fun refreshCurrencyRatesNow() {
        viewModelScope.launch { currencyRatesRepository.refreshIfStale(force = true) }
    }

    fun setDirectPhoneAndTimerEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDirectPhoneAndTimerEnabled(enabled) }
    }

    fun setQuickNotesEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setQuickNotesEnabled(enabled) }
    }

    fun setQuickNotesCardInPanel(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setQuickNotesCardInPanel(enabled) }
    }

    fun addQuickNote(text: String) {
        viewModelScope.launch { quickNotesRepository.add(text) }
    }

    fun removeQuickNote(noteId: String) {
        viewModelScope.launch { quickNotesRepository.remove(noteId) }
    }

    fun saveCustomSearchBang(
        prefix: String,
        name: String,
        urlTemplate: String,
        existingId: String? = null,
    ) {
        viewModelScope.launch {
            customSearchBangsRepository.upsert(prefix, name, urlTemplate, existingId)
        }
    }

    fun removeCustomSearchBang(id: String) {
        viewModelScope.launch { customSearchBangsRepository.remove(id) }
    }

    fun setNotificationBadgesEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotificationBadgesEnabled(enabled)
            if (enabled) NotificationBadgesStore.requestRefresh(appContext)
        }
    }

    fun setNotificationBadgeStyle(style: NotificationBadgeStyle) {
        viewModelScope.launch { settingsRepository.setNotificationBadgeStyle(style) }
    }

    fun dismissNotification(key: String) {
        NotificationBadgesStore.dismiss(key)
    }

    fun openActiveNotification(notif: ActiveAppNotification) {
        val sent = runCatching {
            notif.contentIntent?.send()
            notif.contentIntent != null
        }.getOrDefault(false)
        if (!sent) {
            launchPackage(notif.packageName)
        }
    }

    fun setMindfulDelayEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setMindfulDelayEnabled(enabled) }
    }

    fun setMindfulDelaySeconds(seconds: Int) {
        viewModelScope.launch { settingsRepository.setMindfulDelaySeconds(seconds) }
    }

    fun toggleMindfulDelayForPackage(packageName: String) {
        if (packageName.isBlank() || packageName == appContext.packageName) return
        viewModelScope.launch { settingsRepository.toggleMindfulDelayPackage(packageName) }
    }

    fun setMindfulDelayPackages(packages: Set<String>) {
        viewModelScope.launch {
            settingsRepository.setMindfulDelayPackages(packages - appContext.packageName)
        }
    }

    fun isMindfulDelayActiveFor(app: AppEntry): Boolean =
        app.packageName.isNotBlank() &&
            app.packageName != appContext.packageName &&
            app.packageName in settings.value.mindfulDelayPackages

    fun setIconShape(shape: IconShapeOption) {
        viewModelScope.launch { settingsRepository.setIconShape(shape) }
    }

    fun setTextOnlyMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setTextOnlyMode(enabled) }
    }

    fun setFrostedGlassEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setFrostedGlassEnabled(enabled) }
    }

    fun setShowAppStatusBadgesEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowAppStatusBadgesEnabled(enabled) }
    }

    fun setFavoriteIconSwipeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setFavoriteIconSwipeEnabled(enabled) }
    }

    fun setFavoriteSwipeAction(favoriteItemId: String, targetComponentKey: String?) {
        viewModelScope.launch {
            settingsRepository.setFavoriteSwipeAction(favoriteItemId, targetComponentKey)
        }
    }

    fun setSwipeLeftAction(action: HomeSwipeAction) {
        viewModelScope.launch { settingsRepository.setSwipeLeftAction(action) }
    }

    fun setSwipeLeftAppPackage(packageName: String?) {
        viewModelScope.launch { settingsRepository.setSwipeLeftAppPackage(packageName) }
    }

    fun setSwipeRightAction(action: HomeSwipeAction) {
        viewModelScope.launch { settingsRepository.setSwipeRightAction(action) }
    }

    fun setSwipeRightAppPackage(packageName: String?) {
        viewModelScope.launch { settingsRepository.setSwipeRightAppPackage(packageName) }
    }

    fun setAToZCategoryBarEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAToZCategoryBarEnabled(enabled) }
    }

    fun setAdaptiveLayoutEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAdaptiveLayoutEnabled(enabled) }
    }

    fun setLockHomeRotation(locked: Boolean) {
        viewModelScope.launch { settingsRepository.setLockHomeRotation(locked) }
    }

    fun setAppCustomLabel(componentKey: String, customLabel: String?) {
        updateCustomization { config ->
            AppCustomizationOps.setCustomLabel(config, componentKey, customLabel)
        }
    }

    fun setAppCustomIcon(componentKey: String, packPackage: String?, drawableName: String?) {
        updateCustomization { config ->
            AppCustomizationOps.setCustomIcon(config, componentKey, packPackage, drawableName)
        }
    }

    fun setAppCustomIconFromApp(componentKey: String, sourceApp: AppEntry) {
        val spec = "app:${sourceApp.componentName.flattenToString()}"
        updateCustomization { config ->
            AppCustomizationOps.setCustomIconSpec(config, componentKey, spec)
        }
    }

    suspend fun listIconPackDrawables(packPackage: String): List<String> =
        appRepository.listIconPackDrawables(packPackage)

    suspend fun loadIconPackDrawable(packPackage: String, drawableName: String) =
        appRepository.loadIconPackDrawable(packPackage, drawableName)

    fun dialPhoneNumber(rawNumber: String) {
        val uri = ContactPhoneUtils.telUri(rawNumber) ?: return
        startExternalActivity(Intent(Intent.ACTION_DIAL, Uri.parse(uri)))
    }

    fun smsPhoneNumber(rawNumber: String) {
        val uri = ContactPhoneUtils.smsUri(rawNumber) ?: return
        startExternalActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(uri)))
    }

    fun openWhatsAppNumber(rawNumber: String) {
        val url = ContactPhoneUtils.whatsappUrl(rawNumber) ?: return
        val packageName = WHATSAPP_PACKAGES.firstOrNull { isPackageInstalled(it) }
        if (packageName != null) {
            val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(packageName)
            if (startExternalActivity(appIntent)) {
                usageReminderMonitor.onAppLaunchedFromLauncher(packageName)
                return
            }
        }
        startExternalActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    fun setSystemTimer(durationSeconds: Int, label: String?): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, durationSeconds)
            if (!label.isNullOrBlank()) putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startExternalActivity(intent)
    }

    fun setSystemAlarm(hour: Int, minute: Int, label: String?): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            if (!label.isNullOrBlank()) putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startExternalActivity(intent)
    }

    fun launchComponentKey(componentKey: String): Boolean {
        val entry = apps.value.firstOrNull { it.id == componentKey } ?: return false
        launchApp(entry)
        return true
    }

    fun launchCamera(): Boolean {
        val intents = listOf(
            Intent("android.media.action.STILL_IMAGE_CAMERA"),
            Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE),
        )
        for (intent in intents) {
            if (startExternalActivity(intent)) return true
        }
        return false
    }

    fun launchCalculatorApp(): Boolean {
        val selector = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
        return startExternalActivity(selector)
    }

    fun launchPackageFromSwipe(packageName: String?): Boolean {
        val pkg = packageName?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        return launchPackage(pkg)
    }

    // --- Custom Web Shortcuts & Browser Pinned Shortcuts -----------------------------------

    /**
     * Creates or updates a custom browser URL shortcut. Returns false if [rawUrl] is not a valid
     * HTTP/HTTPS web address.
     */
    fun saveWebShortcut(
        existingId: String?,
        rawLabel: String,
        rawUrl: String,
        browserPackage: String?,
        pinToFavorites: Boolean,
    ): Boolean {
        val cleanUrl = WebShortcutUrlUtils.normalizeUrl(rawUrl) ?: return false
        val id = existingId?.trim()?.takeIf { it.isNotEmpty() } ?: UUID.randomUUID().toString()
        val label = WebShortcutUrlUtils.suggestLabel(rawLabel, cleanUrl)
        val cleanBrowser = browserPackage?.trim()?.takeIf { it.isNotEmpty() }
        val componentKey = WebShortcutUrlUtils.webComponentKey(id)
        val existing = webShortcutsData.value.webShortcuts.firstOrNull { it.id == id }
        val shortcut = CustomWebShortcut(
            id = id,
            label = label,
            url = cleanUrl,
            browserPackage = cleanBrowser,
            createdAtEpochMs = existing?.createdAtEpochMs?.takeIf { it > 0L }
                ?: System.currentTimeMillis(),
        )
        viewModelScope.launch {
            webShortcutsRepository.upsertWebShortcut(shortcut)
            if (pinToFavorites) {
                favoritesRepository.update { config ->
                    FavoritesOps.pinApp(
                        config,
                        FavoriteApp(
                            componentKey = componentKey,
                            packageName = cleanBrowser.orEmpty(),
                            className = cleanUrl,
                        ),
                    )
                }
            }
        }
        return true
    }

    fun findCustomWebShortcut(app: AppEntry): CustomWebShortcut? {
        val shortcutId = WebShortcutUrlUtils.parseWebShortcutId(app.id) ?: return null
        return webShortcutsData.value.webShortcuts.firstOrNull { it.id == shortcutId }
    }

    fun deleteWebShortcut(app: AppEntry) {
        val shortcutId = WebShortcutUrlUtils.parseWebShortcutId(app.id) ?: return
        viewModelScope.launch {
            webShortcutsRepository.removeWebShortcut(shortcutId)
            favoritesRepository.update { config -> removeComponentEverywhere(config, app.id) }
            customizationRepository.update { custom ->
                AppCustomizationOps.unhideApp(
                    AppCustomizationOps.setAliases(custom, app.id, emptyList()),
                    app.id,
                )
            }
        }
    }

    /** Removes an OS-pinned shortcut (e.g. Chrome/Firefox "Add to Home screen" shortcut). */
    fun removePinnedShortcut(app: AppEntry) {
        val shortcutId = app.pinnedShortcutId ?: return
        val user = app.userHandle ?: Process.myUserHandle()
        viewModelScope.launch {
            shortcutsRepository.unpinShortcut(app.packageName, shortcutId, user)
            webShortcutsRepository.removePinnedShortcutRecord(
                packageName = app.packageName,
                shortcutId = shortcutId,
                userSerialNumber = app.userSerialNumber,
            )
            favoritesRepository.update { config -> removeComponentEverywhere(config, app.id) }
            appRepository.refresh()
        }
    }

    /** Pins a native static/dynamic App Shortcut directly onto Typeway's Favorites & Search. */
    fun pinNativeShortcutToFavorites(app: AppEntry, shortcut: AppShortcut) {
        val user = app.userHandle ?: Process.myUserHandle()
        val componentKey = WebShortcutUrlUtils.pinnedComponentKey(
            packageName = shortcut.packageName,
            shortcutId = shortcut.id,
            userSerialNumber = shortcut.userSerialNumber,
        )
        viewModelScope.launch {
            val pinned = shortcutsRepository.pinShortcut(shortcut.packageName, shortcut.id, user)
            if (!pinned) return@launch
            webShortcutsRepository.upsertPinnedShortcutRecord(
                PinnedShortcutRecord(
                    packageName = shortcut.packageName,
                    shortcutId = shortcut.id,
                    customLabel = null,
                    userSerialNumber = shortcut.userSerialNumber,
                    pinnedAtEpochMs = System.currentTimeMillis(),
                ),
            )
            favoritesRepository.update { config ->
                FavoritesOps.pinApp(
                    config,
                    FavoriteApp(
                        componentKey = componentKey,
                        packageName = shortcut.packageName,
                        className = shortcut.id,
                        userSerialNumber = shortcut.userSerialNumber,
                    ),
                )
            }
            appRepository.refresh()
        }
    }

    private fun removeComponentEverywhere(
        config: FavoritesConfig,
        componentKey: String,
    ): FavoritesConfig {
        var next = FavoritesOps.removeApp(config, componentKey)
        for (folder in FavoritesOps.folders(next)) {
            if (componentKey in folder.appKeys) {
                next = FavoritesOps.removeAppFromFolder(next, folder.id, componentKey)
            }
        }
        return next
    }

    // --- Launching apps, shortcuts & system targets ----------------------------------------

    fun launchApp(app: AppEntry) {
        val querySnapshot = _query.value
        if (settings.value.clearSearchOnAppLaunch) {
            _query.value = ""
        }
        _hiddenAppsUnlocked.value = false
        _isLaunching.value = true

        val (launched, launchedPackage) = when (app.kind) {
            AppEntryKind.APP -> appRepository.launch(app) to app.packageName
            AppEntryKind.PINNED_SHORTCUT -> {
                val shortcutId = app.pinnedShortcutId
                val ok = if (shortcutId != null) {
                    shortcutsRepository.launchShortcutById(
                        packageName = app.packageName,
                        shortcutId = shortcutId,
                        userHandle = app.userHandle ?: Process.myUserHandle(),
                    )
                } else {
                    false
                }
                ok to app.packageName
            }

            AppEntryKind.WEB_SHORTCUT -> launchWebShortcut(app)
        }

        if (!launched) {
            _isLaunching.value = false
            return
        }
        if (launchedPackage.isNotBlank()) {
            usageReminderMonitor.onAppLaunchedFromLauncher(launchedPackage)
        }
        recordLaunch(app.id, querySnapshot)
        viewModelScope.launch {
            delay(LAUNCH_GUARD_MS)
            _isLaunching.value = false
        }
    }

    private fun launchWebShortcut(app: AppEntry): Pair<Boolean, String> {
        val url = app.webUrl ?: WebShortcutUrlUtils.normalizeUrl(app.activityName) ?: return false to ""
        val uri = Uri.parse(url)
        val preferredBrowser = app.packageName.takeIf { it.isNotBlank() }
        if (preferredBrowser != null) {
            val explicit = Intent(Intent.ACTION_VIEW, uri)
                .addCategory(Intent.CATEGORY_BROWSABLE)
                .setPackage(preferredBrowser)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { appContext.startActivity(explicit) }.isSuccess) {
                return true to preferredBrowser
            }
        }
        val fallback = Intent(Intent.ACTION_VIEW, uri)
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val resolvedPkg = runCatching {
            appContext.packageManager.resolveActivity(fallback, 0)?.activityInfo?.packageName
        }.getOrNull().orEmpty()
        val ok = runCatching { appContext.startActivity(fallback) }.isSuccess
        return ok to resolvedPkg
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
        val resolvedPkg = runCatching {
            appContext.packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName
        }.getOrNull().orEmpty()
        if (runCatching { appContext.startActivity(intent) }.isSuccess && resolvedPkg.isNotBlank()) {
            usageReminderMonitor.onAppLaunchedFromLauncher(resolvedPkg)
        }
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
        if (app.kind != AppEntryKind.APP || !shortcutsRepository.canQueryShortcuts()) {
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
        usageReminderMonitor.onAppLaunchedFromLauncher(shortcut.packageName)
        recordLaunch(app.id, querySnapshot)
        viewModelScope.launch {
            delay(LAUNCH_GUARD_MS)
            _isLaunching.value = false
        }
    }

    fun openAppDetails(activityContext: Context, app: AppEntry) {
        appRepository.openAppDetails(activityContext, app)
    }

    fun openAppInfo(packageName: String) {
        if (packageName.isBlank()) return
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }

    /** True only for removable (non-system, non-Typeway) app packages on [app]'s exact profile. */
    fun canUninstallApp(app: AppEntry): Boolean = appRepository.canUninstall(app)

    /** Launches the system uninstaller dialog for [app] on its exact user profile. */
    fun uninstallApp(activityContext: Context, app: AppEntry) {
        appRepository.requestUninstall(activityContext, app)
    }

    fun canUninstallPackage(packageName: String): Boolean {
        if (packageName.isBlank() || packageName == appContext.packageName) return false
        val info = runCatching { appContext.packageManager.getApplicationInfo(packageName, 0) }.getOrNull()
            ?: return false
        return (info.flags and ApplicationInfo.FLAG_SYSTEM) == 0
    }

    fun uninstallPackage(packageName: String) {
        val matching = apps.value.firstOrNull {
            it.kind == AppEntryKind.APP && it.packageName == packageName
        }
        if (matching != null) {
            appRepository.requestUninstall(appContext, matching)
            return
        }
        if (!canUninstallPackage(packageName)) return
        val intent = Intent(
            Intent.ACTION_DELETE,
            Uri.fromParts("package", packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }

    fun openWeatherApp() {
        val saved = settings.value.weatherAppPackage
        val savedApp = saved?.let { packageName ->
            apps.value.firstOrNull { it.kind == AppEntryKind.APP && it.packageName == packageName }
        }
        val targetApp = savedApp ?: MiWeatherDetector.find(apps.value.filter { it.kind == AppEntryKind.APP })
        if (targetApp != null) {
            if (appRepository.launch(targetApp)) {
                usageReminderMonitor.onAppLaunchedFromLauncher(targetApp.packageName)
            }
        } else if (saved != null) {
            launchPackage(saved)
        }
    }

    fun openClockApp() {
        val chosen = settings.value.clockAppPackage
        if (chosen != null && launchPackage(chosen)) return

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
        val entry = apps.value.firstOrNull { it.kind == AppEntryKind.APP && it.packageName == packageName }
        if (entry != null && appRepository.launch(entry)) {
            usageReminderMonitor.onAppLaunchedFromLauncher(packageName)
            return true
        }

        val intent = appContext.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false
        val ok = runCatching { appContext.startActivity(intent) }.isSuccess
        if (ok) usageReminderMonitor.onAppLaunchedFromLauncher(packageName)
        return ok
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
        className = when (kind) {
            AppEntryKind.APP -> activityName
            AppEntryKind.PINNED_SHORTCUT -> pinnedShortcutId ?: activityName
            AppEntryKind.WEB_SHORTCUT -> webUrl ?: activityName
        },
        userSerialNumber = userSerialNumber,
    )

    private fun aliasesForSearch(app: AppEntry, custom: AppCustomization): List<String> {
        val customAliases = custom.aliases[app.id].orEmpty()
        val originalLabelExtra = if (app.originalLabel.isNotBlank() && app.originalLabel != app.label) {
            listOf(app.originalLabel)
        } else {
            emptyList()
        }
        val extra = when {
            app.kind == AppEntryKind.WEB_SHORTCUT -> {
                val host = app.webUrl?.let(WebShortcutUrlUtils::extractDisplayHost).orEmpty()
                listOfNotNull(host.takeIf { it.isNotEmpty() })
            }

            app.packageName == appContext.packageName &&
                app.activityName == SettingsActivity::class.java.name -> SETTINGS_SEARCH_ALIASES

            else -> emptyList()
        }
        val combined = customAliases + originalLabelExtra + extra
        return if (combined.isEmpty()) emptyList() else combined.distinct()
    }

    // --- Calendar (strictly opt-in) --------------------------------------------------------

    private suspend fun refreshCalendarEventsFor(trigger: CalendarTrigger) {
        val granted = calendarRepository.hasPermission()
        _calendarPermissionGranted.value = granted
        _calendarEvents.value = if (trigger.enabled && granted) {
            calendarRepository.loadUpcomingEvents(trigger.selectedIds)
        } else {
            emptyList()
        }
        _searchableCalendarEvents.value = if (trigger.searchEnabled && granted) {
            calendarRepository.loadSearchableEvents(trigger.selectedIds)
        } else {
            emptyList()
        }
    }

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
            if (granted && (current.calendarEnabled || current.searchCalendarEventsEnabled)) {
                if (_availableCalendars.value.isEmpty() || !current.calendarSelectionInitialized) {
                    loadCalendarsAndInitializeIfNeeded()
                }
                val latest = settingsRepository.settings.first()
                _calendarEvents.value = if (latest.calendarEnabled) {
                    calendarRepository.loadUpcomingEvents(latest.selectedCalendarIds)
                } else {
                    emptyList()
                }
                _searchableCalendarEvents.value = if (latest.searchCalendarEventsEnabled) {
                    calendarRepository.loadSearchableEvents(latest.selectedCalendarIds)
                } else {
                    emptyList()
                }
            } else {
                if (!granted && current.calendarEnabled) {
                    settingsRepository.setCalendarEnabled(false)
                }
                _calendarEvents.value = emptyList()
                _searchableCalendarEvents.value = emptyList()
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

    fun downloadAndInstallUpdate() {
        if (!BuildConfig.ENABLE_IN_APP_UPDATER) return
        val available = _updateState.value as? UpdateState.UpdateAvailable ?: return
        val apkName = available.apkName
        val apkUrl = available.apkDownloadUrl
        if (apkName.isNullOrBlank() || apkUrl.isNullOrBlank()) {
            _updateInstallState.value = UpdateInstallState.NoApkAsset
            return
        }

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
        if (startExternalActivity(appIntent)) {
            usageReminderMonitor.onAppLaunchedFromLauncher(packageName)
        } else {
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
                        webShortcuts = webShortcutsRepository.shortcutsData.first().webShortcuts,
                        customBangs = customSearchBangsRepository.customBangs.first(),
                        quickNotes = quickNotesRepository.notes.first(),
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
                            webShortcutsRepository.replaceWebShortcuts(backup.webShortcuts)
                            customSearchBangsRepository.replaceAll(backup.customBangs)
                            quickNotesRepository.replaceAll(backup.quickNotes)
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

    private suspend fun maybeAutoLaunch(snapshot: AutoLaunchSnapshot) {
        val rawQuery = snapshot.query
        if (rawQuery.isBlank()) {
            lastAutoLaunchedQuery = null
            return
        }
        if (!snapshot.enabled) return
        if (HiddenAppsAccess.matchesSecretPhrase(rawQuery, snapshot.secretPhrase)) return
        if (rawQuery == lastAutoLaunchedQuery) return
        if (snapshot.results.size != 1) return

        val app = snapshot.results.first()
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
        browsersJob?.cancel()
        nowPlayingController.stop()
        systemActionsController.close()
        contactsProvider.clearCache()
        filesProvider.clearCache()
        widgetHost.stopListeningSafely()
        appRepository.close()
        super.onCleared()
    }

    private data class PreparedCatalogIndex(
        val byId: Map<String, AppEntry>,
        val preparedVisible: List<PreparedSearchCandidate>,
        val hiddenAppsSorted: List<AppEntry>,
    )

    private data class AutoLaunchSnapshot(
        val query: String,
        val results: List<AppEntry>,
        val enabled: Boolean,
        val secretPhrase: String,
    )

    private data class CalendarTrigger(
        val enabled: Boolean,
        val searchEnabled: Boolean,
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
        const val FALLBACK_VERSION_NAME = BuildConfig.VERSION_NAME
        const val CONTACT_RESULT_LIMIT = 4
        const val FILE_RESULT_LIMIT = 5
        const val TOP_STRIP_LIMIT = 8
        val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")
        val SETTINGS_SEARCH_ALIASES = listOf("settings", "ustawienia", "typeway settings", "ustawienia typeway")
    }
}
