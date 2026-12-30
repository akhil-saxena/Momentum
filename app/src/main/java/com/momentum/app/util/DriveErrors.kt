package com.momentum.app.util

import android.content.Intent
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAuthIOException
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Turns what Google Drive reports into something a person can act on.
 *
 * Google's authorisation errors carry no message of their own (the reason is in the cause), so
 * printing `error.message` told people "Could not back up: null".
 */
object DriveErrors {

    const val PERMISSION_NEEDED =
        "Momentum does not have permission to use Google Drive. Allow it on Google's screen to continue."

    private const val RECONNECT = "Google Drive did not accept the sign-in. Disconnect, then connect again."
    private const val OFFLINE = "No connection. Check the internet and try again."

    /** True when the person can put this right by allowing access on Google's own screen. */
    fun needsPermission(error: Throwable?): Boolean = error is UserRecoverableAuthIOException

    /** Google's screen for allowing access, when [error] is one that screen can fix. */
    fun permissionScreen(error: Throwable?): Intent? = (error as? UserRecoverableAuthIOException)?.intent

    /** A sentence for [error], never blank and never "null". */
    fun describe(error: Throwable?): String = when {
        needsPermission(error) -> PERMISSION_NEEDED
        error is GoogleAuthIOException -> RECONNECT
        error is GoogleJsonResponseException ->
            describeResponse(error.statusCode, error.details?.errors?.firstOrNull()?.reason)
        // The saved account has been removed from the phone, or is hidden from the app.
        error is IllegalArgumentException && error.message.orEmpty().startsWith("the name must not be empty") -> RECONNECT
        error is UnknownHostException || error is SocketTimeoutException -> OFFLINE
        // How Google Play services says it could not reach Google.
        error is IOException && error.message == "NetworkError" -> OFFLINE
        else -> error?.message?.takeIf { it.isNotBlank() } ?: "Something went wrong. Try again in a moment."
    }

    internal fun describeResponse(status: Int, reason: String?): String = when {
        reason == "storageQuotaExceeded" -> "Your Google Drive is full. Free up some space and try again."
        reason == "accessNotConfigured" -> "Google Drive backup is not available right now."
        reason == "rateLimitExceeded" || reason == "userRateLimitExceeded" || status == 429 ->
            "Google Drive is busy. Try again in a few minutes."
        status == 401 || reason == "insufficientPermissions" -> RECONNECT
        status == 404 -> "That backup is no longer in your Google Drive."
        status >= 500 -> "Google Drive is having trouble. Try again in a few minutes."
        else -> "Google Drive refused the request (error $status)."
    }
}
