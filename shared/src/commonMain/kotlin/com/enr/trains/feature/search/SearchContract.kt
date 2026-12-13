package com.enr.trains.feature.search

import com.enr.trains.data.station.Station

enum class StationSlot {
    DEPARTURE,
    ARRIVAL,
}

enum class SearchValidationError {
    MISSING_STATIONS,
    SAME_STATION,
}

object SearchCopy {
    const val ERROR_LOAD_STATIONS = "تعذر تحميل قائمة المحطات من قاعدة البيانات المحلية."
    const val ERROR_MISSING_STATIONS = "يرجى اختيار محطة القيام ومحطة الوصول أولاً."
    const val ERROR_SAME_STATION = "لا يمكن أن تكون محطة القيام هي نفسها محطة الوصول."
}

data class SearchState(
    val isLoadingStations: Boolean = true,
    val stations: List<Station> = emptyList(),
    val departureStation: Station? = null,
    val arrivalStation: Station? = null,
    val activePickerSlot: StationSlot? = null,
    val swapCount: Int = 0,
    val validationError: SearchValidationError? = null,
    val loadErrorMessage: String? = null,
)

sealed interface SearchSideEffect {
    data class NavigateToTimetable(
        val departureStationId: Long,
        val departureStationName: String,
        val arrivalStationId: Long,
        val arrivalStationName: String,
    ) : SearchSideEffect
}
