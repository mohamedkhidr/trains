package com.enr.trains.feature.search

import com.enr.trains.data.station.Station
import com.enr.trains.data.station.normalizeArabic
import com.enr.trains.data.trainclass.TrainClass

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
    const val ALL_CLASSES_LABEL = "جميع الدرجات"
    const val SELECT_AT_LEAST_ONE_CLASS = "يرجى اختيار درجة واحدة على الأقل للمتابعة"
}

data class SearchState(
    val isLoadingStations: Boolean = true,
    val stations: List<Station> = emptyList(),
    val stationSearchQuery: String = "",
    val departureStation: Station? = null,
    val arrivalStation: Station? = null,
    val activePickerSlot: StationSlot? = null,
    val trainClasses: List<TrainClass> = emptyList(),
    val selectedClassIds: Set<Long> = emptySet(),
    val isClassModalOpen: Boolean = false,
    val draftSelectedClassIds: Set<Long> = emptySet(),
    val swapCount: Int = 0,
    val validationError: SearchValidationError? = null,
    val loadErrorMessage: String? = null,
) {
    val filteredStations: List<Station>
        get() {
            val normalizedQuery = normalizeArabic(stationSearchQuery)
            if (normalizedQuery.isEmpty()) return stations
            return stations.filter { station ->
                station.arNormalized.contains(normalizedQuery) ||
                    normalizeArabic(station.arName).contains(normalizedQuery) ||
                    station.enName.lowercase().contains(normalizedQuery)
            }
        }

    val selectedClassesSummary: String
        get() = when {
            selectedClassIds.isEmpty() ||
                (trainClasses.isNotEmpty() && selectedClassIds.size >= trainClasses.size) ->
                SearchCopy.ALL_CLASSES_LABEL
            selectedClassIds.size == 1 -> {
                val id = selectedClassIds.first()
                trainClasses.firstOrNull { it.id == id }?.arName ?: "درجة واحدة"
            }
            else -> "${selectedClassIds.size} درجات"
        }
}

sealed interface SearchSideEffect {
    data class NavigateToTimetable(
        val departureStationId: Long,
        val departureStationName: String,
        val arrivalStationId: Long,
        val arrivalStationName: String,
        val selectedClassIds: List<Long> = emptyList(),
    ) : SearchSideEffect
}
