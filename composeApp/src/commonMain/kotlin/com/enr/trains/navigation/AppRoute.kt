package com.enr.trains.navigation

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
    ) : AppRoute
}
