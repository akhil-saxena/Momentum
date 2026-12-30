package com.momentum.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Finds a name for where the phone is, for a journal entry. The position is read only when
 * the user taps to add a place, as roughly or as exactly as they chose, and only the name
 * is kept.
 */
object PlaceFinder {
    /** Whether the phone's approximate position may be read. Exact access includes it. */
    fun hasPermission(context: Context): Boolean = granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)

    /** Whether the phone's exact position may be read. */
    fun hasExactPermission(context: Context): Boolean = granted(context, Manifest.permission.ACCESS_FINE_LOCATION)

    private fun granted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /**
     * A name for where the phone is, or null if the position or its name cannot be found:
     * location is off, there is no signal, or the phone has no service to name places.
     *
     * @param exact True for the street or building ("12 MG Road, Indiranagar, Bengaluru"),
     *   which needs exact access; false for the neighbourhood and town ("Indiranagar,
     *   Bengaluru"). With only approximate access an exact request gives the approximate name.
     */
    suspend fun currentPlace(context: Context, exact: Boolean = false): String? {
        if (!hasPermission(context)) return null
        val precise = exact && hasExactPermission(context)
        val location = locate(context, precise) ?: return null
        return withContext(Dispatchers.IO) {
            runCatching {
                @Suppress("DEPRECATION")
                val address = Geocoder(context, Locale.getDefault())
                    .getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
                    ?: return@runCatching null
                val town = address.locality ?: address.subAdminArea
                val street = listOfNotNull(address.subThoroughfare, address.thoroughfare).joinToString(" ").ifBlank { null }
                    // A named place (a park, a station) when there is no street address.
                    ?: address.featureName?.takeIf { it != address.subThoroughfare && it != town }
                listOfNotNull(
                    street.takeIf { precise },
                    address.subLocality,
                    town,
                    // With no neighbourhood, the country places a town better than nothing would.
                    address.countryName.takeIf { address.subLocality == null && !precise },
                ).distinct().joinToString(", ").ifBlank { null }
            }.getOrNull()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun locate(context: Context, precise: Boolean): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        // Satellites are only worth waiting for when the street is wanted.
        val wanted = if (precise) listOf("fused", LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            else listOf(LocationManager.NETWORK_PROVIDER, "fused", LocationManager.PASSIVE_PROVIDER)
        val providers = wanted
            .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        val known = providers.mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        // A position from the last ten minutes is as good as a new one for naming a town; a
        // street needs a newer and tighter one.
        val freshEnough = if (precise) 60_000L else 10 * 60_000L
        val tightEnough = !precise || (known?.hasAccuracy() == true && known.accuracy <= 60f)
        if (known != null && System.currentTimeMillis() - known.time < freshEnough && tightEnough) return known
        val provider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER } ?: return known
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return known
        val fresh = withTimeoutOrNull(8_000) {
            suspendCancellableCoroutine<Location?> { cont ->
                val signal = android.os.CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                runCatching {
                    manager.getCurrentLocation(provider, signal, context.mainExecutor) { cont.resume(it) }
                }.onFailure { cont.resume(null) }
            }
        }
        return fresh ?: known
    }
}
