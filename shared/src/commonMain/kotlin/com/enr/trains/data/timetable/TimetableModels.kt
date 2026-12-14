package com.enr.trains.data.timetable

import com.enr.trains.feature.search.DEFAULT_CUSTOM_END_MINUTE
import com.enr.trains.feature.search.DEFAULT_CUSTOM_START_MINUTE
import com.enr.trains.feature.search.TimeOfDayFilter

data class TimetableQuery(
    val departureStationId: Long,
    val departureStationName: String,
    val arrivalStationId: Long,
    val arrivalStationName: String,
    val selectedClassIds: Set<Long> = emptySet(),
    val travelDateIso: String = "",
    val timeOfDayFilter: TimeOfDayFilter = TimeOfDayFilter.ALL,
    val customStartMinute: Int = DEFAULT_CUSTOM_START_MINUTE,
    val customEndMinute: Int = DEFAULT_CUSTOM_END_MINUTE,
    val holidayAndFridayOnly: Boolean = false,
)

data class CabinFare(
    val profileId: Long,
    val profileArName: String,
    val priceEgp: Int,
    val isVerified: Boolean,
)

data class TimetableTrainItem(
    val trainId: Long,
    val trainNumber: String,
    val classId: Long,
    val classArName: String,
    val departureMinute: Int,
    val arrivalMinute: Int,
    val durationMinutes: Int,
    val intermediateStopCount: Int,
    val fullOriginStationName: String,
    val fullDestinationStationName: String,
    val fullDepartureMinute: Int,
    val fullArrivalMinute: Int,
    val totalStopCount: Int,
    val primaryFareEgp: Int?,
    val cabinFares: List<CabinFare>,
    val nonUrgentNotes: List<String>,
    val rawInfo: String,
    val runsOnFridays: Boolean,
    val runsOnHolidays: Boolean,
    val onlyFridaysHolidays: Boolean,
)
