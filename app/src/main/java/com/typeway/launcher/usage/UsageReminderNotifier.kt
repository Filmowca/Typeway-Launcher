package com.typeway.launcher.usage

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.typeway.launcher.MainActivity
import com.typeway.launcher.R

/**
 * Posts localized heads-up reminders when a user-selected app reaches 5, 15, 30, or 60 minutes of
 * active session usage.
 */
object UsageReminderNotifier {

    const val CHANNEL_ID = "typeway_usage_reminders"
    private const val NOTIFICATION_ID_BASE = 7400

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.usage_reminder_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.usage_reminder_channel_description)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun showThresholdNotification(
        context: Context,
        packageName: String,
        thresholdMinutes: Int,
        todayTotalMinutes: Int? = null,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)

        val appLabel = resolveAppLabel(context, packageName)
        val title = if (thresholdMinutes >= 60) {
            context.getString(R.string.usage_reminder_notif_title_hour, appLabel)
        } else {
            context.getString(R.string.usage_reminder_notif_title_minutes, appLabel, thresholdMinutes)
        }

        val baseBody = if (thresholdMinutes >= 60) {
            context.getString(R.string.usage_reminder_notif_body_hour, appLabel)
        } else {
            context.getString(R.string.usage_reminder_notif_body_minutes, appLabel, thresholdMinutes)
        }
        val fullBody = if (todayTotalMinutes != null && todayTotalMinutes > thresholdMinutes) {
            context.getString(
                R.string.usage_reminder_notif_body_with_today,
                baseBody,
                todayTotalMinutes,
            )
        } else {
            baseBody
        }

        val homeIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        val homePendingIntent = PendingIntent.getActivity(
            context,
            packageName.hashCode(),
            homeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(fullBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(homePendingIntent)
            .addAction(
                0,
                context.getString(R.string.usage_reminder_notif_action_home),
                homePendingIntent,
            )
            .build()

        val notificationId = NOTIFICATION_ID_BASE + (packageName.hashCode() and 0x0FFF)
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; ignore safely.
        }
    }

    private fun resolveAppLabel(context: Context, packageName: String): String = runCatching {
        val pm = context.packageManager
        val info = pm.getApplicationInfo(packageName, 0)
        pm.getApplicationLabel(info)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull() ?: packageName
}
