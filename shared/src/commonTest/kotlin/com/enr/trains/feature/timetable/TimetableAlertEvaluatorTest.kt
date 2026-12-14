package com.enr.trains.feature.timetable

import com.enr.trains.data.timetable.TimetableTrainItem
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TimetableAlertEvaluatorTest {

    private val today = LocalDate(2026, 12, 14) // Monday
    private val tomorrowIso = "2026-12-15"
    private val todayIso = "2026-12-14"

    private fun sampleTrain(
        departureMinute: Int = 540, // 09:00
        runsOnFridays: Boolean = true,
        runsOnHolidays: Boolean = true,
    ) = TimetableTrainItem(
        trainId = 1L,
        trainNumber = "905",
        classId = 5L,
        classArName = "خدمه خاصه",
        departureMinute = departureMinute,
        arrivalMinute = departureMinute + 150,
        durationMinutes = 150,
        intermediateStopCount = 1,
        fullOriginStationName = "القاهرة",
        fullDestinationStationName = "الإسكندرية",
        fullDepartureMinute = departureMinute,
        fullArrivalMinute = departureMinute + 150,
        totalStopCount = 3,
        primaryFareEgp = 115,
        cabinFares = emptyList(),
        nonUrgentNotes = listOf("مباشر"),
        rawInfo = "مباشر",
        runsOnFridays = runsOnFridays,
        runsOnHolidays = runsOnHolidays,
        onlyFridaysHolidays = false,
    )

    @Test
    fun departingInUnderAnHourTodayProducesGreenAlertWithArabicPluralization() {
        val at0 = evaluateTrainAlert(sampleTrain(540), todayIso, today, 540)
        assertEquals(TrainAlertKind.DEPARTING_SOON, at0.kind)
        assertEquals("مغادرة الآن", at0.compactBannerText)
        assertNull(at0.expandedTimeStatusText)

        val at1 = evaluateTrainAlert(sampleTrain(540), todayIso, today, 539)
        assertEquals("مغادرة قريباً (ينطلق بعد دقيقة واحدة)", at1.compactBannerText)

        val at2 = evaluateTrainAlert(sampleTrain(540), todayIso, today, 538)
        assertEquals("مغادرة قريباً (ينطلق بعد دقيقتين)", at2.compactBannerText)

        val at10 = evaluateTrainAlert(sampleTrain(540), todayIso, today, 530)
        assertEquals("مغادرة قريباً (ينطلق بعد 10 دقائق)", at10.compactBannerText)

        val at59 = evaluateTrainAlert(sampleTrain(540), todayIso, today, 481)
        assertEquals(TrainAlertKind.DEPARTING_SOON, at59.kind)
        assertEquals("مغادرة قريباً (ينطلق بعد 59 دقيقة)", at59.compactBannerText)
    }

    @Test
    fun sixtyMinutesOrMoreAwayShowsNoCompactUrgentBannerAndShowsExpandedCountdown() {
        val at60 = evaluateTrainAlert(sampleTrain(540), todayIso, today, 480)
        assertEquals(TrainAlertKind.NONE, at60.kind)
        assertNull(at60.compactBannerText)
        assertEquals("ينطلق بعد 1 س", at60.expandedTimeStatusText)
        assertFalse(at60.isDeparted)

        val departed = evaluateTrainAlert(sampleTrain(540), todayIso, today, 541)
        assertEquals(TrainAlertKind.NONE, departed.kind)
        assertNull(departed.compactBannerText)
        assertEquals("غادر بالفعل", departed.expandedTimeStatusText)
        assertTrue(departed.isDeparted)
    }

    @Test
    fun futureTravelDateSuppressesDepartingSoonButKeepsHolidayRestriction() {
        val regularTomorrow = evaluateTrainAlert(sampleTrain(540), tomorrowIso, today, 520)
        assertEquals(TrainAlertKind.NONE, regularTomorrow.kind)
        assertNull(regularTomorrow.compactBannerText)
        assertNull(regularTomorrow.expandedTimeStatusText)

        val restrictedTomorrow = evaluateTrainAlert(
            sampleTrain(540, runsOnFridays = false, runsOnHolidays = false),
            tomorrowIso,
            today,
            520,
        )
        assertEquals(TrainAlertKind.HOLIDAY_RESTRICTION, restrictedTomorrow.kind)
        assertEquals("لا يعمل الجمع والأجازات", restrictedTomorrow.compactBannerText)
    }

    @Test
    fun departingSoonCombinedWithHolidayRestrictionPreservesBothWarnings() {
        val combined = evaluateTrainAlert(
            sampleTrain(540, runsOnFridays = false, runsOnHolidays = false),
            todayIso,
            today,
            515, // 25 min remaining
        )
        assertEquals(TrainAlertKind.DEPARTING_SOON, combined.kind)
        assertEquals("مغادرة قريباً (ينطلق بعد 25 دقيقة)", combined.compactBannerText)
        assertEquals("لا يعمل الجمع والأجازات", combined.secondaryRestrictionText)
    }
}
