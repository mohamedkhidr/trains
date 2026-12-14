package com.enr.trains.platform.location

import com.enr.trains.data.station.GeoPoint
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreLocation.CLAuthorizationStatus
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusDenied
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLAuthorizationStatusRestricted
import platform.CoreLocation.kCLLocationAccuracyHundredMeters
import platform.Foundation.NSError
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

@OptIn(ExperimentalForeignApi::class)
actual class PlatformLocationProvider : LocationProvider {

    override suspend fun getCurrentLocation(): LocationResult {
        if (!CLLocationManager.locationServicesEnabled()) {
            return LocationResult.LocationDisabled
        }

        return withTimeoutOrNull(12_000L) {
            requestLocationOnMainQueue()
        } ?: LocationResult.Unavailable
    }

    private suspend fun requestLocationOnMainQueue(): LocationResult =
        suspendCancellableCoroutine { continuation ->
            var manager: CLLocationManager? = null
            var retainedDelegate: CLLocationManagerDelegateProtocol? = null

            fun finish(result: LocationResult) {
                manager?.stopUpdatingLocation()
                manager?.delegate = null
                retainedDelegate = null
                manager = null
                if (continuation.isActive) {
                    continuation.resume(result)
                }
            }

            val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
                override fun locationManager(
                    manager: CLLocationManager,
                    didUpdateLocations: List<*>,
                ) {
                    val last = didUpdateLocations.lastOrNull() as? CLLocation
                    if (last != null) {
                        val point = last.coordinate.useContents {
                            GeoPoint(lat = latitude, lng = longitude)
                        }
                        finish(LocationResult.Success(point))
                    } else {
                        finish(LocationResult.Unavailable)
                    }
                }

                override fun locationManager(
                    manager: CLLocationManager,
                    didFailWithError: NSError,
                ) {
                    finish(LocationResult.Unavailable)
                }

                override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
                    handleAuthorizationStatus(manager, manager.authorizationStatus, ::finish)
                }

                override fun locationManager(
                    manager: CLLocationManager,
                    didChangeAuthorizationStatus: CLAuthorizationStatus,
                ) {
                    handleAuthorizationStatus(manager, didChangeAuthorizationStatus, ::finish)
                }
            }

            continuation.invokeOnCancellation {
                dispatch_async(dispatch_get_main_queue()) {
                    manager?.stopUpdatingLocation()
                    manager?.delegate = null
                    retainedDelegate = null
                    manager = null
                }
            }

            dispatch_async(dispatch_get_main_queue()) {
                val clManager = CLLocationManager()
                clManager.desiredAccuracy = kCLLocationAccuracyHundredMeters
                clManager.delegate = delegate
                manager = clManager
                retainedDelegate = delegate

                val status = CLLocationManager.authorizationStatus()
                when (status) {
                    kCLAuthorizationStatusDenied,
                    kCLAuthorizationStatusRestricted,
                    -> finish(LocationResult.PermissionDenied)

                    kCLAuthorizationStatusNotDetermined -> clManager.requestWhenInUseAuthorization()

                    kCLAuthorizationStatusAuthorizedWhenInUse,
                    kCLAuthorizationStatusAuthorizedAlways,
                    -> clManager.requestLocation()

                    else -> finish(LocationResult.Unavailable)
                }
            }
        }

    private fun handleAuthorizationStatus(
        manager: CLLocationManager,
        status: CLAuthorizationStatus,
        finish: (LocationResult) -> Unit,
    ) {
        when (status) {
            kCLAuthorizationStatusAuthorizedWhenInUse,
            kCLAuthorizationStatusAuthorizedAlways,
            -> manager.requestLocation()

            kCLAuthorizationStatusDenied,
            kCLAuthorizationStatusRestricted,
            -> finish(LocationResult.PermissionDenied)

            else -> Unit
        }
    }
}
