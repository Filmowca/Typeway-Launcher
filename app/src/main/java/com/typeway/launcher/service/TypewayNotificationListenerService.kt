package com.typeway.launcher.service

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.typeway.launcher.media.NotificationAccess
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/**
 * In-memory snapshot of one active, clearable notification for an installed app.
 * Never persisted to disk, DataStore, logs, or backups.
 */
@Immutable
data class ActiveAppNotification(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val contentIntent: PendingIntent? = null,
)

/**
 * Process-wide in-memory registry fed by [TypewayNotificationListenerService].
 * Automatically clears when Notification Access is disconnected.
 */
object NotificationBadgesStore {
    private val _byPackage = MutableStateFlow<Map<String, List<ActiveAppNotification>>>(emptyMap())
    val byPackage: StateFlow<Map<String, List<ActiveAppNotification>>> = _byPackage.asStateFlow()

    @Volatile
    private var serviceRef: WeakReference<TypewayNotificationListenerService>? = null

    internal fun attach(service: TypewayNotificationListenerService) {
        serviceRef = WeakReference(service)
    }

    internal fun detach(service: TypewayNotificationListenerService) {
        if (serviceRef?.get() === service) {
            serviceRef = null
        }
        _byPackage.value = emptyMap()
    }

    internal fun updateAll(map: Map<String, List<ActiveAppNotification>>) {
        _byPackage.value = map
    }

    /** Dismisses one active notification from the system shade if the listener is connected. */
    fun dismiss(key: String): Boolean {
        val service = serviceRef?.get() ?: return false
        return runCatching {
            service.cancelNotification(key)
            true
        }.getOrDefault(false)
    }

    /**
     * Refreshes the in-memory notification snapshot immediately if the listener is connected,
     * or asks Android to rebind the listener if Notification Access is granted but disconnected.
     */
    fun requestRefresh(context: Context) {
        val service = serviceRef?.get()
        if (service != null) {
            service.refreshNow()
            return
        }
        if (NotificationAccess.isGranted(context)) {
            runCatching {
                NotificationListenerService.requestRebind(
                    ComponentName(context.applicationContext, TypewayNotificationListenerService::class.java),
                )
            }
        }
    }

    fun countForPackage(
        map: Map<String, List<ActiveAppNotification>>,
        packageName: String,
    ): Int = map[packageName]?.size ?: 0

    fun countForPackages(
        map: Map<String, List<ActiveAppNotification>>,
        packages: Iterable<String>,
    ): Int {
        var total = 0
        for (pkg in packages) total += map[pkg]?.size ?: 0
        return total
    }
}

/**
 * Opt-in Notification Access component used for:
 * 1. [android.media.session.MediaSessionManager.getActiveSessions] "Now Playing" controls.
 * 2. Opt-in in-memory notification dots/badges and long-press preview/dismiss (never persisted).
 */
class TypewayNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationBadgesStore.attach(this)
        refreshSnapshot()
    }

    override fun onListenerDisconnected() {
        NotificationBadgesStore.detach(this)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshSnapshot()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshSnapshot()
    }

    internal fun refreshNow() {
        refreshSnapshot()
    }

    private fun refreshSnapshot() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val selfPkg = packageName
        val grouped = LinkedHashMap<String, MutableList<ActiveAppNotification>>()

        // First collect non-summary clearable notifications per package.
        val nonSummaryPackages = HashSet<String>()
        for (sbn in active) {
            if (!isBadgeWorthy(sbn, selfPkg)) continue
            val isSummary = (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
            if (!isSummary) nonSummaryPackages += sbn.packageName
        }

        for (sbn in active) {
            if (!isBadgeWorthy(sbn, selfPkg)) continue
            val notification = sbn.notification ?: continue
            val isSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
            if (isSummary && sbn.packageName in nonSummaryPackages) continue

            val extras = notification.extras
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                .ifEmpty {
                    extras?.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim().orEmpty()
                }
                .ifEmpty {
                    extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
                }
            val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
                ?: extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
                ?: extras?.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()?.trim()
                ?: ""

            val list = grouped.getOrPut(sbn.packageName) { ArrayList() }
            if (list.size < MAX_NOTIFICATIONS_PER_APP) {
                list += ActiveAppNotification(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    title = title,
                    text = text,
                    postTime = sbn.postTime,
                    contentIntent = notification.contentIntent,
                )
            }
        }

        val sorted = grouped.mapValues { (_, list) ->
            list.sortedByDescending { it.postTime }
        }
        NotificationBadgesStore.updateAll(sorted)
    }

    private fun isBadgeWorthy(sbn: StatusBarNotification, selfPkg: String): Boolean {
        val pkg = sbn.packageName ?: return false
        if (pkg == selfPkg) return false
        if (sbn.isOngoing) return false
        val notification = sbn.notification ?: return false
        if ((notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) return false
        return sbn.isClearable
    }

    private companion object {
        const val MAX_NOTIFICATIONS_PER_APP = 10
    }
}
