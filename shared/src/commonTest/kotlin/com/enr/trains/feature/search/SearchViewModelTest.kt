package com.enr.trains.feature.search

import com.enr.trains.data.station.GeoPoint
import com.enr.trains.data.station.SavedStationSelection
import com.enr.trains.data.station.SearchPreferencesStore
import com.enr.trains.data.station.Station
import com.enr.trains.data.station.StationRepository
import com.enr.trains.data.trainclass.TrainClass
import com.enr.trains.data.trainclass.TrainClassRepository
import com.enr.trains.platform.location.LocationProvider
import com.enr.trains.platform.location.LocationResult
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.orbitmvi.orbit.test.test
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SearchViewModelTest {

    private val fixedToday = LocalDate(2026, 12, 14) // Monday
    private val fixedDateProvider = object : SearchDateProvider {
        override fun today(): LocalDate = fixedToday
    }

    private fun baseInitialState() = SearchState(
        todayDate = fixedToday,
        travelDate = fixedToday,
    )

    private val aswan = Station(500L, "أسوان", "اسوان", "Aswan", 24.099, 32.902)
    private val alexandria = Station(21100L, "الإسكندرية", "الاسكندريه", "Alexandria", 31.193, 29.906)
    private val cairo = Station(19100L, "القاهرة", "القاهره", "Cairo", 30.063, 31.247)
    private val tanta = Station(20200L, "طنطا", "طنطا", "Tanta", 30.786, 31.000)

    private val catalog = listOf(aswan, alexandria, cairo, tanta)

    private val acClass = TrainClass(3L, "مكيف", "Air Conditioned")
    private val vipClass = TrainClass(5L, "خدمه خاصه", "VIP")
    private val talgoClass = TrainClass(11L, "تالجو", "Talgo")
    private val classCatalog = listOf(acClass, vipClass, talgoClass)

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

    private class FakeTrainClassRepository(
        var classes: List<TrainClass>,
        var shouldFail: Boolean = false,
    ) : TrainClassRepository {
        override suspend fun getAllClasses(): List<TrainClass> {
            if (shouldFail) error("SQLite class read error")
            return classes
        }
    }

    private class FakeLocationProvider(
        var nextResult: LocationResult = LocationResult.Unavailable,
    ) : LocationProvider {
        override suspend fun getCurrentLocation(): LocationResult = nextResult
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
    fun firstLaunchDefaultsToTodayCairoAlexandriaAndLoadsTrainClasses() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val viewModel = SearchViewModel(
            stationRepository = FakeStationRepository(catalog),
            trainClassRepository = FakeTrainClassRepository(classCatalog),
            preferencesStore = InMemorySearchPreferencesStore(),
            locationProvider = FakeLocationProvider(),
            dateProvider = fixedDateProvider,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = baseInitialState()) {
            runOnCreate()
            expectState {
                val expected = copy(
                    isLoadingStations = false,
                    stations = catalog,
                    trainClasses = classCatalog,
                    departureStation = cairo,
                    arrivalStation = alexandria,
                    loadErrorMessage = null,
                )
                assertEquals("اليوم • 14 ديسمبر", expected.formattedTravelDate)
                expected
            }
        }
    }

    @Test
    fun nearestStationGpsSuccessPersistsAndClearsOnManualPickOrSwap() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val prefs = InMemorySearchPreferencesStore()
        val locationProvider = FakeLocationProvider(
            nextResult = LocationResult.Success(GeoPoint(lat = 30.786, lng = 31.000)), // exact Tanta
        )
        val viewModel = SearchViewModel(
            stationRepository = FakeStationRepository(catalog),
            trainClassRepository = FakeTrainClassRepository(classCatalog),
            preferencesStore = prefs,
            locationProvider = locationProvider,
            dateProvider = fixedDateProvider,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = baseInitialState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    trainClasses = classCatalog,
                    departureStation = cairo,
                    arrivalStation = alexandria,
                )
            }

            containerHost.requestNearestStation()
            expectState { copy(isLocatingNearestStation = true) }
            expectState {
                val expected = copy(
                    departureStation = tanta,
                    isLocatingNearestStation = false,
                    nearestStationDistanceKm = 0.0,
                    locationErrorMessage = null,
                )
                assertNotNull(expected.nearestStationBannerText)
                assertTrue(expected.nearestStationBannerText!!.contains("طنطا"))
                expected
            }
            assertEquals(SavedStationSelection(tanta.id, alexandria.id), prefs.current)

            // Swapping clears GPS confirmation distance
            containerHost.swapStations()
            expectState {
                copy(
                    departureStation = alexandria,
                    arrivalStation = tanta,
                    nearestStationDistanceKm = null,
                    swapCount = 1,
                )
            }
        }
    }

    @Test
    fun nearestStationGpsErrorsDisplayClearArabicGuidance() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val locationProvider = FakeLocationProvider(LocationResult.PermissionDenied)
        val viewModel = SearchViewModel(
            stationRepository = FakeStationRepository(catalog),
            trainClassRepository = FakeTrainClassRepository(classCatalog),
            preferencesStore = InMemorySearchPreferencesStore(),
            locationProvider = locationProvider,
            dateProvider = fixedDateProvider,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = baseInitialState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    trainClasses = classCatalog,
                    departureStation = cairo,
                    arrivalStation = alexandria,
                )
            }

            containerHost.onLocationPermissionDenied()
            expectState { copy(locationErrorMessage = SearchCopy.ERROR_LOCATION_PERMISSION) }

            locationProvider.nextResult = LocationResult.LocationDisabled
            containerHost.requestNearestStation()
            expectState { copy(isLocatingNearestStation = true, locationErrorMessage = null) }
            expectState {
                copy(
                    isLocatingNearestStation = false,
                    locationErrorMessage = SearchCopy.ERROR_LOCATION_DISABLED,
                )
            }

            locationProvider.nextResult = LocationResult.Unavailable
            containerHost.requestNearestStation()
            expectState { copy(isLocatingNearestStation = true, locationErrorMessage = null) }
            expectState {
                copy(
                    isLocatingNearestStation = false,
                    locationErrorMessage = SearchCopy.ERROR_LOCATION_UNAVAILABLE,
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
            trainClassRepository = FakeTrainClassRepository(classCatalog),
            preferencesStore = prefs,
            locationProvider = FakeLocationProvider(),
            dateProvider = fixedDateProvider,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = baseInitialState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    trainClasses = classCatalog,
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
            trainClassRepository = FakeTrainClassRepository(classCatalog),
            preferencesStore = InMemorySearchPreferencesStore(),
            locationProvider = FakeLocationProvider(),
            dateProvider = fixedDateProvider,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = baseInitialState()) {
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
                    trainClasses = classCatalog,
                    departureStation = cairo,
                    arrivalStation = alexandria,
                    loadErrorMessage = null,
                )
            }
        }
    }

    @Test
    fun stationSearchFiltersByNormalizedArabicAndResetsOnSelectOrDismiss() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val viewModel = SearchViewModel(
            stationRepository = FakeStationRepository(catalog),
            trainClassRepository = FakeTrainClassRepository(classCatalog),
            preferencesStore = InMemorySearchPreferencesStore(),
            locationProvider = FakeLocationProvider(),
            dateProvider = fixedDateProvider,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = baseInitialState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    trainClasses = classCatalog,
                    departureStation = cairo,
                    arrivalStation = alexandria,
                )
            }

            containerHost.openStationPicker(StationSlot.DEPARTURE)
            expectState { copy(activePickerSlot = StationSlot.DEPARTURE, stationSearchQuery = "") }

            containerHost.updateStationQuery("اسوان")
            expectState {
                val next = copy(stationSearchQuery = "اسوان")
                assertEquals(listOf(aswan), next.filteredStations)
                next
            }

            containerHost.clearStationQuery()
            expectState {
                val next = copy(stationSearchQuery = "")
                assertEquals(catalog, next.filteredStations)
                next
            }

            containerHost.updateStationQuery("الاسكندرية")
            expectState {
                val next = copy(stationSearchQuery = "الاسكندرية")
                assertEquals(listOf(alexandria), next.filteredStations)
                next
            }

            containerHost.dismissStationPicker()
            expectState { copy(activePickerSlot = null, stationSearchQuery = "") }

            containerHost.openStationPicker(StationSlot.ARRIVAL)
            expectState { copy(activePickerSlot = StationSlot.ARRIVAL, stationSearchQuery = "") }

            containerHost.updateStationQuery("tanta")
            expectState {
                val next = copy(stationSearchQuery = "tanta")
                assertEquals(listOf(tanta), next.filteredStations)
                next
            }

            containerHost.selectStation(tanta)
            expectState {
                copy(
                    arrivalStation = tanta,
                    activePickerSlot = null,
                    stationSearchQuery = "",
                )
            }
        }
    }

    @Test
    fun dateTimeOfDayAndHolidayFiltersValidateAndForwardToTimetable() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val viewModel = SearchViewModel(
            stationRepository = FakeStationRepository(catalog),
            trainClassRepository = FakeTrainClassRepository(classCatalog),
            preferencesStore = InMemorySearchPreferencesStore(),
            locationProvider = FakeLocationProvider(),
            dateProvider = fixedDateProvider,
            ioDispatcher = dispatcher,
        )

        val pastDate = LocalDate(2026, 12, 13)
        val fridayDate = LocalDate(2026, 12, 18)

        viewModel.test(this, initialState = baseInitialState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    trainClasses = classCatalog,
                    departureStation = cairo,
                    arrivalStation = alexandria,
                )
            }

            containerHost.openDatePicker()
            expectState { copy(isDatePickerOpen = true) }

            containerHost.selectTravelDate(pastDate)
            containerHost.selectTravelDate(fridayDate)
            expectState {
                val next = copy(travelDate = fridayDate, isDatePickerOpen = false)
                assertEquals("الجمعة • 18 ديسمبر", next.formattedTravelDate)
                next
            }

            containerHost.selectTimeOfDay(TimeOfDayFilter.MORNING)
            expectState { copy(timeOfDayFilter = TimeOfDayFilter.MORNING) }

            containerHost.selectTimeOfDay(TimeOfDayFilter.CUSTOM)
            expectState { copy(timeOfDayFilter = TimeOfDayFilter.CUSTOM) }

            containerHost.updateCustomTimeRange(startMinute = 18 * 60, endMinute = 8 * 60)
            expectState { copy(customStartMinute = 18 * 60, customEndMinute = 8 * 60) }

            containerHost.submitSearch()
            expectState { copy(validationError = SearchValidationError.INVALID_CUSTOM_TIME_RANGE) }

            containerHost.updateCustomTimeRange(startMinute = 7 * 60, endMinute = 15 * 60)
            expectState {
                copy(
                    customStartMinute = 7 * 60,
                    customEndMinute = 15 * 60,
                    validationError = null,
                )
            }

            containerHost.toggleHolidayAndFridayOnly()
            expectState { copy(holidayAndFridayOnly = true) }

            containerHost.submitSearch()
            expectSideEffect(
                SearchSideEffect.NavigateToTimetable(
                    departureStationId = cairo.id,
                    departureStationName = cairo.arName,
                    arrivalStationId = alexandria.id,
                    arrivalStationName = alexandria.arName,
                    selectedClassIds = emptyList(),
                    travelDateIso = "2026-12-18",
                    timeOfDayFilter = TimeOfDayFilter.CUSTOM,
                    customStartMinute = 7 * 60,
                    customEndMinute = 15 * 60,
                    holidayAndFridayOnly = true,
                ),
            )
        }
    }

    @Test
    fun classModalDraftCommitDismissAndZeroSelectionGuardWorkCorrectly() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val viewModel = SearchViewModel(
            stationRepository = FakeStationRepository(catalog),
            trainClassRepository = FakeTrainClassRepository(classCatalog),
            preferencesStore = InMemorySearchPreferencesStore(),
            locationProvider = FakeLocationProvider(),
            dateProvider = fixedDateProvider,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = baseInitialState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    trainClasses = classCatalog,
                    departureStation = cairo,
                    arrivalStation = alexandria,
                )
            }

            containerHost.openClassModal()
            expectState {
                copy(
                    isClassModalOpen = true,
                    draftSelectedClassIds = setOf(acClass.id, vipClass.id, talgoClass.id),
                )
            }

            containerHost.toggleAllClasses()
            expectState { copy(draftSelectedClassIds = emptySet()) }
            containerHost.applyClassSelection()

            containerHost.toggleClassSelection(talgoClass.id)
            expectState { copy(draftSelectedClassIds = setOf(talgoClass.id)) }

            containerHost.toggleClassSelection(vipClass.id)
            expectState { copy(draftSelectedClassIds = setOf(talgoClass.id, vipClass.id)) }

            containerHost.applyClassSelection()
            expectState {
                val next = copy(
                    selectedClassIds = setOf(talgoClass.id, vipClass.id),
                    isClassModalOpen = false,
                )
                assertEquals("2 درجات", next.selectedClassesSummary)
                next
            }

            containerHost.openClassModal()
            expectState {
                copy(
                    isClassModalOpen = true,
                    draftSelectedClassIds = setOf(talgoClass.id, vipClass.id),
                )
            }
            containerHost.toggleAllClasses()
            expectState { copy(draftSelectedClassIds = setOf(acClass.id, vipClass.id, talgoClass.id)) }
            containerHost.dismissClassModal()
            expectState { copy(isClassModalOpen = false) }

            containerHost.submitSearch()
            expectSideEffect(
                SearchSideEffect.NavigateToTimetable(
                    departureStationId = cairo.id,
                    departureStationName = cairo.arName,
                    arrivalStationId = alexandria.id,
                    arrivalStationName = alexandria.arName,
                    selectedClassIds = listOf(vipClass.id, talgoClass.id),
                    travelDateIso = "2026-12-14",
                    timeOfDayFilter = TimeOfDayFilter.ALL,
                    customStartMinute = DEFAULT_CUSTOM_START_MINUTE,
                    customEndMinute = DEFAULT_CUSTOM_END_MINUTE,
                    holidayAndFridayOnly = false,
                ),
            )
        }
    }

    @Test
    fun selectingStationsAndSwappingPersistsChangesAndNavigatesToTimetable() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val prefs = InMemorySearchPreferencesStore()
        val viewModel = SearchViewModel(
            stationRepository = FakeStationRepository(catalog),
            trainClassRepository = FakeTrainClassRepository(classCatalog),
            preferencesStore = prefs,
            locationProvider = FakeLocationProvider(),
            dateProvider = fixedDateProvider,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = baseInitialState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    trainClasses = classCatalog,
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
                    selectedClassIds = emptyList(),
                    travelDateIso = "2026-12-14",
                    timeOfDayFilter = TimeOfDayFilter.ALL,
                    customStartMinute = DEFAULT_CUSTOM_START_MINUTE,
                    customEndMinute = DEFAULT_CUSTOM_END_MINUTE,
                    holidayAndFridayOnly = false,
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
            trainClassRepository = FakeTrainClassRepository(classCatalog),
            preferencesStore = prefs,
            locationProvider = FakeLocationProvider(),
            dateProvider = fixedDateProvider,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = baseInitialState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    trainClasses = classCatalog,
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
            trainClassRepository = FakeTrainClassRepository(classCatalog),
            preferencesStore = prefs,
            locationProvider = FakeLocationProvider(),
            dateProvider = fixedDateProvider,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = baseInitialState()) {
            runOnCreate()
            expectState {
                copy(
                    isLoadingStations = false,
                    stations = catalog,
                    trainClasses = classCatalog,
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
