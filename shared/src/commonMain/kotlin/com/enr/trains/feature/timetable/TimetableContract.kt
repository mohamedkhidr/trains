package com.enr.trains.feature.timetable

import com.enr.trains.data.timetable.TimetableQuery
import com.enr.trains.data.timetable.TimetableTrainItem
import com.enr.trains.feature.search.DEFAULT_CUSTOM_END_MINUTE
import com.enr.trains.feature.search.DEFAULT_CUSTOM_START_MINUTE
import com.enr.trains.feature.search.TimeOfDayFilter
import com.enr.trains.feature.search.formatArabicMinute
import kotlinx.datetime.LocalDate

object TimetableCopy {
    const val ERROR_LOAD_TIMETABLE = "تعذر تحميل مواعيد القطارات من قاعدة البيانات المحلية."
    const val EMPTY_TITLE = "لا توجد قطارات مطابقة"
    const val EMPTY_SUBTITLE = "جرب تغيير فلاتر الوقت أو الدرجة أو عكس اتجاه الرحلة."
}

data class TimetableState(
    val departureStationId: Long = 0L,
    val departureStationName: String = "",
    val arrivalStationId: Long = 0L,
    val arrivalStationName: String = "",
    val selectedClassIds: Set<Long> = emptySet(),
    val travelDateIso: String = "",
    val timeOfDayFilter: TimeOfDayFilter = TimeOfDayFilter.ALL,
    val customStartMinute: Int = DEFAULT_CUSTOM_START_MINUTE,
    val customEndMinute: Int = DEFAULT_CUSTOM_END_MINUTE,
    val holidayAndFridayOnly: Boolean = false,
    val isLoading: Boolean = true,
    val trains: List<TimetableTrainItem> = emptyList(),
    val expandedTrainIds: Set<Long> = emptySet(),
    val swapCount: Int = 0,
    val nowDate: LocalDate? = null,
    val nowMinuteOfDay: Int? = null,
    val errorMessage: String? = null,
) {
    fun alertFor(train: TimetableTrainItem): TrainCardAlert = evaluateTrainAlert(
        train = train,
        travelDateIso = travelDateIso,
        nowDate = nowDate,
        nowMinuteOfDay = nowMinuteOfDay,
    )
    val activeFilterSummary: String
        get() {
            val parts = mutableListOf<String>()
            if (travelDateIso.isNotBlank()) parts += travelDateIso
            when (timeOfDayFilter) {
                TimeOfDayFilter.ALL -> Unit
                TimeOfDayFilter.CUSTOM -> parts += "${formatArabicMinute(customStartMinute)} – ${formatArabicMinute(customEndMinute)}"
                else -> parts += timeOfDayFilter.arLabel
            }
            if (selectedClassIds.isNotEmpty()) {
                parts += if (selectedClassIds.size == 1) "درجة واحدة" else "${selectedClassIds.size} درجات"
            }
            if (holidayAndFridayOnly) {
                parts += "قطارات الجمع والإجازات"
            }
            return parts.joinToString(" • ")
        }

    fun toQuery(): TimetableQuery = TimetableQuery(
        departureStationId = departureStationId,
        departureStationName = departureStationName,
        arrivalStationId = arrivalStationId,
        arrivalStationName = arrivalStationName,
        selectedClassIds = selectedClassIds,
        travelDateIso = travelDateIso,
        timeOfDayFilter = timeOfDayFilter,
        customStartMinute = customStartMinute,
        customEndMinute = customEndMinute,
        holidayAndFridayOnly = holidayAndFridayOnly,
    )
}

sealed interface TimetableSideEffect {
    data object NavigateBack : TimetableSideEffect

    data class NavigateToTrainDetail(
        val trainId: Long,
        val trainNumber: String,
        val classArName: String,
        val originStationName: String,
        val destinationStationName: String,
        val departureMinute: Int,
        val arrivalMinute: Int,
        val stopCount: Int,
        val info: String,
        val runsOnFridays: Boolean,
        val runsOnHolidays: Boolean,
        val onlyFridaysHolidays: Boolean,
    ) : TimetableSideEffect
}
