package com.enr.trains.data.timetable

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FareCalculatorTest {

    private val profilesMeta = mapOf(
        5L to FareProfileMeta(5L, "ثانية–مكيفة خاص/اسباني مطور", 5.0),
        6L to FareProfileMeta(6L, "أولى–مكيفة خاص/اسباني مطور", 5.0),
        11L to FareProfileMeta(11L, "محسنة", 1.0),
    )

    private val coeffsByProfile = mapOf(
        5L to listOf(
            FareCoeffTier(intervalDistanceKm = 204.0, a = 42.957856, b = 0.297072),
            FareCoeffTier(intervalDistanceKm = 196.0, a = 57.575708, b = 0.228569),
        ),
        11L to listOf(
            FareCoeffTier(intervalDistanceKm = 200.0, a = 4.0, b = 0.1),
        ),
    )

    @Test
    fun parsesCommaSeparatedProfileIdsDeduplicated() {
        assertEquals(listOf(5L, 6L), parseProfileIds("5,6"))
        assertEquals(listOf(10L), parseProfileIds(" 10 , 10 "))
        assertTrue(parseProfileIds("").isEmpty())
    }

    @Test
    fun prefersVerifiedSurePriceOverDistanceFallback() {
        val fares = calculateCabinFares(
            profileIds = listOf(6L, 5L),
            surePricesByProfile = mapOf(5L to 115.0, 6L to 145.0),
            distanceKm = 204.68,
            profilesMeta = profilesMeta,
            coeffsByProfile = coeffsByProfile,
        )

        assertEquals(2, fares.size)
        assertEquals(115, fares[0].priceEgp)
        assertTrue(fares[0].isVerified)
        assertEquals(145, fares[1].priceEgp)
        assertTrue(fares[1].isVerified)
    }

    @Test
    fun calculatesPiecewiseDistanceFareWithRoundingWhenSurePriceMissing() {
        val fares = calculateCabinFares(
            profileIds = listOf(5L, 11L),
            surePricesByProfile = emptyMap(),
            distanceKm = 204.68,
            profilesMeta = profilesMeta,
            coeffsByProfile = coeffsByProfile,
        )

        assertEquals(2, fares.size)
        // Profile 11: 4.0 + 0.1 * 204.68 = 24.468 -> rounded step 1 = 24
        assertEquals(11L, fares[0].profileId)
        assertEquals(24, fares[0].priceEgp)
        assertFalse(fares[0].isVerified)

        // Profile 5 tier 2 (204..400): 57.575708 + 0.228569 * 204.68 = 104.359 -> rounded step 5 = 105
        assertEquals(5L, fares[1].profileId)
        assertEquals(105, fares[1].priceEgp)
        assertFalse(fares[1].isVerified)
    }
}
