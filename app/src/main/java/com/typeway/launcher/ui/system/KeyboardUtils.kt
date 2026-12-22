package com.typeway.launcher.ui.system

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Reliable software-keyboard dismissal for third-party IMEs (Samsung Keyboard, SwiftKey, Gboard).
 *
 * Hides through all three layers — Compose's keyboard controller, the WindowInsets controller and
 * the platform InputMethodManager — and clears focus so the IME cannot immediately bounce back.
 */
object KeyboardUtils {

    fun hideKeyboard(view: View, keyboardController: SoftwareKeyboardController?) {
        runCatching { keyboardController?.hide() }

        val activity = view.context.findActivity()
        if (activity != null) {
            val controller = WindowCompat.getInsetsController(activity.window, view)
            runCatching { controller.hide(WindowInsetsCompat.Type.ime()) }
        }

        view.clearFocus()
        val inputMethodManager =
            view.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                ?: activity?.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val windowToken = view.windowToken ?: activity?.window?.decorView?.windowToken
        runCatching { inputMethodManager?.hideSoftInputFromWindow(windowToken, 0) }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
