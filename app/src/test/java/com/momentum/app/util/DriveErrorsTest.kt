package com.momentum.app.util

import com.google.android.gms.auth.GoogleAuthException
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAuthIOException
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException
import java.io.IOException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveErrorsTest {

    private val permission = UserRecoverableAuthIOException(UserRecoverableAuthException("NeedRemoteConsent", null))
    private val refused = GoogleAuthIOException(GoogleAuthException("BadAuthentication"))

    @Test
    fun `a missing Drive permission is explained and can be asked for`() {
        assertNull("Google gives this error no message", permission.message)
        assertTrue(DriveErrors.needsPermission(permission))
        assertEquals(DriveErrors.PERMISSION_NEEDED, DriveErrors.describe(permission))
    }

    @Test
    fun `any other refused sign-in says to connect again`() {
        assertNull(refused.message)
        assertFalse(DriveErrors.needsPermission(refused))
        assertTrue(DriveErrors.describe(refused).contains("connect again"))
        val missingAccount = IllegalArgumentException("the name must not be empty: null")
        assertTrue(DriveErrors.describe(missingAccount).contains("connect again"))
    }

    @Test
    fun `no error is ever shown as null or blank`() {
        listOf(null, Exception(), IOException(""), RuntimeException("  "), permission, refused).forEach {
            val text = DriveErrors.describe(it)
            assertTrue(text.isNotBlank())
            assertFalse(text.contains("null"))
        }
    }

    @Test
    fun `losing the network is called that`() {
        assertTrue(DriveErrors.describe(UnknownHostException("www.googleapis.com")).startsWith("No connection"))
        assertTrue(DriveErrors.describe(IOException("NetworkError")).startsWith("No connection"))
    }

    @Test
    fun `an error with its own words keeps them`() {
        assertEquals("Connect Google Drive first.", DriveErrors.describe(IllegalArgumentException("Connect Google Drive first.")))
    }

    @Test
    fun `Drive's own refusals are told apart`() {
        assertTrue(DriveErrors.describeResponse(403, "storageQuotaExceeded").contains("full"))
        assertTrue(DriveErrors.describeResponse(403, "userRateLimitExceeded").contains("busy"))
        assertTrue(DriveErrors.describeResponse(403, "insufficientPermissions").contains("connect again"))
        assertTrue(DriveErrors.describeResponse(404, "notFound").contains("no longer"))
        assertTrue(DriveErrors.describeResponse(503, null).contains("trouble"))
        assertTrue(DriveErrors.describeResponse(403, null).contains("403"))
    }
}
