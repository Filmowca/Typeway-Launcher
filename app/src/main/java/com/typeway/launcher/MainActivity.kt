package com.typeway.launcher

import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.typeway.launcher.ui.HomeRoute
import com.typeway.launcher.ui.SettingsRoute
import com.typeway.launcher.ui.system.BackInterceptLayout
import com.typeway.launcher.ui.theme.TypewayTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Wraps Compose so Back can be intercepted before the IME on API 26–32
        // while keyboard lock mode is active. No-op otherwise.
        val root = BackInterceptLayout(this).apply {
            canInterceptPreImeBack = {
                viewModel.screen.value == LauncherScreen.Home &&
                    !viewModel.settings.value.allowHidingKeyboard
            }
            onPreImeBack = {
                viewModel.clearQuery()
                showSoftKeyboard()
            }
        }

        val composeView = ComposeView(this).apply {
            setContent {
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val screen by viewModel.screen.collectAsStateWithLifecycle()

                TypewayTheme(darkTheme = isSystemInDarkTheme()) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        when (screen) {
                            LauncherScreen.Home -> HomeRoute(
                                viewModel = viewModel,
                                settings = settings,
                            )

                            LauncherScreen.Settings -> SettingsRoute(
                                viewModel = viewModel,
                                settings = settings,
                            )
                        }
                    }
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // The system Home action can be delivered here while Typeway is already the foreground
        // task (singleTask). Return to a clean, idle Home screen and make the keyboard ready.
        viewModel.handleHomeIntent()
        showSoftKeyboard()
    }

    private fun showSoftKeyboard() {
        WindowCompat.getInsetsController(window, window.decorView)
            .show(WindowInsetsCompat.Type.ime())
    }
}
