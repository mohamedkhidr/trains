package com.enr.trains.navigation

import com.enr.trains.feature.search.DEFAULT_CUSTOM_END_MINUTE
import com.enr.trains.feature.search.DEFAULT_CUSTOM_START_MINUTE
import com.enr.trains.feature.search.TimeOfDayFilter
import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable
    data object Splash : AppRoute

    @Serializable
    data object Search : AppRoute

    @Serializable
    data class Timetable(
        val departureStationId: Long,
        val departureStationName: String,
        val arrivalStationId: Long,
        val arrivalStationName: String,
        val selectedClassIdsCsv: String = "",
        val travelDateIso: String = "",
        val timeOfDayFilterName: String = TimeOfDayFilter.ALL.name,
        val customStartMinute: Int = DEFAULT_CUSTOM_START_MINUTE,
        val customEndMinute: Int = DEFAULT_CUSTOM_END_MINUTE,
        val holidayAndFridayOnly: Boolean = false,
    ) : AppRoute
}
