package com.typeway.launcher

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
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
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.ui.SettingsRoute
import com.typeway.launcher.ui.components.LocalFrostedGlassEnabled
import com.typeway.launcher.ui.components.LocalHapticsEnabled
import com.typeway.launcher.ui.components.LocalIconShapeOption
import com.typeway.launcher.ui.components.LocalNotificationBadgeStyle
import com.typeway.launcher.ui.components.LocalShowAppStatusBadges
import com.typeway.launcher.ui.components.LocalTextOnlyMode
import com.typeway.launcher.ui.components.LocalThemedIconsEnabled
import com.typeway.launcher.ui.onboarding.OnboardingScreen
import com.typeway.launcher.ui.settings.FavoritesManagerRoute
import com.typeway.launcher.ui.settings.HiddenAppsManagerRoute
import com.typeway.launcher.ui.settings.WidgetPickerDialog
import com.typeway.launcher.ui.theme.LocalAmoledBlack
import com.typeway.launcher.ui.theme.LocalAppDarkTheme
import com.typeway.launcher.ui.theme.TypewayTheme
import com.typeway.launcher.ui.theme.resolveIsDarkTheme
import com.typeway.launcher.widget.WidgetCatalog

/**
 * Standalone "Typeway Settings" launcher entry (ACTION_MAIN + CATEGORY_LAUNCHER) so settings can
 * be opened from any phone app drawer, the APK installer's Open button, or Typeway's own search /
 * A–Z drawer. MainActivity stays strictly the HOME activity.
 */
class SettingsActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingWidgetProvider: AppWidgetProviderInfo? = null
    private var showWidgetPicker by mutableStateOf(false)
    private var widgetPickerFilter by mutableStateOf<String?>(null)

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
        if (savedInstanceState == null) {
            viewModel.openSettings()
        }
        enableEdgeToEdge()

        val composeView = ComposeView(this).apply {
            setContent {
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val screen by viewModel.screen.collectAsStateWithLifecycle()
                val onboardingGate by viewModel.onboardingGate.collectAsStateWithLifecycle()
                val widgetProviders by viewModel.widgetProviders.collectAsStateWithLifecycle()
                val widgetProvidersLoading by viewModel.widgetProvidersLoading.collectAsStateWithLifecycle()
                val darkTheme = resolveIsDarkTheme(settings.appThemeMode, isSystemInDarkTheme())
                val themedIconsActive = settings.themedIconsEnabled &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

                val openWidgetPicker: (String?) -> Unit = { filter ->
                    widgetPickerFilter = filter
                    showWidgetPicker = true
                }

                SideEffect {
                    val controller = WindowCompat.getInsetsController(
                        this@SettingsActivity.window,
                        this@SettingsActivity.window.decorView,
                    )
                    val useDarkIcons = !darkTheme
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
                            color = MaterialTheme.colorScheme.background,
                        ) {
                            when (onboardingGate) {
                                null -> Unit
                                true -> OnboardingScreen(viewModel = viewModel)
                                false -> when (screen) {
                                    LauncherScreen.FavoritesManager -> FavoritesManagerRoute(
                                        viewModel = viewModel,
                                    )

                                    LauncherScreen.HiddenAppsManager -> HiddenAppsManagerRoute(
                                        viewModel = viewModel,
                                    )

                                    else -> SettingsRoute(
                                        viewModel = viewModel,
                                        settings = settings,
                                        onAddWidget = openWidgetPicker,
                                        onBack = { finish() },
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

        setContentView(
            FrameLayout(this).apply {
                addView(
                    composeView,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    ),
                )
            },
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        showWidgetPicker = false
        widgetPickerFilter = null
        viewModel.openSettings()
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

    // --- Widget binding flow (same flow as MainActivity so "Add widget" works from Settings) ----

    private fun beginWidgetBinding(provider: AppWidgetProviderInfo) {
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
        const val REQUEST_CONFIGURE_WIDGET = 4201
        const val KEY_PENDING_WIDGET_ID = "typeway.settings.pendingWidgetId"
        const val KEY_PENDING_WIDGET_PROVIDER = "typeway.settings.pendingWidgetProvider"
    }
}
