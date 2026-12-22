package com.typeway.launcher.security

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.typeway.launcher.R

/**
 * Framework-only hidden-apps authentication helper (zero extra libraries).
 * - API 30+: android.hardware.biometrics.BiometricPrompt with BIOMETRIC_STRONG or DEVICE_CREDENTIAL.
 * - API 26–29: KeyguardManager device-credential confirmation screen fallback.
 * - If no secure lock screen is configured, callers receive a graceful no-lock failure.
 */
object HiddenAppsAuth {

    fun isDeviceSecure(context: Context): Boolean = runCatching {
        context.applicationContext.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
    }.getOrDefault(false)

    @RequiresApi(Build.VERSION_CODES.R)
    fun promptBiometric(
        activity: Activity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onFailure: () -> Unit,
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
            .build()
        prompt.authenticate(
            CancellationSignal(),
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    onFailure()
                }
            },
        )
    }

    @Suppress("DEPRECATION")
    fun createDeviceCredentialIntent(context: Context, title: String, subtitle: String): Intent? =
        runCatching {
            context.getSystemService(KeyguardManager::class.java)
                ?.createConfirmDeviceCredentialIntent(title, subtitle)
        }.getOrNull()
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext?.findActivity()
    else -> null
}

/**
 * Returns a composable-triggered unlock request for hidden apps. [onFailure] receives
 * `noDeviceLock = true` when the device has no secure lock screen configured.
 */
@Composable
fun rememberHiddenAppsUnlockRequest(
    onUnlocked: () -> Unit,
    onFailure: (noDeviceLock: Boolean) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val title = stringResource(R.string.hidden_apps_auth_title)
    val subtitle = stringResource(R.string.hidden_apps_auth_subtitle)
    val currentOnUnlocked by rememberUpdatedState(onUnlocked)
    val currentOnFailure by rememberUpdatedState(onFailure)

    val credentialLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            currentOnUnlocked()
        } else {
            currentOnFailure(false)
        }
    }

    return remember(context, title, subtitle, credentialLauncher) {
        {
            if (!HiddenAppsAuth.isDeviceSecure(context)) {
                currentOnFailure(true)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val activity = context.findActivity()
                if (activity == null) {
                    currentOnFailure(false)
                } else {
                    HiddenAppsAuth.promptBiometric(
                        activity = activity,
                        title = title,
                        subtitle = subtitle,
                        onSuccess = { currentOnUnlocked() },
                        onFailure = { currentOnFailure(false) },
                    )
                }
            } else {
                val intent = HiddenAppsAuth.createDeviceCredentialIntent(context, title, subtitle)
                if (intent == null) {
                    currentOnFailure(true)
                } else {
                    credentialLauncher.launch(intent)
                }
            }
        }
    }
}
