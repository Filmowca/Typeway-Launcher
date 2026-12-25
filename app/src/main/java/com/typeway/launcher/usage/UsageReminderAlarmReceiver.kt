package com.typeway.launcher.usage

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Non-wakeup AlarmManager checkpoint receiver for active app usage time reminders. */
class UsageReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val ctx = context ?: return
        if (intent?.action != AppUsageReminderMonitor.ACTION_USAGE_CHECKPOINT) return
        AppUsageReminderMonitor.getInstance(ctx).onCheckpoint()
    }
}
