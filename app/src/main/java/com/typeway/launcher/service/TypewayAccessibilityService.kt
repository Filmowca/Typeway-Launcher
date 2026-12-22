package com.typeway.launcher.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Optional Accessibility Service entry used for lock-screen / notification-shade gestures.
 * It never retrieves window content (`canRetrieveWindowContent="false"`) and is disabled unless
 * the user explicitly enables it in system Accessibility settings.
 */
class TypewayAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit
}
