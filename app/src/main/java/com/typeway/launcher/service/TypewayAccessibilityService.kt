package com.typeway.launcher.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.typeway.launcher.usage.AppUsageReminderMonitor

/**
 * Optional Accessibility Service entry used for notification-shade gestures, lock-screen helpers,
 * and zero-polling window package transitions for opt-in app usage time reminders. It never
 * retrieves window content (`canRetrieveWindowContent="false"`) and is disabled unless the user
 * explicitly enables it in system Accessibility settings.
 */
class TypewayAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
            AppUsageReminderMonitor.getInstance(applicationContext).onAccessibilityWindowChanged(pkg)
        }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: TypewayAccessibilityService? = null

        fun isRunning(): Boolean = instance != null

        /** Performs the system "expand notifications" global action if the service is connected. */
        fun expandNotifications(): Boolean {
            val service = instance ?: return false
            return runCatching {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            }.getOrDefault(false)
        }

        /** Locks the screen via the Accessibility global action (Android 9+ / API 28+). */
        fun lockScreen(): Boolean {
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.P) return false
            val service = instance ?: return false
            return runCatching {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            }.getOrDefault(false)
        }
    }
}
