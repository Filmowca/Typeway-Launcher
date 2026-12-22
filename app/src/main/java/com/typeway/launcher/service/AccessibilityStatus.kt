package com.typeway.launcher.service

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

/** Helper for checking whether Typeway's optional Accessibility Service is enabled. */
object AccessibilityStatus {

    fun isEnabled(context: Context): Boolean {
        val appContext = context.applicationContext
        val expected = ComponentName(appContext, TypewayAccessibilityService::class.java)
        val manager = appContext.getSystemService(AccessibilityManager::class.java) ?: return false
        return runCatching {
            manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .any { info ->
                    val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
                    serviceInfo.packageName == expected.packageName &&
                        serviceInfo.name == expected.className
                }
        }.getOrDefault(false)
    }

    fun settingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun openSettings(context: Context): Boolean =
        runCatching { context.applicationContext.startActivity(settingsIntent()) }.isSuccess
}
