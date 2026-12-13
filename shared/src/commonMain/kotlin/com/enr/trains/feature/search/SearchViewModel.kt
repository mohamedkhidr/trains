package com.enr.trains.feature.search

import androidx.lifecycle.ViewModel
import com.enr.trains.data.station.SearchPreferencesStore
import com.enr.trains.data.station.Station
import com.enr.trains.data.station.StationRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container

class SearchViewModel(
    private val stationRepository: StationRepository,
    private val preferencesStore: SearchPreferencesStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel(), ContainerHost<SearchState, SearchSideEffect> {

    override val container: Container<SearchState, SearchSideEffect> =
        container(
            initialState = SearchState(),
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

    fun openStationPicker(slot: StationSlot) = intent {
        reduce {
            state.copy(
                activePickerSlot = slot,
                validationError = null,
            )
        }
    }

    fun dismissStationPicker() = intent {
        if (state.activePickerSlot == null) return@intent
        reduce {
            state.copy(activePickerSlot = null)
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
                validationError = null,
            )
        }

        persistSelection(newDeparture?.id, newArrival?.id)
    }

    fun swapStations() = intent {
        val newDeparture = state.arrivalStation
        val newArrival = state.departureStation

        reduce {
            state.copy(
                departureStation = newDeparture,
                arrivalStation = newArrival,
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
            else -> {
                if (state.validationError != null) {
                    reduce { state.copy(validationError = null) }
                }
                postSideEffect(
                    SearchSideEffect.NavigateToTimetable(
                        departureStationId = departure.id,
                        departureStationName = departure.arName,
                        arrivalStationId = arrival.id,
                        arrivalStationName = arrival.arName,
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
