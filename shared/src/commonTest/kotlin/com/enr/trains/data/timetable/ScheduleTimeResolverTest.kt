package com.enr.trains.data.timetable

import kotlin.test.Test
import kotlin.test.assertEquals

class ScheduleTimeResolverTest {

    @Test
    fun resolvesStandardAndAnnotatedStopMinutes() {
        assertEquals(540, resolveStopMinute(profile = 3, schedule = 540, note = ""))
        assertEquals(480, resolveStopMinute(profile = 8, schedule = 480, note = "يصل 10:00 م"))
        assertEquals(1335, resolveStopMinute(profile = 6, schedule = 0, note = "يصل 10:15 م"))
        assertEquals(444, resolveStopMinute(profile = 1, schedule = 814, note = "يصل 07:24 ص"))
        assertEquals(5, resolveStopMinute(profile = 1, schedule = 60, note = "يصل 00:05 ص"))
        assertEquals(30, resolveStopMinute(profile = 2, schedule = 90, note = "يصل 12:30 ص"))
        assertEquals(750, resolveStopMinute(profile = 2, schedule = 90, note = "يصل 12:30 م"))
        assertEquals(540, resolveStopMinute(profile = 2, schedule = 540, note = ""))
    }

    @Test
    fun computesDurationWithOvernightWrapAround() {
        assertEquals(150, calculateDurationMinutes(departureMinute = 540, arrivalMinute = 690))
        assertEquals(170, calculateDurationMinutes(departureMinute = 1335, arrivalMinute = 65))
        assertEquals(0, calculateDurationMinutes(departureMinute = 400, arrivalMinute = 400))
    }

    @Test
    fun formatsArabicDurationStopCountAndClockParts() {
        assertEquals("8 د", formatArabicDuration(8))
        assertEquals("2 س", formatArabicDuration(120))
        assertEquals("2 س 30 د", formatArabicDuration(150))

        assertEquals("مباشر", formatArabicStopCount(0))
        assertEquals("محطة واحدة", formatArabicStopCount(1))
        assertEquals("محطتان", formatArabicStopCount(2))
        assertEquals("5 محطات", formatArabicStopCount(5))
        assertEquals("14 محطة", formatArabicStopCount(14))

        assertEquals("09:00" to "ص", formatClockParts(540))
        assertEquals("12:05" to "ص", formatClockParts(5))
        assertEquals("12:30" to "م", formatClockParts(750))
        assertEquals("10:15" to "م", formatClockParts(1335))
    }

    @Test
    fun extractsNonUrgentNotesExcludingPureHolidayRestrictionAndArrivalClock() {
        assertEquals(
            listOf("طريق منوف", "يقوم من كفر داود"),
            extractNonUrgentNotes(
                rawInfo = "طريق منوف",
                departureStopNote = "يقوم من كفر داود",
                arrivalStopNote = "يصل 05:40 ص",
            ),
        )
        assertEquals(
            emptyList(),
            extractNonUrgentNotes(
                rawInfo = "لا يعمل الجمع والاجازات",
                departureStopNote = "يصل 10:15 م",
            ),
        )
    }
}
