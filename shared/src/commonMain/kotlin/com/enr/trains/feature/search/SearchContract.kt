package com.enr.trains.feature.search

import com.enr.trains.data.station.Station
import com.enr.trains.data.station.formatDistanceKm
import com.enr.trains.data.station.normalizeArabic
import com.enr.trains.data.train.TrainSummary
import com.enr.trains.data.train.filterTrainsByNumber
import com.enr.trains.data.trainclass.TrainClass
import kotlinx.datetime.LocalDate

enum class SearchMode {
    STATIONS,
    TRAIN_NUMBER,
}

enum class StationSlot {
    DEPARTURE,
    ARRIVAL,
}

enum class SearchValidationError {
    MISSING_STATIONS,
    SAME_STATION,
    INVALID_CUSTOM_TIME_RANGE,
}

object SearchCopy {
    const val ERROR_LOAD_STATIONS = "تعذر تحميل قائمة المحطات من قاعدة البيانات المحلية."
    const val ERROR_MISSING_STATIONS = "يرجى اختيار محطة القيام ومحطة الوصول أولاً."
    const val ERROR_SAME_STATION = "لا يمكن أن تكون محطة القيام هي نفسها محطة الوصول."
    const val ERROR_INVALID_TIME_RANGE = "وقت النهاية يجب أن يكون بعد وقت البداية."
    const val ERROR_LOCATION_PERMISSION = "يرجى السماح بصلاحية الموقع لتحديد أقرب محطة لموقعك."
    const val ERROR_LOCATION_DISABLED = "يرجى تفعيل خدمة الموقع (GPS) على الجهاز ثم المحاولة مرة أخرى."
    const val ERROR_LOCATION_UNAVAILABLE = "تعذر تحديد موقعك الحالي. تأكد من الإشارة وحاول مرة أخرى."
    const val ERROR_EMPTY_TRAIN_NUMBER = "يرجى إدخال رقم القطار أولاً."
    const val ERROR_TRAIN_NOT_FOUND = "لم يتم العثور على قطار بهذا الرقم في جدول القطارات."
    const val ERROR_VOICE_PERMISSION = "يرجى السماح بصلاحية الميكروفون والتعرف الصوتي لاستخدام البحث الصوتي."
    const val ERROR_VOICE_UNAVAILABLE = "خدمة التعرف الصوتي غير متاحة على هذا الجهاز حالياً."
    const val ERROR_VOICE_NO_SPEECH = "لم يتم سماع صوت واضح. يرجى المحاولة مرة أخرى."
    const val ERROR_VOICE_FAILED = "تعذر إتمام البحث الصوتي. يرجى المحاولة مرة أخرى."
    const val ALL_CLASSES_LABEL = "جميع الدرجات"
    const val SELECT_AT_LEAST_ONE_CLASS = "يرجى اختيار درجة واحدة على الأقل للمتابعة"

    fun voiceUnrecognized(transcript: String): String =
        "لم نتمكن من مطابقة \"$transcript\". اذكر رقم القطار أو محطتي القيام والوصول."
}

data class SearchState(
    val isLoadingStations: Boolean = true,
    val searchMode: SearchMode = SearchMode.STATIONS,
    val stations: List<Station> = emptyList(),
    val stationSearchQuery: String = "",
    val departureStation: Station? = null,
    val arrivalStation: Station? = null,
    val activePickerSlot: StationSlot? = null,
    val trainClasses: List<TrainClass> = emptyList(),
    val selectedClassIds: Set<Long> = emptySet(),
    val isClassModalOpen: Boolean = false,
    val draftSelectedClassIds: Set<Long> = emptySet(),
    val todayDate: LocalDate? = null,
    val travelDate: LocalDate? = null,
    val isDatePickerOpen: Boolean = false,
    val timeOfDayFilter: TimeOfDayFilter = TimeOfDayFilter.ALL,
    val customStartMinute: Int = DEFAULT_CUSTOM_START_MINUTE,
    val customEndMinute: Int = DEFAULT_CUSTOM_END_MINUTE,
    val holidayAndFridayOnly: Boolean = false,
    val isLocatingNearestStation: Boolean = false,
    val nearestStationDistanceKm: Double? = null,
    val locationErrorMessage: String? = null,
    val trains: List<TrainSummary> = emptyList(),
    val trainNumberQuery: String = "",
    val trainNumberErrorMessage: String? = null,
    val isVoiceListening: Boolean = false,
    val voiceConfirmationMessage: String? = null,
    val voiceErrorMessage: String? = null,
    val swapCount: Int = 0,
    val validationError: SearchValidationError? = null,
    val loadErrorMessage: String? = null,
) {
    val filteredTrains: List<TrainSummary>
        get() = filterTrainsByNumber(trains, trainNumberQuery)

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

    val formattedTravelDate: String
        get() {
            val date = travelDate ?: todayDate ?: return "اليوم • اختر التاريخ"
            val today = todayDate ?: date
            return formatArabicTravelDate(date, today)
        }

    val nearestStationBannerText: String?
        get() {
            val distance = nearestStationDistanceKm ?: return null
            val departure = departureStation ?: return null
            return "أقرب محطة لموقعك: ${departure.arName} (${formatDistanceKm(distance)})"
        }
}

sealed interface SearchSideEffect {
    data class NavigateToTimetable(
        val departureStationId: Long,
        val departureStationName: String,
        val arrivalStationId: Long,
        val arrivalStationName: String,
        val selectedClassIds: List<Long> = emptyList(),
        val travelDateIso: String = "",
        val timeOfDayFilter: TimeOfDayFilter = TimeOfDayFilter.ALL,
        val customStartMinute: Int = DEFAULT_CUSTOM_START_MINUTE,
        val customEndMinute: Int = DEFAULT_CUSTOM_END_MINUTE,
        val holidayAndFridayOnly: Boolean = false,
    ) : SearchSideEffect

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
    ) : SearchSideEffect
}
