package com.momentum.app.util

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The optional lock on the journal. When it is on, journal screens and previews stay hidden
 * until the phone's own fingerprint, face or screen lock confirms who is holding it. The app
 * keeps no PIN of its own.
 *
 * Unlocking lasts while the app is in use and for a short while after leaving it, so stepping
 * out to pick a photo does not lock the entry being written.
 */
object JournalLock {
    /** Settings key; the value "true" turns the lock on. */
    const val KEY = "journal_lock"

    /** How long the app can be in the background before the journal locks again. */
    private const val GRACE_MS = 30_000L

    private val _unlocked = MutableStateFlow(false)

    /** Whether the journal has been unlocked for this stretch of use. */
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    private var leftAt = 0L

    /** Call when the app goes to the background. */
    fun onAppStopped() {
        leftAt = SystemClock.elapsedRealtime()
    }

    /** Call when the app comes back; locks again if it was away longer than the grace period. */
    fun onAppStarted() {
        if (leftAt != 0L && SystemClock.elapsedRealtime() - leftAt > GRACE_MS) _unlocked.value = false
        leftAt = 0L
    }

    /**
     * Confirms the owner on Android 8 and 9: the activity shows the screen-lock confirmation
     * and reports back. Android 8 has no system prompt, and the one in Android 9 cannot fall
     * back to the screen lock. Set by the activity.
     */
    var legacyConfirm: ((title: String, onResult: (Boolean) -> Unit) -> Unit)? = null

    /** Whether the lock can be used here: the phone needs a screen lock of its own. */
    fun isAvailable(context: Context): Boolean =
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

    /**
     * Asks the phone to confirm its owner, by fingerprint or face where set up and otherwise
     * by the screen lock.
     *
     * @param onResult true once confirmed (the journal is then unlocked), false if cancelled.
     */
    fun authenticate(context: Context, title: String, onResult: (Boolean) -> Unit) {
        val activity = context.findActivity()
        if (activity == null || !isAvailable(context)) {
            onResult(false)
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val confirm = legacyConfirm
            if (confirm == null) {
                onResult(false)
            } else {
                confirm(title) { ok ->
                    if (ok) _unlocked.value = true
                    onResult(ok)
                }
            }
            return
        }
        val builder = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setSubtitle("Confirm it is you")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }
        // A refusal by the system counts as not confirmed, never as a crash.
        runCatching {
            builder.build().authenticate(
                CancellationSignal(),
                activity.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        _unlocked.value = true
                        onResult(true)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        onResult(false)
                    }
                },
            )
        }.onFailure { onResult(false) }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
