package com.typeway.launcher.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.typeway.launcher.service.TypewayNotificationListenerService

/** Helper for the opt-in Notification Access special permission (no runtime permission). */
object NotificationAccess {

    fun isGranted(context: Context): Boolean {
        val appContext = context.applicationContext
        val expected = ComponentName(appContext, TypewayNotificationListenerService::class.java)
        val enabled = runCatching {
            Settings.Secure.getString(appContext.contentResolver, "enabled_notification_listeners")
        }.getOrNull()
        if (enabled.isNullOrBlank()) return false
        return enabled.split(':').any { entry ->
            val component = ComponentName.unflattenFromString(entry.trim())
            component != null &&
                component.packageName == expected.packageName &&
                component.className == expected.className
        }
    }

    fun settingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun openSettings(context: Context): Boolean =
        runCatching { context.applicationContext.startActivity(settingsIntent()) }.isSuccess
}
