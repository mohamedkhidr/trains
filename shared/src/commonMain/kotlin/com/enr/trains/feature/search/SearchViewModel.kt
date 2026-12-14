package com.enr.trains.feature.search

import androidx.lifecycle.ViewModel
import com.enr.trains.data.station.SearchPreferencesStore
import com.enr.trains.data.station.Station
import com.enr.trains.data.station.StationRepository
import com.enr.trains.data.station.findNearestStation
import com.enr.trains.data.trainclass.TrainClassRepository
import com.enr.trains.platform.location.LocationProvider
import com.enr.trains.platform.location.LocationResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container

class SearchViewModel(
    private val stationRepository: StationRepository,
    private val trainClassRepository: TrainClassRepository,
    private val preferencesStore: SearchPreferencesStore,
    private val locationProvider: LocationProvider,
    private val dateProvider: SearchDateProvider = SystemSearchDateProvider(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel(), ContainerHost<SearchState, SearchSideEffect> {

    private val initialToday: LocalDate = dateProvider.today()

    override val container: Container<SearchState, SearchSideEffect> =
        container(
            initialState = SearchState(
                todayDate = initialToday,
                travelDate = initialToday,
            ),
            onCreate = { loadStations() },
        )

    fun loadStations() = intent {
        if (!state.isLoadingStations || state.loadErrorMessage != null) {
            reduce {
                state.copy(
                    isLoadingStations = true,
                    loadErrorMessage = null,
                )
            }
        }
        try {
            val stations = withContext(ioDispatcher) {
                stationRepository.getDisplayableStations()
            }
            if (stations.isEmpty()) {
                error("No displayable stations found in catalog")
            }

            val trainClasses = withContext(ioDispatcher) {
                trainClassRepository.getAllClasses()
            }

            val savedSelection = withContext(ioDispatcher) {
                preferencesStore.loadSelection()
            }

            val stationsById = stations.associateBy { it.id }
            val hasSavedIds = savedSelection.departureStationId != null ||
                savedSelection.arrivalStationId != null

            val savedDeparture = savedSelection.departureStationId?.let { stationsById[it] }
            val savedArrival = savedSelection.arrivalStationId?.let { stationsById[it] }

            val defaultDeparture = stationsById[DEFAULT_DEPARTURE_STATION_ID] ?: stations.firstOrNull()
            val defaultArrival = stationsById[DEFAULT_ARRIVAL_STATION_ID]
                ?: stations.firstOrNull { it.id != defaultDeparture?.id }

            val (departure, arrival) = if (hasSavedIds && (savedDeparture != null || savedArrival != null)) {
                savedDeparture to savedArrival
            } else {
                defaultDeparture to defaultArrival
            }

            reduce {
                state.copy(
                    isLoadingStations = false,
                    stations = stations,
                    trainClasses = trainClasses,
                    departureStation = departure,
                    arrivalStation = arrival,
                    loadErrorMessage = null,
                )
            }
        } catch (_: Throwable) {
            reduce {
                state.copy(
                    isLoadingStations = false,
                    loadErrorMessage = SearchCopy.ERROR_LOAD_STATIONS,
                )
            }
        }
    }

    fun requestNearestStation() = intent {
        if (state.isLocatingNearestStation || state.stations.isEmpty()) return@intent

        reduce {
            state.copy(
                isLocatingNearestStation = true,
                locationErrorMessage = null,
                validationError = null,
            )
        }

        val locationResult = try {
            withContext(ioDispatcher) {
                locationProvider.getCurrentLocation()
            }
        } catch (_: Throwable) {
            LocationResult.Unavailable
        }

        when (locationResult) {
            is LocationResult.Success -> {
                val match = findNearestStation(locationResult.location, state.stations)
                if (match != null) {
                    val arrivalId = state.arrivalStation?.id
                    reduce {
                        state.copy(
                            departureStation = match.station,
                            isLocatingNearestStation = false,
                            nearestStationDistanceKm = match.distanceKm,
                            locationErrorMessage = null,
                            validationError = null,
                        )
                    }
                    persistSelection(match.station.id, arrivalId)
                } else {
                    reduce {
                        state.copy(
                            isLocatingNearestStation = false,
                            locationErrorMessage = SearchCopy.ERROR_LOCATION_UNAVAILABLE,
                        )
                    }
                }
            }

            LocationResult.PermissionDenied -> {
                reduce {
                    state.copy(
                        isLocatingNearestStation = false,
                        locationErrorMessage = SearchCopy.ERROR_LOCATION_PERMISSION,
                    )
                }
            }

            LocationResult.LocationDisabled -> {
                reduce {
                    state.copy(
                        isLocatingNearestStation = false,
                        locationErrorMessage = SearchCopy.ERROR_LOCATION_DISABLED,
                    )
                }
            }

            LocationResult.Unavailable -> {
                reduce {
                    state.copy(
                        isLocatingNearestStation = false,
                        locationErrorMessage = SearchCopy.ERROR_LOCATION_UNAVAILABLE,
                    )
                }
            }
        }
    }

    fun onLocationPermissionDenied() = intent {
        reduce {
            state.copy(
                isLocatingNearestStation = false,
                locationErrorMessage = SearchCopy.ERROR_LOCATION_PERMISSION,
            )
        }
    }

    fun openStationPicker(slot: StationSlot) = intent {
        reduce {
            state.copy(
                activePickerSlot = slot,
                stationSearchQuery = "",
                validationError = null,
                locationErrorMessage = null,
            )
        }
    }

    fun dismissStationPicker() = intent {
        if (state.activePickerSlot == null && state.stationSearchQuery.isEmpty()) return@intent
        reduce {
            state.copy(
                activePickerSlot = null,
                stationSearchQuery = "",
            )
        }
    }

    fun updateStationQuery(query: String) = intent {
        if (state.stationSearchQuery == query) return@intent
        reduce {
            state.copy(stationSearchQuery = query)
        }
    }

    fun clearStationQuery() = intent {
        if (state.stationSearchQuery.isEmpty()) return@intent
        reduce {
            state.copy(stationSearchQuery = "")
        }
    }

    fun selectStation(station: Station) = intent {
        val slot = state.activePickerSlot ?: return@intent
        val newDeparture = if (slot == StationSlot.DEPARTURE) station else state.departureStation
        val newArrival = if (slot == StationSlot.ARRIVAL) station else state.arrivalStation

        reduce {
            state.copy(
                departureStation = newDeparture,
                arrivalStation = newArrival,
                activePickerSlot = null,
                stationSearchQuery = "",
                nearestStationDistanceKm = if (slot == StationSlot.DEPARTURE) null else state.nearestStationDistanceKm,
                locationErrorMessage = null,
                validationError = null,
            )
        }

        persistSelection(newDeparture?.id, newArrival?.id)
    }

    fun openClassModal() = intent {
        val initialDraft = if (state.selectedClassIds.isEmpty()) {
            state.trainClasses.map { it.id }.toSet()
        } else {
            state.selectedClassIds
        }
        reduce {
            state.copy(
                isClassModalOpen = true,
                draftSelectedClassIds = initialDraft,
                validationError = null,
            )
        }
    }

    fun dismissClassModal() = intent {
        if (!state.isClassModalOpen) return@intent
        reduce {
            state.copy(isClassModalOpen = false)
        }
    }

    fun toggleClassSelection(classId: Long) = intent {
        val updated = if (classId in state.draftSelectedClassIds) {
            state.draftSelectedClassIds - classId
        } else {
            state.draftSelectedClassIds + classId
        }
        reduce {
            state.copy(draftSelectedClassIds = updated)
        }
    }

    fun toggleAllClasses() = intent {
        if (state.trainClasses.isEmpty()) return@intent
        val allIds = state.trainClasses.map { it.id }.toSet()
        val updated = if (state.draftSelectedClassIds.size == allIds.size) {
            emptySet()
        } else {
            allIds
        }
        reduce {
            state.copy(draftSelectedClassIds = updated)
        }
    }

    fun applyClassSelection() = intent {
        if (state.draftSelectedClassIds.isEmpty()) return@intent
        val allIdsCount = state.trainClasses.size
        val committed = if (allIdsCount > 0 && state.draftSelectedClassIds.size >= allIdsCount) {
            emptySet()
        } else {
            state.draftSelectedClassIds
        }
        reduce {
            state.copy(
                selectedClassIds = committed,
                isClassModalOpen = false,
            )
        }
    }

    fun openDatePicker() = intent {
        reduce {
            state.copy(
                isDatePickerOpen = true,
                validationError = null,
            )
        }
    }

    fun dismissDatePicker() = intent {
        if (!state.isDatePickerOpen) return@intent
        reduce {
            state.copy(isDatePickerOpen = false)
        }
    }

    fun selectTravelDate(date: LocalDate) = intent {
        val minDate = state.todayDate ?: initialToday
        if (date < minDate) return@intent
        reduce {
            state.copy(
                travelDate = date,
                isDatePickerOpen = false,
                validationError = null,
            )
        }
    }

    fun selectTimeOfDay(filter: TimeOfDayFilter) = intent {
        if (state.timeOfDayFilter == filter && state.validationError == null) return@intent
        reduce {
            state.copy(
                timeOfDayFilter = filter,
                validationError = null,
            )
        }
    }

    fun updateCustomTimeRange(startMinute: Int, endMinute: Int) = intent {
        val clampedStart = startMinute.coerceIn(0, MAX_MINUTE_OF_DAY)
        val clampedEnd = endMinute.coerceIn(0, MAX_MINUTE_OF_DAY)
        reduce {
            state.copy(
                customStartMinute = clampedStart,
                customEndMinute = clampedEnd,
                validationError = null,
            )
        }
    }

    fun adjustCustomStartHour(deltaHours: Int) = intent {
        val updated = (state.customStartMinute + deltaHours * 60).coerceIn(0, 23 * 60)
        if (updated == state.customStartMinute) return@intent
        reduce {
            state.copy(
                customStartMinute = updated,
                validationError = null,
            )
        }
    }

    fun adjustCustomEndHour(deltaHours: Int) = intent {
        val updated = (state.customEndMinute + deltaHours * 60).coerceIn(0, MAX_MINUTE_OF_DAY)
        if (updated == state.customEndMinute) return@intent
        reduce {
            state.copy(
                customEndMinute = updated,
                validationError = null,
            )
        }
    }

    fun toggleHolidayAndFridayOnly() = intent {
        reduce {
            state.copy(holidayAndFridayOnly = !state.holidayAndFridayOnly)
        }
    }

    fun swapStations() = intent {
        val newDeparture = state.arrivalStation
        val newArrival = state.departureStation

        reduce {
            state.copy(
                departureStation = newDeparture,
                arrivalStation = newArrival,
                nearestStationDistanceKm = null,
                locationErrorMessage = null,
                swapCount = state.swapCount + 1,
                validationError = null,
            )
        }

        persistSelection(newDeparture?.id, newArrival?.id)
    }

    fun submitSearch() = intent {
        val departure = state.departureStation
        val arrival = state.arrivalStation

        when {
            departure == null || arrival == null -> {
                reduce {
                    state.copy(validationError = SearchValidationError.MISSING_STATIONS)
                }
            }
            departure.id == arrival.id -> {
                reduce {
                    state.copy(validationError = SearchValidationError.SAME_STATION)
                }
            }
            state.timeOfDayFilter == TimeOfDayFilter.CUSTOM &&
                state.customEndMinute < state.customStartMinute -> {
                reduce {
                    state.copy(validationError = SearchValidationError.INVALID_CUSTOM_TIME_RANGE)
                }
            }
            else -> {
                if (state.validationError != null || state.locationErrorMessage != null) {
                    reduce { state.copy(validationError = null, locationErrorMessage = null) }
                }
                val resolvedDate = state.travelDate ?: state.todayDate ?: initialToday
                postSideEffect(
                    SearchSideEffect.NavigateToTimetable(
                        departureStationId = departure.id,
                        departureStationName = departure.arName,
                        arrivalStationId = arrival.id,
                        arrivalStationName = arrival.arName,
                        selectedClassIds = state.selectedClassIds.sorted(),
                        travelDateIso = resolvedDate.toString(),
                        timeOfDayFilter = state.timeOfDayFilter,
                        customStartMinute = state.customStartMinute,
                        customEndMinute = state.customEndMinute,
                        holidayAndFridayOnly = state.holidayAndFridayOnly,
                    ),
                )
            }
        }
    }

    private suspend fun persistSelection(departureId: Long?, arrivalId: Long?) {
        runCatching {
            withContext(ioDispatcher) {
                preferencesStore.saveSelection(
                    departureStationId = departureId,
                    arrivalStationId = arrivalId,
                )
            }
        }
    }

    companion object {
        const val DEFAULT_DEPARTURE_STATION_ID = 19100L
        const val DEFAULT_ARRIVAL_STATION_ID = 21100L
    }
}
