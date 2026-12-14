package com.enr.trains.feature.search

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SearchScheduleFiltersTest {

    @Test
    fun formatArabicTravelDateFormatsTodayTomorrowAndOtherDays() {
        val today = LocalDate(2026, 12, 14) // Monday
        val tomorrow = LocalDate(2026, 12, 15) // Tuesday
        val friday = LocalDate(2026, 12, 18) // Friday

        assertEquals("اليوم • 14 ديسمبر", formatArabicTravelDate(today, today))
        assertEquals("غداً • 15 ديسمبر", formatArabicTravelDate(tomorrow, today))
        assertEquals("الجمعة • 18 ديسمبر", formatArabicTravelDate(friday, today))
    }

    @Test
    fun formatArabicMinuteFormatsMidnightNoonAndAmPm() {
        assertEquals("12:00 ص", formatArabicMinute(0))
        assertEquals("06:00 ص", formatArabicMinute(360))
        assertEquals("11:59 ص", formatArabicMinute(719))
        assertEquals("12:00 م", formatArabicMinute(720))
        assertEquals("06:00 م", formatArabicMinute(1080))
        assertEquals("11:59 م", formatArabicMinute(1439))
    }

    @Test
    fun matchesTimeWindowEvaluatesAllMorningEveningAndCustomBounds() {
        assertTrue(matchesTimeWindow(0, TimeOfDayFilter.ALL))
        assertTrue(matchesTimeWindow(1439, TimeOfDayFilter.ALL))

        assertTrue(matchesTimeWindow(0, TimeOfDayFilter.MORNING))
        assertTrue(matchesTimeWindow(719, TimeOfDayFilter.MORNING))
        assertFalse(matchesTimeWindow(720, TimeOfDayFilter.MORNING))

        assertFalse(matchesTimeWindow(719, TimeOfDayFilter.EVENING))
        assertTrue(matchesTimeWindow(720, TimeOfDayFilter.EVENING))
        assertTrue(matchesTimeWindow(1439, TimeOfDayFilter.EVENING))

        assertTrue(matchesTimeWindow(360, TimeOfDayFilter.CUSTOM, 360, 1080))
        assertTrue(matchesTimeWindow(1080, TimeOfDayFilter.CUSTOM, 360, 1080))
        assertFalse(matchesTimeWindow(359, TimeOfDayFilter.CUSTOM, 360, 1080))
        assertFalse(matchesTimeWindow(1081, TimeOfDayFilter.CUSTOM, 360, 1080))
        assertFalse(matchesTimeWindow(600, TimeOfDayFilter.CUSTOM, 1080, 360))
    }

    @Test
    fun matchesHolidayCheckboxFilterRespectsOperatingFlags() {
        // Unchecked -> allows every train
        assertTrue(
            matchesHolidayCheckboxFilter(
                holidayAndFridayOnly = false,
                runsOnFridays = false,
                runsOnHolidays = false,
                onlyFridaysHolidays = false,
            ),
        )

        // Checked -> excludes trains that do not operate on Fridays/holidays
        assertFalse(
            matchesHolidayCheckboxFilter(
                holidayAndFridayOnly = true,
                runsOnFridays = false,
                runsOnHolidays = false,
                onlyFridaysHolidays = false,
            ),
        )
        assertTrue(
            matchesHolidayCheckboxFilter(
                holidayAndFridayOnly = true,
                runsOnFridays = true,
                runsOnHolidays = true,
                onlyFridaysHolidays = false,
            ),
        )
        assertTrue(
            matchesHolidayCheckboxFilter(
                holidayAndFridayOnly = true,
                runsOnFridays = false,
                runsOnHolidays = false,
                onlyFridaysHolidays = true,
            ),
        )
    }
}
