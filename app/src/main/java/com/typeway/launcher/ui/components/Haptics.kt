package com.typeway.launcher.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/** Provided at the app root from settings.hapticsEnabled (default true). */
val LocalHapticsEnabled = compositionLocalOf { true }

/** Small gated haptic helper: subtle crisp feedback only when the user leaves haptics enabled. */
class TypewayHaptics(
    private val view: View,
    private val enabled: Boolean,
) {
    fun tick() = perform(HapticFeedbackConstants.CLOCK_TICK)

    fun contextClick() = perform(HapticFeedbackConstants.CONTEXT_CLICK)

    fun confirm() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        perform(constant)
    }

    fun longPress() = perform(HapticFeedbackConstants.LONG_PRESS)

    private fun perform(constant: Int) {
        if (!enabled) return
        runCatching { view.performHapticFeedback(constant) }
    }
}

@Composable
fun rememberTypewayHaptics(): TypewayHaptics {
    val view = LocalView.current
    val enabled = LocalHapticsEnabled.current
    return remember(view, enabled) { TypewayHaptics(view, enabled) }
}
