package com.typeway.launcher.service

import android.content.Context

/**
 * Expands the Android notification shade from the launcher's swipe-down gesture.
 *
 * Strategy:
 * 1. If Typeway's optional Accessibility Service is enabled, use the official
 *    `GLOBAL_ACTION_NOTIFICATIONS` global action (reliable on One UI / Android 15–16).
 * 2. Otherwise try the legacy `statusbar` reflection fallback.
 * 3. If both are unavailable, returns false so the UI can show a friendly hint with a direct
 *    link to the system gesture/Accessibility settings.
 */
object NotificationShadeHelper {

    fun expandNotifications(context: Context): Boolean {
        if (AccessibilityStatus.isEnabled(context) && TypewayAccessibilityService.expandNotifications()) {
            return true
        }
        return expandViaStatusBarReflection(context)
    }

    @Suppress("DEPRECATION")
    private fun expandViaStatusBarReflection(context: Context): Boolean = runCatching {
        val statusBarService = context.applicationContext.getSystemService("statusbar")
            ?: return false
        val managerClass = Class.forName("android.app.StatusBarManager")
        val method = managerClass.getMethod("expandNotificationsPanel")
        method.invoke(statusBarService)
        true
    }.getOrDefault(false)
}
