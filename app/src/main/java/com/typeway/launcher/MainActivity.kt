package com.typeway.launcher

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.ui.settings.FavoritesManagerRoute
import com.typeway.launcher.ui.settings.HiddenAppsManagerRoute
import com.typeway.launcher.ui.HomeRoute
import com.typeway.launcher.ui.SettingsRoute
import com.typeway.launcher.data.HomeTextColor
import com.typeway.launcher.ui.components.LocalFrostedGlassEnabled
import com.typeway.launcher.ui.components.LocalHapticsEnabled
import com.typeway.launcher.ui.components.LocalIconShapeOption
import com.typeway.launcher.ui.components.LocalNotificationBadgeStyle
import com.typeway.launcher.ui.components.LocalShowAppStatusBadges
import com.typeway.launcher.ui.components.LocalTextOnlyMode
import com.typeway.launcher.ui.components.LocalThemedIconsEnabled
import com.typeway.launcher.ui.onboarding.OnboardingScreen
import com.typeway.launcher.ui.settings.WidgetPickerDialog
import com.typeway.launcher.ui.system.BackInterceptLayout
import com.typeway.launcher.ui.theme.LocalAmoledBlack
import com.typeway.launcher.ui.theme.LocalAppDarkTheme
import com.typeway.launcher.ui.theme.TypewayTheme
import com.typeway.launcher.ui.theme.resolveIsDarkTheme
import com.typeway.launcher.widget.WidgetCatalog

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    // Widget binding flow state (survives configuration changes via onSaveInstanceState).
    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingWidgetProvider: AppWidgetProviderInfo? = null

    // Compose-visible root overlay state for the full-screen Widget Picker.
    private var showWidgetPicker by mutableStateOf(false)
    private var widgetPickerFilter by mutableStateOf<String?>(null)

    // Mirror of Home's A–Z drawer visibility (keeps pre-IME Back interception out of the way
    // and drives live wallpaper blur when Frosted Glass is enabled).
    private var isAllAppsOpen by mutableStateOf(false)

    private val bindPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val id = pendingWidgetId
        val provider = pendingWidgetProvider
        if (result.resultCode == Activity.RESULT_OK &&
            id != AppWidgetManager.INVALID_APPWIDGET_ID &&
            provider != null
        ) {
            continueWidgetSetup(id, provider)
        } else {
            cleanupPendingWidget()
        }
    }

    private val configureFallbackLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            finalizePendingWidget()
        } else {
            cleanupPendingWidget()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        restorePendingWidget(savedInstanceState)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Wraps Compose so Back can be intercepted before the IME on API 26–32
        // while keyboard lock mode is active. No-op otherwise.
        val root = BackInterceptLayout(this).apply {
            canInterceptPreImeBack = {
                viewModel.screen.value == LauncherScreen.Home &&
                    !viewModel.settings.value.allowHidingKeyboard &&
                    !isAllAppsOpen
            }
            onPreImeBack = {
                viewModel.clearQuery()
                showSoftKeyboard()
            }
        }

        val composeView = ComposeView(this).apply {
            setContent {
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
                val screen by viewModel.screen.collectAsStateWithLifecycle()
                val onboardingGate by viewModel.onboardingGate.collectAsStateWithLifecycle()
                val widgetProviders by viewModel.widgetProviders.collectAsStateWithLifecycle()
                val widgetProvidersLoading by viewModel.widgetProvidersLoading.collectAsStateWithLifecycle()
                val homeResetTick by viewModel.homeResetTick.collectAsStateWithLifecycle()
                val query by viewModel.query.collectAsStateWithLifecycle()
                val systemDark = isSystemInDarkTheme()
                val darkTheme = resolveIsDarkTheme(settings.appThemeMode, systemDark)
                val themedIconsActive = settings.themedIconsEnabled &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

                val openWidgetPicker: (String?) -> Unit = { filter ->
                    widgetPickerFilter = filter
                    showWidgetPicker = true
                }

                // Home floats over the wallpaper (transparent window + white overlay text), so use
                // light system-bar icons there; onboarding and opaque settings follow the app theme.
                val opaqueScreen = onboardingGate != false || screen != LauncherScreen.Home
                val lockPortraitNow = settings.lockHomeRotation &&
                    onboardingGate == false &&
                    screen == LauncherScreen.Home
                val applyWallpaperBlur = settings.frostedGlassEnabled &&
                    !opaqueScreen &&
                    (query.isNotBlank() || isAllAppsOpen)
                SideEffect {
                    if (settingsLoaded) {
                        // Use SCREEN_ORIENTATION_USER when unlocked so Home can actually rotate
                        // into landscape on phones when Android Auto-Rotate is enabled, and lock
                        // strictly to PORTRAIT on Home only when lockHomeRotation is enabled.
                        val targetOrientation = if (lockPortraitNow) {
                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_USER
                        }
                        if (this@MainActivity.requestedOrientation != targetOrientation) {
                            this@MainActivity.requestedOrientation = targetOrientation
                        }
                    }
                    val activityWindow = this@MainActivity.window
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val blurRadiusPx = if (applyWallpaperBlur) 42 else if (settings.frostedGlassEnabled && !opaqueScreen) 14 else 0
                        runCatching {
                            if (blurRadiusPx > 0) {
                                activityWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                                val attrs = activityWindow.attributes
                                if (attrs.blurBehindRadius != blurRadiusPx) {
                                    attrs.blurBehindRadius = blurRadiusPx
                                    activityWindow.attributes = attrs
                                }
                            } else {
                                activityWindow.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                                val attrs = activityWindow.attributes
                                if (attrs.blurBehindRadius != 0) {
                                    attrs.blurBehindRadius = 0
                                    activityWindow.attributes = attrs
                                }
                            }
                        }
                    }
                    val controller = WindowCompat.getInsetsController(activityWindow, activityWindow.decorView)
                    val useDarkIcons = if (opaqueScreen) {
                        !darkTheme
                    } else {
                        settings.homeTextColor == HomeTextColor.DARK
                    }
                    controller.isAppearanceLightStatusBars = useDarkIcons
                    controller.isAppearanceLightNavigationBars = useDarkIcons
                }

                TypewayTheme(
                    darkTheme = darkTheme,
                    palette = settings.colorPalette,
                    amoledBlack = settings.amoledBlack,
                ) {
                    CompositionLocalProvider(
                        LocalThemedIconsEnabled provides themedIconsActive,
                        LocalHapticsEnabled provides settings.hapticsEnabled,
                        LocalAppDarkTheme provides darkTheme,
                        LocalAmoledBlack provides (darkTheme && settings.amoledBlack),
                        LocalIconShapeOption provides settings.iconShape,
                        LocalTextOnlyMode provides settings.textOnlyMode,
                        LocalFrostedGlassEnabled provides settings.frostedGlassEnabled,
                        LocalShowAppStatusBadges provides settings.showAppStatusBadgesEnabled,
                        LocalNotificationBadgeStyle provides settings.notificationBadgeStyle,
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = if (opaqueScreen) {
                                MaterialTheme.colorScheme.background
                            } else {
                                Color.Transparent
                            },
                        ) {
                            when (onboardingGate) {
                                null -> Unit
                                true -> OnboardingScreen(viewModel = viewModel)
                                false -> when (screen) {
                                    LauncherScreen.Home -> HomeRoute(
                                        viewModel = viewModel,
                                        settings = settings,
                                        rootOverlayOpen = showWidgetPicker,
                                        homeResetTick = homeResetTick,
                                        onAddWidget = openWidgetPicker,
                                        onShowIme = { showSoftKeyboard() },
                                        onAllAppsOpenChanged = { isAllAppsOpen = it },
                                    )

                                    LauncherScreen.Settings -> SettingsRoute(
                                        viewModel = viewModel,
                                        settings = settings,
                                        onAddWidget = openWidgetPicker,
                                    )

                                    LauncherScreen.FavoritesManager -> FavoritesManagerRoute(
                                        viewModel = viewModel,
                                    )

                                    LauncherScreen.HiddenAppsManager -> HiddenAppsManagerRoute(
                                        viewModel = viewModel,
                                    )
                                }
                            }
                        }
                    }
                }

                if (showWidgetPicker) {
                    WidgetPickerDialog(
                        entries = widgetProviders,
                        loading = widgetProvidersLoading,
                        initialFilter = widgetPickerFilter,
                        onDismiss = {
                            showWidgetPicker = false
                            widgetPickerFilter = null
                        },
                        onRefresh = viewModel::refreshWidgetProviders,
                        onProviderSelected = { entry ->
                            showWidgetPicker = false
                            widgetPickerFilter = null
                            beginWidgetBinding(entry.provider)
                        },
                    )
                }
            }
        }

        root.addView(
            composeView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        setContentView(root)
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppStart()
    }

    override fun onStop() {
        viewModel.onAppStop()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // The system Home action (ACTION_MAIN + CATEGORY_HOME) is delivered here while Typeway is
        // the singleTask Home activity. Every Home press emits a fresh reset tick so HomeScreen can
        // clear search/overlays and open the keyboard (or run the configured Home-button action).
        showWidgetPicker = false
        widgetPickerFilter = null
        viewModel.handleHomeIntent()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(KEY_PENDING_WIDGET_ID, pendingWidgetId)
        outState.putParcelable(KEY_PENDING_WIDGET_PROVIDER, pendingWidgetProvider)
        super.onSaveInstanceState(outState)
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CONFIGURE_WIDGET) {
            if (resultCode == Activity.RESULT_OK) {
                finalizePendingWidget()
            } else {
                cleanupPendingWidget()
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            cleanupPendingWidget()
        }
        super.onDestroy()
    }

    // --- Widget binding flow ---------------------------------------------------------------

    private fun beginWidgetBinding(provider: AppWidgetProviderInfo) {
        // Defensive cleanup in case an earlier flow was abandoned without a result.
        cleanupPendingWidget()

        val host = viewModel.widgetHost
        val appWidgetId = host.allocateAppWidgetIdSafely() ?: return
        pendingWidgetId = appWidgetId
        pendingWidgetProvider = provider

        val manager = AppWidgetManager.getInstance(this)
        val allowed = runCatching {
            manager.bindAppWidgetIdIfAllowed(appWidgetId, provider.provider)
        }.getOrDefault(false)

        if (allowed) {
            continueWidgetSetup(appWidgetId, provider)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
            }
            runCatching { bindPermissionLauncher.launch(bindIntent) }
                .onFailure { cleanupPendingWidget() }
        }
    }

    private fun continueWidgetSetup(appWidgetId: Int, provider: AppWidgetProviderInfo) {
        if (provider.configure != null) {
            val launchedViaHost = runCatching {
                viewModel.widgetHost.startAppWidgetConfigureActivityForResult(
                    this,
                    appWidgetId,
                    REQUEST_CONFIGURE_WIDGET,
                    0,
                    null,
                )
            }.isSuccess

            if (!launchedViaHost) {
                // Explicit ACTION_APPWIDGET_CONFIGURE fallback on OEMs that reject the host helper.
                val configureIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = provider.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                runCatching { configureFallbackLauncher.launch(configureIntent) }
                    .onFailure { cleanupPendingWidget() }
            }
        } else {
            finalizePendingWidget()
        }
    }

    private fun finalizePendingWidget() {
        val id = pendingWidgetId
        val provider = pendingWidgetProvider
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingWidgetProvider = null
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val defaultHeightDp = provider?.let {
            runCatching { WidgetCatalog.smartDefaultHeightDp(it) }.getOrNull()
        }
        viewModel.addWidgetSlot(id, heightDp = defaultHeightDp)
    }

    private fun cleanupPendingWidget() {
        val id = pendingWidgetId
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingWidgetProvider = null
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            viewModel.widgetHost.deleteAppWidgetIdSafely(id)
        }
    }

    private fun showSoftKeyboard() {
        WindowCompat.getInsetsController(window, window.decorView)
            .show(WindowInsetsCompat.Type.ime())
    }

    @Suppress("DEPRECATION")
    private fun restorePendingWidget(savedInstanceState: Bundle?) {
        if (savedInstanceState == null) return
        pendingWidgetId = savedInstanceState.getInt(
            KEY_PENDING_WIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        pendingWidgetProvider = savedInstanceState.getParcelable(KEY_PENDING_WIDGET_PROVIDER)
    }

    private companion object {
        const val REQUEST_CONFIGURE_WIDGET = 4101
        const val KEY_PENDING_WIDGET_ID = "typeway.pendingWidgetId"
        const val KEY_PENDING_WIDGET_PROVIDER = "typeway.pendingWidgetProvider"
    }
}
