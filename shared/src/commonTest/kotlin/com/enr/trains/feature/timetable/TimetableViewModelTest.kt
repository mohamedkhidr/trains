package com.enr.trains.feature.timetable

import com.enr.trains.data.timetable.CabinFare
import com.enr.trains.data.timetable.TimetableQuery
import com.enr.trains.data.timetable.TimetableRepository
import com.enr.trains.data.timetable.TimetableTrainItem
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.orbitmvi.orbit.test.test
import kotlin.test.Test
import kotlin.test.assertEquals

class TimetableViewModelTest {

    private val train905 = TimetableTrainItem(
        trainId = 109L,
        trainNumber = "905",
        classId = 5L,
        classArName = "خدمه خاصه",
        departureMinute = 540,
        arrivalMinute = 690,
        durationMinutes = 150,
        intermediateStopCount = 1,
        fullOriginStationName = "القاهرة",
        fullDestinationStationName = "الإسكندرية",
        fullDepartureMinute = 540,
        fullArrivalMinute = 690,
        totalStopCount = 3,
        primaryFareEgp = 115,
        cabinFares = listOf(
            CabinFare(5L, "ثانية–مكيفة خاص", 115, true),
            CabinFare(6L, "أولى–مكيفة خاص", 145, true),
        ),
        nonUrgentNotes = listOf("مباشر"),
        rawInfo = "مباشر",
        runsOnFridays = true,
        runsOnHolidays = true,
        onlyFridaysHolidays = false,
    )

    private val train906 = train905.copy(
        trainId = 200L,
        trainNumber = "906",
        fullOriginStationName = "الإسكندرية",
        fullDestinationStationName = "القاهرة",
    )

    private val cairoToAlexQuery = TimetableQuery(
        departureStationId = 19100L,
        departureStationName = "القاهرة",
        arrivalStationId = 21100L,
        arrivalStationName = "الإسكندرية",
        travelDateIso = "2026-12-14",
    )

    private class FakeTimetableRepository(
        var shouldFail: Boolean = false,
        var onQuery: (TimetableQuery) -> List<TimetableTrainItem> = { emptyList() },
    ) : TimetableRepository {
        override suspend fun getTrainsForRoute(query: TimetableQuery): List<TimetableTrainItem> {
            if (shouldFail) error("DB error")
            return onQuery(query)
        }
    }

    private class FakeClockProvider(
        var currentDate: LocalDate = LocalDate(2026, 12, 14),
        var currentMinute: Int = 510, // 08:30 (30 min before 09:00)
    ) : TimetableClockProvider {
        override fun nowDate(): LocalDate = currentDate
        override fun nowMinuteOfDay(): Int = currentMinute
    }

    @Test
    fun loadsTrainsExpandsCollapsesReversesRouteAndNavigatesToDetail() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val clock = FakeClockProvider()
        val repo = FakeTimetableRepository { query ->
            if (query.departureStationId == 19100L) listOf(train905) else listOf(train906)
        }
        val viewModel = TimetableViewModel(
            timetableRepository = repo,
            clockProvider = clock,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = TimetableState()) {
            containerHost.loadTimetable(cairoToAlexQuery)
            expectState {
                copy(
                    departureStationId = 19100L,
                    departureStationName = "القاهرة",
                    arrivalStationId = 21100L,
                    arrivalStationName = "الإسكندرية",
                    travelDateIso = "2026-12-14",
                    isLoading = true,
                    nowDate = clock.currentDate,
                    nowMinuteOfDay = clock.currentMinute,
                )
            }
            expectState {
                val next = copy(
                    isLoading = false,
                    trains = listOf(train905),
                )
                val alert = next.alertFor(train905)
                assertEquals(TrainAlertKind.DEPARTING_SOON, alert.kind)
                assertEquals("مغادرة قريباً (ينطلق بعد 30 دقيقة)", alert.compactBannerText)
                next
            }

            // Refresh when clock unchanged is a no-op; advancing clock updates countdown
            containerHost.refreshLiveAlerts()
            clock.currentMinute = 525 // 15 min before 09:00
            containerHost.refreshLiveAlerts()
            expectState {
                val next = copy(nowMinuteOfDay = 525)
                assertEquals(
                    "مغادرة قريباً (ينطلق بعد 15 دقيقة)",
                    next.alertFor(train905).compactBannerText,
                )
                next
            }

            // Expand card on tap, then collapse on second tap
            containerHost.toggleCardExpanded(train905.trainId)
            expectState { copy(expandedTrainIds = setOf(train905.trainId)) }

            containerHost.toggleCardExpanded(train905.trainId)
            expectState { copy(expandedTrainIds = emptySet()) }

            // Open train detail
            containerHost.openTrainDetail(train905)
            expectSideEffect(
                TimetableSideEffect.NavigateToTrainDetail(
                    trainId = train905.trainId,
                    trainNumber = train905.trainNumber,
                    classArName = train905.classArName,
                    originStationName = train905.fullOriginStationName,
                    destinationStationName = train905.fullDestinationStationName,
                    departureMinute = train905.fullDepartureMinute,
                    arrivalMinute = train905.fullArrivalMinute,
                    stopCount = train905.totalStopCount,
                    info = train905.rawInfo,
                    runsOnFridays = train905.runsOnFridays,
                    runsOnHolidays = train905.runsOnHolidays,
                    onlyFridaysHolidays = train905.onlyFridaysHolidays,
                ),
            )

            // Reverse route swaps stations and reloads opposite trains
            containerHost.reverseRoute()
            expectState {
                copy(
                    departureStationId = 21100L,
                    departureStationName = "الإسكندرية",
                    arrivalStationId = 19100L,
                    arrivalStationName = "القاهرة",
                    isLoading = true,
                    trains = emptyList(),
                    expandedTrainIds = emptySet(),
                    swapCount = 1,
                )
            }
            expectState {
                copy(
                    isLoading = false,
                    trains = listOf(train906),
                )
            }

            containerHost.navigateBack()
            expectSideEffect(TimetableSideEffect.NavigateBack)
        }
    }

    @Test
    fun loadErrorDisplaysArabicMessageAndRetryRecovers() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val clock = FakeClockProvider()
        val repo = FakeTimetableRepository(shouldFail = true) { listOf(train905) }
        val viewModel = TimetableViewModel(
            timetableRepository = repo,
            clockProvider = clock,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = TimetableState()) {
            containerHost.loadTimetable(cairoToAlexQuery)
            expectState {
                copy(
                    departureStationId = 19100L,
                    departureStationName = "القاهرة",
                    arrivalStationId = 21100L,
                    arrivalStationName = "الإسكندرية",
                    travelDateIso = "2026-12-14",
                    isLoading = true,
                    nowDate = clock.currentDate,
                    nowMinuteOfDay = clock.currentMinute,
                )
            }
            expectState {
                copy(
                    isLoading = false,
                    trains = emptyList(),
                    errorMessage = TimetableCopy.ERROR_LOAD_TIMETABLE,
                )
            }

            repo.shouldFail = false
            containerHost.retry()
            expectState { copy(isLoading = true, errorMessage = null) }
            expectState { copy(isLoading = false, trains = listOf(train905)) }
        }
    }
}
