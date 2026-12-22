package com.typeway.launcher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.typeway.launcher.data.AppEntry
import com.typeway.launcher.data.AppRepository
import com.typeway.launcher.data.SettingsRepository
import com.typeway.launcher.data.UserSettings
import com.typeway.launcher.search.AppSearchMatcher
import com.typeway.launcher.search.SearchCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LauncherScreen {
    Home,
    Settings,
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepository = AppRepository(application)
    private val settingsRepository = SettingsRepository(application)
    private val matcher = AppSearchMatcher()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _screen = MutableStateFlow(LauncherScreen.Home)
    val screen: StateFlow<LauncherScreen> = _screen.asStateFlow()

    private val _isLaunching = MutableStateFlow(false)
    val isLaunching: StateFlow<Boolean> = _isLaunching.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings(),
    )

    /** Top-to-bottom ranked results for the current query; #1 match is first. */
    val searchResults: StateFlow<List<AppEntry>> = combine(appRepository.apps, _query) { apps, rawQuery ->
        if (rawQuery.isBlank()) {
            emptyList()
        } else {
            val byId = apps.associateBy { it.id }
            val candidates = apps.map { SearchCandidate(id = it.id, label = it.label) }
            matcher.search(rawQuery, candidates).mapNotNull { result -> byId[result.candidate.id] }
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList(),
    )

    private var lastAutoLaunchedQuery: String? = null

    init {
        viewModelScope.launch {
            combine(
                appRepository.apps,
                _query,
                settings,
            ) { apps, rawQuery, userSettings ->
                AutoLaunchInput(apps = apps, query = rawQuery, settings = userSettings)
            }.collectLatest { input ->
                maybeAutoLaunch(input)
            }
        }
    }

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }

    fun clearQuery() {
        _query.value = ""
    }

    fun openSettings() {
        _query.value = ""
        _screen.value = LauncherScreen.Settings
    }

    fun closeSettings() {
        _screen.value = LauncherScreen.Home
    }

    /** Handles the system Home intent when Typeway is already the foreground launcher task. */
    fun handleHomeIntent() {
        _query.value = ""
        _screen.value = LauncherScreen.Home
    }

    /** Called when the launcher returns to the foreground. */
    fun onResume() {
        _isLaunching.value = false
    }

    fun setAllowHidingKeyboard(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAllowHidingKeyboard(enabled)
        }
    }

    fun setAutoLaunchSingleMatch(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoLaunchSingleMatch(enabled)
        }
    }

    /**
     * Launches [app] and resets the search state so returning to Typeway starts from a clean,
     * idle search bar. Launch failures are swallowed (never crash) and timers are reset.
     */
    fun launchApp(app: AppEntry) {
        _query.value = ""
        _isLaunching.value = true
        val launched = appRepository.launch(app)
        if (!launched) {
            _isLaunching.value = false
            return
        }
        // Guards the locked-keyboard IME listener while the target app takes focus.
        viewModelScope.launch {
            delay(LAUNCH_GUARD_MS)
            _isLaunching.value = false
        }
    }

    private suspend fun maybeAutoLaunch(input: AutoLaunchInput) {
        val rawQuery = input.query
        if (rawQuery.isBlank()) {
            lastAutoLaunchedQuery = null
            return
        }
        if (!input.settings.autoLaunchSingleMatch) return
        // Do not relaunch the same query if an unrelated flow emission (e.g. app refresh) occurs.
        if (rawQuery == lastAutoLaunchedQuery) return

        val candidates = input.apps.map { SearchCandidate(id = it.id, label = it.label) }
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
        appRepository.close()
        super.onCleared()
    }

    private data class AutoLaunchInput(
        val apps: List<AppEntry>,
        val query: String,
        val settings: UserSettings,
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val AUTO_LAUNCH_DEBOUNCE_MS = 320L
        const val LAUNCH_GUARD_MS = 1_200L
    }
}
