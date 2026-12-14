package com.enr.trains.platform.location

import com.enr.trains.data.station.GeoPoint

sealed interface LocationResult {
    data class Success(val location: GeoPoint) : LocationResult
    data object PermissionDenied : LocationResult
    data object LocationDisabled : LocationResult
    data object Unavailable : LocationResult
}

interface LocationProvider {
    suspend fun getCurrentLocation(): LocationResult
}

expect class PlatformLocationProvider : LocationProvider
