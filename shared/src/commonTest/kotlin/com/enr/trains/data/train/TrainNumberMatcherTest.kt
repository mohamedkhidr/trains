package com.enr.trains.data.train

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TrainNumberMatcherTest {

    private fun train(id: Long, number: String) = TrainSummary(
        id = id,
        trainNumber = number,
        classId = 5L,
        classArName = "خدمه خاصه",
        originStationName = "القاهرة",
        destinationStationName = "الإسكندرية",
        departureMinute = 480,
        arrivalMinute = 660,
        stopCount = 10,
        info = "",
        runsOnFridays = true,
        runsOnHolidays = true,
        onlyFridaysHolidays = false,
    )

    private val catalog = listOf(
        train(1L, "89"),
        train(2L, "981"),
        train(3L, "989"),
        train(4L, "2007"),
        train(5L, "713_701"),
        train(6L, "1989"),
    )

    @Test
    fun normalizesArabicIndicAndExtendedDigitsAndSeparators() {
        assertEquals("989", normalizeTrainNumberQuery("٩٨٩"))
        assertEquals("2007", normalizeTrainNumberQuery("  ٢٠٠٧ "))
        assertEquals("713_701", normalizeTrainNumberQuery("713-701"))
        assertEquals("713_701", normalizeTrainNumberQuery("٧١٣/٧٠١"))
        assertEquals("", normalizeTrainNumberQuery("   "))
    }

    @Test
    fun ranksExactCompoundPrefixAndSubstringMatches() {
        val exact = filterTrainsByNumber(catalog, "٩٨٩")
        assertEquals(listOf("989", "1989"), exact.map { it.trainNumber })

        val compoundFirstSegment = filterTrainsByNumber(catalog, "713")
        assertEquals(listOf("713_701"), compoundFirstSegment.map { it.trainNumber })

        val compoundSecondSegment = filterTrainsByNumber(catalog, "٧٠١")
        assertEquals(listOf("713_701"), compoundSecondSegment.map { it.trainNumber })

        val prefix = filterTrainsByNumber(catalog, "98")
        assertEquals(listOf("981", "989", "1989"), prefix.map { it.trainNumber })
    }

    @Test
    fun emptyOrUnknownQueryReturnsEmptyList() {
        assertTrue(filterTrainsByNumber(catalog, "").isEmpty())
        assertTrue(filterTrainsByNumber(catalog, "99999").isEmpty())
    }
}
