package com.enr.trains.data.station

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NearestStationFinderTest {

    private val cairo = Station(19100L, "القاهرة", "القاهره", "Cairo", 30.063, 31.247)
    private val giza = Station(18800L, "الجيزة", "الجيزه", "Giza", 30.011, 31.207)
    private val alexandria = Station(21100L, "الإسكندرية", "الاسكندريه", "Alexandria", 31.193, 29.906)
    private val aswan = Station(500L, "أسوان", "اسوان", "Aswan", 24.099, 32.902)
    private val zeroStation = Station(999L, "غير معروف", "غير معروف", "Zero", 0.0, 0.0)

    @Test
    fun findsClosestValidStationUsingHaversineDistance() {
        val nearRamses = GeoPoint(lat = 30.064, lng = 31.248)
        val match = findNearestStation(nearRamses, listOf(aswan, alexandria, giza, cairo, zeroStation))

        assertNotNull(match)
        assertEquals(cairo, match.station)
        assertTrue(match.distanceKm < 0.5)

        val nearAlex = GeoPoint(lat = 31.200, lng = 29.915)
        val alexMatch = findNearestStation(nearAlex, listOf(aswan, alexandria, cairo))
        assertNotNull(alexMatch)
        assertEquals(alexandria, alexMatch.station)
        assertTrue(alexMatch.distanceKm < 2.0)
    }

    @Test
    fun ignoresZeroAndInvalidCoordinatesAndHandlesEmptyList() {
        assertNull(findNearestStation(GeoPoint(30.0, 31.0), emptyList()))
        assertNull(findNearestStation(GeoPoint(30.0, 31.0), listOf(zeroStation)))
        assertNull(findNearestStation(GeoPoint(95.0, 31.0), listOf(cairo)))
    }

    @Test
    fun formatsDistancesInArabicCleanly() {
        assertEquals("أقل من 1 كم", formatDistanceKm(0.42))
        assertEquals("1 كم", formatDistanceKm(1.0))
        assertEquals("2.4 كم", formatDistanceKm(2.38))
    }
}
