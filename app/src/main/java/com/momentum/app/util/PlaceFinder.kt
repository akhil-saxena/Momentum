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
 * Finds a name for where the phone is, for a journal entry. Only an approximate position is
 * asked for, only when the user taps to add a place, and only the name is kept.
 */
object PlaceFinder {
    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * The neighbourhood and town the phone is in ("Indiranagar, Bengaluru"), or null if the
     * position or its name cannot be found: location is off, there is no signal, or the
     * phone has no service to name places.
     */
    suspend fun currentPlace(context: Context): String? {
        if (!hasPermission(context)) return null
        val location = locate(context) ?: return null
        return withContext(Dispatchers.IO) {
            runCatching {
                @Suppress("DEPRECATION")
                val address = Geocoder(context, Locale.getDefault())
                    .getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
                    ?: return@runCatching null
                listOfNotNull(
                    address.subLocality,
                    address.locality ?: address.subAdminArea,
                    // With no neighbourhood, the country places a town better than nothing would.
                    address.countryName.takeIf { address.subLocality == null },
                ).distinct().joinToString(", ").ifBlank { null }
            }.getOrNull()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun locate(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, "fused", LocationManager.PASSIVE_PROVIDER)
            .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        val known = providers.mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        // A position from the last ten minutes is as good as a new one for naming a town.
        if (known != null && System.currentTimeMillis() - known.time < 10 * 60_000) return known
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
