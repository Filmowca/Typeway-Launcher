package com.typeway.launcher.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Reads a coarse location only after the user explicitly opts into automatic weather location and
 * grants ACCESS_COARSE_LOCATION in Settings. Never called from app startup.
 */
class CoarseLocationProvider(context: Context) {

    private val appContext = context.applicationContext

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun getCoarseLocation(): WeatherLocation? = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext null

        val manager = appContext.getSystemService(LocationManager::class.java) ?: return@withContext null
        val enabledProviders = buildList {
            if (runCatching { manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
            if (runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.GPS_PROVIDER)
            }
            add(LocationManager.PASSIVE_PROVIDER)
        }

        val lastKnown = enabledProviders
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .filter { it.latitude != 0.0 || it.longitude != 0.0 }
            .maxByOrNull { it.time }

        val freshLastKnown = lastKnown?.takeIf { System.currentTimeMillis() - it.time <= FRESH_LOCATION_MS }
        val resolved = freshLastKnown ?: requestSingleLocation(manager, enabledProviders) ?: lastKnown
        resolved?.let { location ->
            WeatherLocation(
                name = null,
                latitude = location.latitude,
                longitude = location.longitude,
            )
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleLocation(
        manager: LocationManager,
        providers: List<String>,
    ): Location? {
        val provider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER } ?: return null
        return withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val cancellationSignal = CancellationSignal()
                continuation.invokeOnCancellation {
                    runCatching { cancellationSignal.cancel() }
                }
                val executor = ContextCompat.getMainExecutor(appContext)
                runCatching {
                    LocationManagerCompat.getCurrentLocation(
                        manager,
                        provider,
                        cancellationSignal,
                        executor,
                    ) { location ->
                        if (continuation.isActive) continuation.resume(location)
                    }
                }.onFailure {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }
    }

    private companion object {
        const val FRESH_LOCATION_MS = 30L * 60L * 1000L
        const val LOCATION_TIMEOUT_MS = 8_000L
    }
}
