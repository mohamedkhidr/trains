package com.enr.trains.data.station

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val EARTH_RADIUS_KM = 6371.0

data class GeoPoint(
    val lat: Double,
    val lng: Double,
)

data class NearestStationMatch(
    val station: Station,
    val distanceKm: Double,
)

fun haversineDistanceKm(
    origin: GeoPoint,
    targetLat: Double,
    targetLng: Double,
): Double {
    val dLat = (targetLat - origin.lat) * PI / 180.0
    val dLng = (targetLng - origin.lng) * PI / 180.0
    val lat1Rad = origin.lat * PI / 180.0
    val lat2Rad = targetLat * PI / 180.0

    val sinHalfLat = sin(dLat / 2.0)
    val sinHalfLng = sin(dLng / 2.0)
    val a = sinHalfLat * sinHalfLat + cos(lat1Rad) * cos(lat2Rad) * sinHalfLng * sinHalfLng
    val c = 2.0 * asin(sqrt(a.coerceIn(0.0, 1.0)))
    return EARTH_RADIUS_KM * c
}

fun findNearestStation(
    origin: GeoPoint,
    stations: List<Station>,
): NearestStationMatch? {
    if (origin.lat !in -90.0..90.0 || origin.lng !in -180.0..180.0) return null

    var bestStation: Station? = null
    var bestDistance = Double.POSITIVE_INFINITY

    for (station in stations) {
        if (!hasValidCoordinates(station.lat, station.lng)) continue
        val distance = haversineDistanceKm(origin, station.lat, station.lng)
        if (distance < bestDistance) {
            bestDistance = distance
            bestStation = station
        }
    }

    return bestStation?.let { NearestStationMatch(station = it, distanceKm = bestDistance) }
}

fun formatDistanceKm(distanceKm: Double): String {
    if (distanceKm < 1.0) return "أقل من 1 كم"
    val tenths = (distanceKm * 10.0).roundToInt()
    val whole = tenths / 10
    val decimal = tenths % 10
    return if (decimal == 0) "$whole كم" else "$whole.$decimal كم"
}

private fun hasValidCoordinates(lat: Double, lng: Double): Boolean {
    if (lat == 0.0 && lng == 0.0) return false
    return lat in -90.0..90.0 && lng in -180.0..180.0
}
