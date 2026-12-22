package com.typeway.launcher.data

/**
 * Persistent user settings stored in Preferences DataStore.
 *
 * Defaults are chosen for a normal keyboard-first launcher experience:
 * - keyboard may be hidden with Back / swipe down
 * - auto-launching a single match is opt-in
 */
data class UserSettings(
    val allowHidingKeyboard: Boolean = true,
    val autoLaunchSingleMatch: Boolean = false,
)
