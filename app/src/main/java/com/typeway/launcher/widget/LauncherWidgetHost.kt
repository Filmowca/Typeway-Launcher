package com.typeway.launcher.widget

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.DeadObjectException

/**
 * Dedicated AppWidgetHost (HOST_ID = 1024) for Typeway.
 *
 * Listening is driven by MainActivity lifecycle (onStart/onStop). Every binder call is guarded so
 * a restarted system AppWidget service (DeadObjectException) can never crash the launcher.
 */
class LauncherWidgetHost(context: Context) : AppWidgetHost(context.applicationContext, HOST_ID) {

    fun startListeningSafely() {
        try {
            startListening()
        } catch (dead: DeadObjectException) {
            // System widget service restarted; next onStart will reconnect.
        } catch (_: Exception) {
        }
    }

    fun stopListeningSafely() {
        try {
            stopListening()
        } catch (dead: DeadObjectException) {
        } catch (_: Exception) {
        }
    }

    fun allocateAppWidgetIdSafely(): Int? =
        try {
            allocateAppWidgetId()
        } catch (dead: DeadObjectException) {
            null
        } catch (_: Exception) {
            null
        }

    fun deleteAppWidgetIdSafely(appWidgetId: Int) {
        try {
            deleteAppWidgetId(appWidgetId)
        } catch (dead: DeadObjectException) {
        } catch (_: Exception) {
        }
    }

    fun createViewSafely(
        context: Context,
        appWidgetId: Int,
        info: AppWidgetProviderInfo,
    ): AppWidgetHostView? =
        try {
            createView(context, appWidgetId, info)
        } catch (dead: DeadObjectException) {
            null
        } catch (_: Exception) {
            null
        }

    companion object {
        const val HOST_ID = 1024
    }
}
