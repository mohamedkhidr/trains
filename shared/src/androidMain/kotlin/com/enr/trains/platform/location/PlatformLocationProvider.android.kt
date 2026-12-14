package com.enr.trains.platform.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import com.enr.trains.data.station.GeoPoint
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

actual class PlatformLocationProvider(
    private val context: Context,
) : LocationProvider {

    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): LocationResult {
        val hasFine = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val hasCoarse = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            return LocationResult.PermissionDenied
        }

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return LocationResult.Unavailable

        val gpsEnabled = runCatching {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
        val networkEnabled = runCatching {
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)

        val nowMs = System.currentTimeMillis()
        val bestLastKnown = findBestLastKnownLocation(locationManager)

        if (!gpsEnabled && !networkEnabled) {
            if (bestLastKnown != null && (nowMs - bestLastKnown.time) <= STALE_FALLBACK_MAX_AGE_MS) {
                return LocationResult.Success(GeoPoint(bestLastKnown.latitude, bestLastKnown.longitude))
            }
            return LocationResult.LocationDisabled
        }

        // Fast path: return a fresh recent fix immediately if <= 2 minutes old.
        if (bestLastKnown != null && (nowMs - bestLastKnown.time) <= FRESH_LAST_KNOWN_MAX_AGE_MS) {
            return LocationResult.Success(GeoPoint(bestLastKnown.latitude, bestLastKnown.longitude))
        }

        val preferredProvider = when {
            networkEnabled && !hasFine -> LocationManager.NETWORK_PROVIDER
            gpsEnabled -> LocationManager.GPS_PROVIDER
            else -> LocationManager.NETWORK_PROVIDER
        }

        val freshLocation = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            requestSingleLocation(locationManager, preferredProvider)
        } ?: if (preferredProvider == LocationManager.GPS_PROVIDER && networkEnabled) {
            withTimeoutOrNull(FALLBACK_PROVIDER_TIMEOUT_MS) {
                requestSingleLocation(locationManager, LocationManager.NETWORK_PROVIDER)
            }
        } else {
            null
        }

        val resolved = freshLocation ?: bestLastKnown
        return if (resolved != null) {
            LocationResult.Success(GeoPoint(resolved.latitude, resolved.longitude))
        } else {
            LocationResult.Unavailable
        }
    }

    @SuppressLint("MissingPermission")
    private fun findBestLastKnownLocation(locationManager: LocationManager): Location? {
        val candidates = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        ).mapNotNull { provider ->
            runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
        }
        return candidates.maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private suspend fun requestSingleLocation(
        locationManager: LocationManager,
        provider: String,
    ): Location? = suspendCancellableCoroutine { continuation ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val cancellationSignal = CancellationSignal()
            continuation.invokeOnCancellation { cancellationSignal.cancel() }
            try {
                locationManager.getCurrentLocation(
                    provider,
                    cancellationSignal,
                    context.mainExecutor,
                ) { location ->
                    if (continuation.isActive) {
                        continuation.resume(location)
                    }
                }
            } catch (_: Throwable) {
                if (continuation.isActive) continuation.resume(null)
            }
        } else {
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    locationManager.removeUpdates(this)
                    if (continuation.isActive) continuation.resume(location)
                }

                override fun onProviderDisabled(providerName: String) {
                    locationManager.removeUpdates(this)
                    if (continuation.isActive) continuation.resume(null)
                }

                override fun onProviderEnabled(providerName: String) = Unit

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(providerName: String?, status: Int, extras: Bundle?) = Unit
            }
            continuation.invokeOnCancellation { locationManager.removeUpdates(listener) }
            try {
                locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            } catch (_: Throwable) {
                locationManager.removeUpdates(listener)
                if (continuation.isActive) continuation.resume(null)
            }
        }
    }

    companion object {
        private const val FRESH_LAST_KNOWN_MAX_AGE_MS = 2 * 60 * 1000L
        private const val STALE_FALLBACK_MAX_AGE_MS = 10 * 60 * 1000L
        private const val LOCATION_TIMEOUT_MS = 8_000L
        private const val FALLBACK_PROVIDER_TIMEOUT_MS = 4_000L
    }
}
