package com.typeway.launcher.ui.system

import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

/**
 * Registers a Back callback above the IME while [enabled] is true (Android 13+ / API 33+).
 *
 * The platform dispatches Back to the IME before an app's default-priority back callback while
 * the keyboard is visible. A callback registered with
 * [OnBackInvokedDispatcher.PRIORITY_OVERLAY] outranks the IME, which lets Typeway keep the
 * keyboard open in locked mode and handle Back itself. The callback is unregistered as soon as
 * [enabled] becomes false (or the composable leaves composition), so normal IME Back dismissal
 * works untouched when "Allow hiding keyboard" is ON.
 */
@Composable
fun OverlayBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val activity = LocalContext.current.findComponentActivity()
    val currentOnBack by rememberUpdatedState(onBack)

    DisposableEffect(activity, enabled) {
        if (!enabled || activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            onDispose { }
        } else {
            val callback = registerOverlayBackCallback(activity) { currentOnBack() }
            onDispose { unregisterOverlayBackCallback(activity, callback) }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun registerOverlayBackCallback(
    activity: ComponentActivity,
    onBack: () -> Unit,
): OnBackInvokedCallback {
    val callback = OnBackInvokedCallback { onBack() }
    activity.onBackInvokedDispatcher.registerOnBackInvokedCallback(
        OnBackInvokedDispatcher.PRIORITY_OVERLAY,
        callback,
    )
    return callback
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun unregisterOverlayBackCallback(
    activity: ComponentActivity,
    callback: OnBackInvokedCallback,
) {
    activity.onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback)
}

private fun Context.findComponentActivity(): ComponentActivity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    return current as? ComponentActivity
}
