package com.enr.trains.feature.search

import com.enr.trains.data.station.SavedStationSelection
import com.enr.trains.data.station.SearchPreferencesStore
import com.enr.trains.data.station.Station
import com.enr.trains.data.station.StationRepository
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.orbitmvi.orbit.test.test
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchViewModelTest {

    private val aswan = Station(500L, "أسوان", "اسوان", "Aswan", 24.099, 32.902)
    private val alexandria = Station(21100L, "الإسكندرية", "الاسكندريه", "Alexandria", 31.193, 29.906)
    private val cairo = Station(19100L, "القاهرة", "القاهره", "Cairo", 30.063, 31.247)
    private val tanta = Station(20200L, "طنطا", "طنطا", "Tanta", 30.786, 31.000)

    private val catalog = listOf(aswan, alexandria, cairo, tanta)

    private class FakeStationRepository(
        var stations: List<Station>,
        var shouldFail: Boolean = false,
    ) : StationRepository {
        override suspend fun getDisplayableStations(): List<Station> {
            if (shouldFail) error("SQLite read error")
            return stations
        }

        override suspend fun getStationById(id: Long): Station? {
            if (shouldFail) error("SQLite read error")
            return stations.firstOrNull { it.id == id }
        }
    }

    private class InMemorySearchPreferencesStore(
        initial: SavedStationSelection = SavedStationSelection(),
    ) : SearchPreferencesStore {
        var current: SavedStationSelection = initial

        override suspend fun loadSelection(): SavedStationSelection = current

        override suspend fun saveSelection(departureStationId: Long?, arrivalStationId: Long?) {
            current = SavedStationSelection(
                departureStationId = departureStationId,
                arrivalStationId = arrivalStationId,
            )
        }
    }

    @Test
    fun firstLaunchDefaultsToCairoAndAlexandria() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val viewModel = SearchViewModel(
            stationRepository = FakeStationRepository(catalog),
            preferencesStore = InMemorySearchPreferencesStore(),
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = SearchState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    departureStation = cairo,
                    arrivalStation = alexandria,
                    loadErrorMessage = null,
                )
            }
        }
    }

    @Test
    fun restoresSavedStationSelectionFromPreferences() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val prefs = InMemorySearchPreferencesStore(
            SavedStationSelection(departureStationId = tanta.id, arrivalStationId = aswan.id),
        )
        val viewModel = SearchViewModel(
            stationRepository = FakeStationRepository(catalog),
            preferencesStore = prefs,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = SearchState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    departureStation = tanta,
                    arrivalStation = aswan,
                    loadErrorMessage = null,
                )
            }
        }
    }

    @Test
    fun loadFailureShowsErrorAndRetryRecovers() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repo = FakeStationRepository(catalog, shouldFail = true)
        val viewModel = SearchViewModel(
            stationRepository = repo,
            preferencesStore = InMemorySearchPreferencesStore(),
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = SearchState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    loadErrorMessage = SearchCopy.ERROR_LOAD_STATIONS,
                )
            }

            repo.shouldFail = false
            containerHost.loadStations()
            expectState {
                copy(
                    isLoadingStations = true,
                    loadErrorMessage = null,
                )
            }
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    departureStation = cairo,
                    arrivalStation = alexandria,
                    loadErrorMessage = null,
                )
            }
        }
    }

    @Test
    fun selectingStationsAndSwappingPersistsChangesAndNavigatesToTimetable() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val prefs = InMemorySearchPreferencesStore()
        val viewModel = SearchViewModel(
            stationRepository = FakeStationRepository(catalog),
            preferencesStore = prefs,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = SearchState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    departureStation = cairo,
                    arrivalStation = alexandria,
                )
            }

            containerHost.openStationPicker(StationSlot.DEPARTURE)
            expectState { copy(activePickerSlot = StationSlot.DEPARTURE) }

            containerHost.selectStation(tanta)
            expectState {
                copy(
                    departureStation = tanta,
                    activePickerSlot = null,
                )
            }
            assertEquals(SavedStationSelection(tanta.id, alexandria.id), prefs.current)

            containerHost.swapStations()
            expectState {
                copy(
                    departureStation = alexandria,
                    arrivalStation = tanta,
                    swapCount = 1,
                )
            }
            assertEquals(SavedStationSelection(alexandria.id, tanta.id), prefs.current)

            containerHost.submitSearch()
            expectSideEffect(
                SearchSideEffect.NavigateToTimetable(
                    departureStationId = alexandria.id,
                    departureStationName = alexandria.arName,
                    arrivalStationId = tanta.id,
                    arrivalStationName = tanta.arName,
                ),
            )
        }
    }

    @Test
    fun swappingWhenOneSlotIsNullPreservesEmptySlot() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val prefs = InMemorySearchPreferencesStore(
            SavedStationSelection(departureStationId = cairo.id, arrivalStationId = null),
        )
        val viewModel = SearchViewModel(
            stationRepository = FakeStationRepository(catalog),
            preferencesStore = prefs,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = SearchState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    departureStation = cairo,
                    arrivalStation = null,
                )
            }

            containerHost.swapStations()
            expectState {
                copy(
                    departureStation = null,
                    arrivalStation = cairo,
                    swapCount = 1,
                )
            }
            assertEquals(SavedStationSelection(null, cairo.id), prefs.current)
        }
    }

    @Test
    fun submitSearchRejectsMissingOrSameStationsWithoutNavigating() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val prefs = InMemorySearchPreferencesStore(
            SavedStationSelection(departureStationId = cairo.id, arrivalStationId = null),
        )
        val viewModel = SearchViewModel(
            stationRepository = FakeStationRepository(catalog),
            preferencesStore = prefs,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = SearchState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    departureStation = cairo,
                    arrivalStation = null,
                )
            }

            containerHost.submitSearch()
            expectState { copy(validationError = SearchValidationError.MISSING_STATIONS) }

            containerHost.openStationPicker(StationSlot.ARRIVAL)
            expectState {
                copy(
                    activePickerSlot = StationSlot.ARRIVAL,
                    validationError = null,
                )
            }

            containerHost.selectStation(cairo)
            expectState {
                copy(
                    arrivalStation = cairo,
                    activePickerSlot = null,
                )
            }

            containerHost.submitSearch()
            expectState { copy(validationError = SearchValidationError.SAME_STATION) }
        }
    }
}
