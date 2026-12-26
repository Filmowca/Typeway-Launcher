package com.typeway.launcher.search

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Executes built-in quick system actions. Flashlight uses [CameraManager.setTorchMode], which
 * requires zero CAMERA permission on Android 6+; live ON/OFF state is tracked through
 * [CameraManager.TorchCallback]. Missing flash / missing activities fail gracefully.
 */
class SystemActionsController(context: Context) {

    private val appContext = context.applicationContext
    private val cameraManager: CameraManager? = appContext.getSystemService(CameraManager::class.java)

    private val _flashlightOn = MutableStateFlow(false)
    val flashlightOn: StateFlow<Boolean> = _flashlightOn.asStateFlow()

    private val _flashlightAvailable = MutableStateFlow(false)
    val flashlightAvailable: StateFlow<Boolean> = _flashlightAvailable.asStateFlow()

    @Volatile
    private var torchCameraId: String? = null
    private var torchCallbackRegistered = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == torchCameraId) _flashlightOn.value = false
        }

        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) _flashlightOn.value = enabled
        }
    }

    init {
        val manager = cameraManager
        if (manager != null) {
            torchCameraId = findFlashCameraId(manager)
            _flashlightAvailable.value = torchCameraId != null
            runCatching {
                manager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
                torchCallbackRegistered = true
            }
        }
    }

    /**
     * Toggles the rear flashlight. Returns false when the device has no flash or the camera
     * service rejects the request (never throws).
     */
    fun toggleFlashlight(): Boolean {
        val manager = cameraManager ?: return false
        val cameraId = torchCameraId ?: findFlashCameraId(manager)?.also {
            torchCameraId = it
            _flashlightAvailable.value = true
        } ?: return false
        val target = !_flashlightOn.value
        return runCatching {
            manager.setTorchMode(cameraId, target)
            _flashlightOn.value = target
            true
        }.getOrDefault(false)
    }

    /** Launches the system screen/panel for [action] (or toggles flashlight). */
    fun perform(action: SystemActionId): Boolean = when (action) {
        SystemActionId.FLASHLIGHT -> toggleFlashlight()
        SystemActionId.WIFI -> startFirst(
            buildPanelOrFallback(
                panelAction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                } else {
                    null
                },
                fallbackAction = Settings.ACTION_WIFI_SETTINGS,
            ),
        )

        SystemActionId.BLUETOOTH -> startFirst(listOf(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)))
        SystemActionId.NFC -> startFirst(
            listOf(
                Intent(Settings.ACTION_NFC_SETTINGS),
                Intent(Settings.ACTION_WIRELESS_SETTINGS),
            ),
        )

        SystemActionId.HOTSPOT -> startFirst(
            listOf(
                Intent(Settings.ACTION_WIRELESS_SETTINGS),
                Intent(Settings.ACTION_WIFI_SETTINGS),
            ),
        )

        SystemActionId.LOCATION -> startFirst(listOf(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)))
        SystemActionId.MOBILE_NETWORK -> startFirst(
            listOf(
                Intent(Settings.ACTION_DATA_ROAMING_SETTINGS),
                Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS),
                Intent(Settings.ACTION_WIRELESS_SETTINGS),
            ),
        )

        SystemActionId.BATTERY -> startFirst(
            listOf(
                Intent(Intent.ACTION_POWER_USAGE_SUMMARY),
                Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
            ),
        )

        SystemActionId.SOUND -> startFirst(
            buildPanelOrFallback(
                panelAction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Settings.Panel.ACTION_VOLUME
                } else {
                    null
                },
                fallbackAction = Settings.ACTION_SOUND_SETTINGS,
            ),
        )

        SystemActionId.DISPLAY -> startFirst(listOf(Intent(Settings.ACTION_DISPLAY_SETTINGS)))
        SystemActionId.DARK_MODE -> startFirst(listOf(Intent(Settings.ACTION_DISPLAY_SETTINGS)))
        SystemActionId.APPS -> startFirst(listOf(Intent(Settings.ACTION_APPLICATION_SETTINGS)))
        SystemActionId.SYSTEM_SETTINGS -> startFirst(listOf(Intent(Settings.ACTION_SETTINGS)))
    }

    fun close() {
        if (torchCallbackRegistered) {
            runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
            torchCallbackRegistered = false
        }
    }

    private fun buildPanelOrFallback(panelAction: String?, fallbackAction: String): List<Intent> =
        listOfNotNull(
            panelAction?.let { Intent(it) },
            Intent(fallbackAction),
        )

    private fun startFirst(intents: List<Intent>): Boolean {
        for (intent in intents) {
            val launched = runCatching {
                appContext.startActivity(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
            if (launched) return true
        }
        return false
    }

    private fun findFlashCameraId(manager: CameraManager): String? {
        val cameraIds = runCatching { manager.cameraIdList }.getOrNull().orEmpty()
        var fallback: String? = null
        for (cameraId in cameraIds) {
            val characteristics = runCatching { manager.getCameraCharacteristics(cameraId) }.getOrNull()
                ?: continue
            val hasFlash = runCatching {
                characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }.getOrDefault(false)
            if (!hasFlash) continue
            val facing = runCatching {
                characteristics.get(CameraCharacteristics.LENS_FACING)
            }.getOrNull()
            if (facing == CameraCharacteristics.LENS_FACING_BACK) return cameraId
            if (fallback == null) fallback = cameraId
        }
        return fallback
    }
}
