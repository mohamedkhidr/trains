package com.enr.trains.feature.timetable

import androidx.lifecycle.ViewModel
import com.enr.trains.data.timetable.TimetableQuery
import com.enr.trains.data.timetable.TimetableRepository
import com.enr.trains.data.timetable.TimetableTrainItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container

class TimetableViewModel(
    private val timetableRepository: TimetableRepository,
    private val clockProvider: TimetableClockProvider = SystemTimetableClockProvider(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel(), ContainerHost<TimetableState, TimetableSideEffect> {

    private var hasLoadedOnce = false

    override val container: Container<TimetableState, TimetableSideEffect> =
        container(initialState = TimetableState())

    fun loadTimetable(query: TimetableQuery, forceReload: Boolean = false) = intent {
        if (!forceReload && hasLoadedOnce && state.toQuery() == query && state.errorMessage == null) {
            return@intent
        }
        hasLoadedOnce = true
        reduce {
            state.copy(
                departureStationId = query.departureStationId,
                departureStationName = query.departureStationName,
                arrivalStationId = query.arrivalStationId,
                arrivalStationName = query.arrivalStationName,
                selectedClassIds = query.selectedClassIds,
                travelDateIso = query.travelDateIso,
                timeOfDayFilter = query.timeOfDayFilter,
                customStartMinute = query.customStartMinute,
                customEndMinute = query.customEndMinute,
                holidayAndFridayOnly = query.holidayAndFridayOnly,
                isLoading = true,
                expandedTrainIds = emptySet(),
                nowDate = clockProvider.nowDate(),
                nowMinuteOfDay = clockProvider.nowMinuteOfDay(),
                errorMessage = null,
            )
        }
        fetchTrains(query)
    }

    fun refreshLiveAlerts() = intent {
        val currentDate = clockProvider.nowDate()
        val currentMinute = clockProvider.nowMinuteOfDay()
        if (state.nowDate == currentDate && state.nowMinuteOfDay == currentMinute) return@intent
        reduce {
            state.copy(
                nowDate = currentDate,
                nowMinuteOfDay = currentMinute,
            )
        }
    }

    fun retry() = intent {
        val query = state.toQuery()
        if (query.departureStationId == 0L || query.arrivalStationId == 0L) return@intent
        reduce {
            state.copy(
                isLoading = true,
                nowDate = clockProvider.nowDate(),
                nowMinuteOfDay = clockProvider.nowMinuteOfDay(),
                errorMessage = null,
            )
        }
        fetchTrains(query)
    }

    fun reverseRoute() = intent {
        if (state.departureStationId == 0L || state.arrivalStationId == 0L) return@intent
        val reversedQuery = state.toQuery().copy(
            departureStationId = state.arrivalStationId,
            departureStationName = state.arrivalStationName,
            arrivalStationId = state.departureStationId,
            arrivalStationName = state.departureStationName,
        )
        reduce {
            state.copy(
                departureStationId = reversedQuery.departureStationId,
                departureStationName = reversedQuery.departureStationName,
                arrivalStationId = reversedQuery.arrivalStationId,
                arrivalStationName = reversedQuery.arrivalStationName,
                isLoading = true,
                trains = emptyList(),
                expandedTrainIds = emptySet(),
                swapCount = state.swapCount + 1,
                nowDate = clockProvider.nowDate(),
                nowMinuteOfDay = clockProvider.nowMinuteOfDay(),
                errorMessage = null,
            )
        }
        fetchTrains(reversedQuery)
    }

    fun toggleCardExpanded(trainId: Long) = intent {
        val updated = if (trainId in state.expandedTrainIds) {
            state.expandedTrainIds - trainId
        } else {
            state.expandedTrainIds + trainId
        }
        reduce {
            state.copy(expandedTrainIds = updated)
        }
    }

    fun openTrainDetail(item: TimetableTrainItem) = intent {
        postSideEffect(
            TimetableSideEffect.NavigateToTrainDetail(
                trainId = item.trainId,
                trainNumber = item.trainNumber,
                classArName = item.classArName,
                originStationName = item.fullOriginStationName,
                destinationStationName = item.fullDestinationStationName,
                departureMinute = item.fullDepartureMinute,
                arrivalMinute = item.fullArrivalMinute,
                stopCount = item.totalStopCount,
                info = item.rawInfo,
                runsOnFridays = item.runsOnFridays,
                runsOnHolidays = item.runsOnHolidays,
                onlyFridaysHolidays = item.onlyFridaysHolidays,
            ),
        )
    }

    fun navigateBack() = intent {
        postSideEffect(TimetableSideEffect.NavigateBack)
    }

    private suspend fun org.orbitmvi.orbit.syntax.Syntax<TimetableState, TimetableSideEffect>.fetchTrains(
        query: TimetableQuery,
    ) {
        try {
            val trains = withContext(ioDispatcher) {
                timetableRepository.getTrainsForRoute(query)
            }
            reduce {
                state.copy(
                    isLoading = false,
                    trains = trains,
                    errorMessage = null,
                )
            }
        } catch (_: Throwable) {
            reduce {
                state.copy(
                    isLoading = false,
                    trains = emptyList(),
                    errorMessage = TimetableCopy.ERROR_LOAD_TIMETABLE,
                )
            }
        }
    }
}
