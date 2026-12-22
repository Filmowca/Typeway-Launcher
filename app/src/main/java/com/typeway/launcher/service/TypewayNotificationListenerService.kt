package com.typeway.launcher.service

import android.service.notification.NotificationListenerService

/**
 * Opt-in Notification Access component. It does not read or store notification content; it exists
 * solely so the user can grant Notification Access, which Typeway uses for notification status and
 * for [android.media.session.MediaSessionManager.getActiveSessions] "Now Playing" controls.
 */
class TypewayNotificationListenerService : NotificationListenerService()
