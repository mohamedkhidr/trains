package com.enr.trains

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.enr.trains.data.timetable.TimetableQuery
import com.enr.trains.feature.search.SearchScreen
import com.enr.trains.feature.search.SearchSideEffect
import com.enr.trains.feature.search.SearchViewModel
import com.enr.trains.feature.search.StationSlot
import com.enr.trains.feature.search.TimeOfDayFilter
import com.enr.trains.feature.splash.SplashScreen
import com.enr.trains.feature.splash.SplashSideEffect
import com.enr.trains.feature.splash.SplashViewModel
import com.enr.trains.feature.timetable.TimetableScreen
import com.enr.trains.feature.timetable.TimetableSideEffect
import com.enr.trains.feature.timetable.TimetableViewModel
import com.enr.trains.feature.traindetail.TrainDetailPlaceholderScreen
import com.enr.trains.navigation.AppRoute
import com.enr.trains.platform.rememberLocationPermissionRequester
import com.enr.trains.platform.rememberVoiceSearchLauncher
import com.enr.trains.theme.NileRailTheme
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun App() {
    NileRailTheme {
        val navController = rememberNavController()

        NavHost(
            navController = navController,
            startDestination = AppRoute.Splash,
        ) {
            composable<AppRoute.Splash> {
                val viewModel = koinViewModel<SplashViewModel>()
                val state by viewModel.collectAsState()

                viewModel.collectSideEffect { sideEffect ->
                    when (sideEffect) {
                        SplashSideEffect.NavigateToSearch -> {
                            navController.navigate(AppRoute.Search) {
                                popUpTo<AppRoute.Splash> { inclusive = true }
                            }
                        }
                    }
                }

                SplashScreen(
                    state = state,
                    onRetry = viewModel::retry,
                )
            }

            composable<AppRoute.Search> {
                val viewModel = koinViewModel<SearchViewModel>()
                val state by viewModel.collectAsState()
                val requestNearestStation = rememberLocationPermissionRequester(
                    onGranted = viewModel::requestNearestStation,
                    onDenied = viewModel::onLocationPermissionDenied,
                )
                val launchVoiceSearch = rememberVoiceSearchLauncher(
                    onListeningChange = viewModel::onVoiceListeningChanged,
                    onResult = viewModel::onVoiceSearchResult,
                )

                viewModel.collectSideEffect { sideEffect ->
                    when (sideEffect) {
                        is SearchSideEffect.NavigateToTimetable -> {
                            navController.navigate(
                                AppRoute.Timetable(
                                    departureStationId = sideEffect.departureStationId,
                                    departureStationName = sideEffect.departureStationName,
                                    arrivalStationId = sideEffect.arrivalStationId,
                                    arrivalStationName = sideEffect.arrivalStationName,
                                    selectedClassIdsCsv = sideEffect.selectedClassIds.joinToString(","),
                                    travelDateIso = sideEffect.travelDateIso,
                                    timeOfDayFilterName = sideEffect.timeOfDayFilter.name,
                                    customStartMinute = sideEffect.customStartMinute,
                                    customEndMinute = sideEffect.customEndMinute,
                                    holidayAndFridayOnly = sideEffect.holidayAndFridayOnly,
                                ),
                            )
                        }

                        is SearchSideEffect.NavigateToTrainDetail -> {
                            navController.navigate(
                                AppRoute.TrainDetail(
                                    trainId = sideEffect.trainId,
                                    trainNumber = sideEffect.trainNumber,
                                    classArName = sideEffect.classArName,
                                    originStationName = sideEffect.originStationName,
                                    destinationStationName = sideEffect.destinationStationName,
                                    departureMinute = sideEffect.departureMinute,
                                    arrivalMinute = sideEffect.arrivalMinute,
                                    stopCount = sideEffect.stopCount,
                                    info = sideEffect.info,
                                    runsOnFridays = sideEffect.runsOnFridays,
                                    runsOnHolidays = sideEffect.runsOnHolidays,
                                    onlyFridaysHolidays = sideEffect.onlyFridaysHolidays,
                                ),
                            )
                        }
                    }
                }

                SearchScreen(
                    state = state,
                    onDepartureClick = { viewModel.openStationPicker(StationSlot.DEPARTURE) },
                    onArrivalClick = { viewModel.openStationPicker(StationSlot.ARRIVAL) },
                    onNearestStationClick = requestNearestStation,
                    onVoiceSearchClick = launchVoiceSearch,
                    onToggleSearchMode = viewModel::toggleSearchMode,
                    onTrainNumberQueryChange = viewModel::updateTrainNumberQuery,
                    onClearTrainNumberQuery = viewModel::clearTrainNumberQuery,
                    onSelectTrain = viewModel::selectTrain,
                    onSubmitTrainNumberSearch = viewModel::submitTrainNumberSearch,
                    onSwapStations = viewModel::swapStations,
                    onClassSelectorClick = viewModel::openClassModal,
                    onDateSelectorClick = viewModel::openDatePicker,
                    onSelectTravelDate = viewModel::selectTravelDate,
                    onDismissDatePicker = viewModel::dismissDatePicker,
                    onTimeOfDaySelect = viewModel::selectTimeOfDay,
                    onAdjustCustomStartHour = viewModel::adjustCustomStartHour,
                    onAdjustCustomEndHour = viewModel::adjustCustomEndHour,
                    onToggleHolidayAndFridayOnly = viewModel::toggleHolidayAndFridayOnly,
                    onSearchClick = viewModel::submitSearch,
                    onRetryLoad = viewModel::loadStations,
                    onStationQueryChange = viewModel::updateStationQuery,
                    onClearStationQuery = viewModel::clearStationQuery,
                    onSelectStation = viewModel::selectStation,
                    onDismissPicker = viewModel::dismissStationPicker,
                    onToggleClass = viewModel::toggleClassSelection,
                    onToggleAllClasses = viewModel::toggleAllClasses,
                    onApplyClasses = viewModel::applyClassSelection,
                    onDismissClassModal = viewModel::dismissClassModal,
                )
            }

            composable<AppRoute.Timetable> { backStackEntry ->
                val route = backStackEntry.toRoute<AppRoute.Timetable>()
                val viewModel = koinViewModel<TimetableViewModel>()
                val state by viewModel.collectAsState()

                val selectedClassIds = route.selectedClassIdsCsv
                    .split(",")
                    .mapNotNull { it.trim().toLongOrNull() }
                    .toSet()
                val timeOfDayFilter = TimeOfDayFilter.entries
                    .firstOrNull { it.name == route.timeOfDayFilterName }
                    ?: TimeOfDayFilter.ALL

                LaunchedEffect(route) {
                    viewModel.loadTimetable(
                        TimetableQuery(
                            departureStationId = route.departureStationId,
                            departureStationName = route.departureStationName,
                            arrivalStationId = route.arrivalStationId,
                            arrivalStationName = route.arrivalStationName,
                            selectedClassIds = selectedClassIds,
                            travelDateIso = route.travelDateIso,
                            timeOfDayFilter = timeOfDayFilter,
                            customStartMinute = route.customStartMinute,
                            customEndMinute = route.customEndMinute,
                            holidayAndFridayOnly = route.holidayAndFridayOnly,
                        ),
                    )
                }

                LaunchedEffect(Unit) {
                    while (true) {
                        delay(30_000L)
                        viewModel.refreshLiveAlerts()
                    }
                }

                viewModel.collectSideEffect { sideEffect ->
                    when (sideEffect) {
                        TimetableSideEffect.NavigateBack -> {
                            navController.popBackStack()
                        }

                        is TimetableSideEffect.NavigateToTrainDetail -> {
                            navController.navigate(
                                AppRoute.TrainDetail(
                                    trainId = sideEffect.trainId,
                                    trainNumber = sideEffect.trainNumber,
                                    classArName = sideEffect.classArName,
                                    originStationName = sideEffect.originStationName,
                                    destinationStationName = sideEffect.destinationStationName,
                                    departureMinute = sideEffect.departureMinute,
                                    arrivalMinute = sideEffect.arrivalMinute,
                                    stopCount = sideEffect.stopCount,
                                    info = sideEffect.info,
                                    runsOnFridays = sideEffect.runsOnFridays,
                                    runsOnHolidays = sideEffect.runsOnHolidays,
                                    onlyFridaysHolidays = sideEffect.onlyFridaysHolidays,
                                ),
                            )
                        }
                    }
                }

                TimetableScreen(
                    state = state,
                    onBack = viewModel::navigateBack,
                    onReverseRoute = viewModel::reverseRoute,
                    onToggleCardExpanded = viewModel::toggleCardExpanded,
                    onOpenTrainDetail = viewModel::openTrainDetail,
                    onRetry = viewModel::retry,
                )
            }

            composable<AppRoute.TrainDetail> { backStackEntry ->
                val route = backStackEntry.toRoute<AppRoute.TrainDetail>()
                TrainDetailPlaceholderScreen(
                    trainNumber = route.trainNumber,
                    classArName = route.classArName,
                    originStationName = route.originStationName,
                    destinationStationName = route.destinationStationName,
                    departureMinute = route.departureMinute,
                    arrivalMinute = route.arrivalMinute,
                    stopCount = route.stopCount,
                    info = route.info,
                    runsOnFridays = route.runsOnFridays,
                    runsOnHolidays = route.runsOnHolidays,
                    onlyFridaysHolidays = route.onlyFridaysHolidays,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
