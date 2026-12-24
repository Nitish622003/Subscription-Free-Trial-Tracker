package com.app.myapplication.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.app.myapplication.auth.AuthErrorCodes

/** Availability of biometric unlock on this device (checked at runtime, never assumed). */
enum class BiometricAvailability { AVAILABLE, NO_HARDWARE, NONE_ENROLLED, UNAVAILABLE }

fun biometricAvailability(context: Context): BiometricAvailability {
    val status = try {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
    } catch (e: Exception) {
        return BiometricAvailability.UNAVAILABLE
    }
    return when (status) {
        BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricAvailability.NO_HARDWARE
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
        else -> BiometricAvailability.UNAVAILABLE
    }
}

/** True when the device supports biometric or credential unlock right now. */
fun canUseBiometric(context: Context): Boolean =
    biometricAvailability(context) == BiometricAvailability.AVAILABLE

/**
 * Shows the system biometric/credential prompt. [activity] MUST be a FragmentActivity
 * (MainActivity extends FragmentActivity for this reason). Callbacks fire on main thread.
 */
fun showBiometricPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val executor = ContextCompat.getMainExecutor(activity)
    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            // Platform error text is never surfaced; callers map a typed code to localized copy.
            onError(AuthErrorCodes.BIOMETRIC_FAILED)
        }

        override fun onAuthenticationFailed() {
            // Single attempt failed (e.g. finger not recognised) — prompt stays open; no-op.
        }
    }
    val builder = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
    val prompt = BiometricPrompt(activity, executor, callback)
    prompt.authenticate(builder.build())
}
