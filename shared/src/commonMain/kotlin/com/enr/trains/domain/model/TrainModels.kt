package com.enr.trains.domain.model

/**
 * Core railway station model backed by the `stations` table in `tut`.
 */
data class Station(
    val id: Long,
    val arabicName: String,
    val arabicNormalized: String,
    val englishName: String,
    val latitude: Double,
    val longitude: Double,
    val isDisplayed: Boolean = true,
)

/**
 * Structured operating-day flags mapped from `travels` operating columns.
 */
data class OperatingRules(
    val runsOnFridays: Boolean = true,
    val runsOnHolidays: Boolean = true,
    val runsEveOfHoliday: Boolean = true,
    val onlyFridaysAndHolidays: Boolean = false,
) {
    fun operatesOn(isFriday: Boolean, isHoliday: Boolean, isEveOfHoliday: Boolean): Boolean {
        if (onlyFridaysAndHolidays) return isFriday || isHoliday
        if (isFriday && !runsOnFridays) return false
        if (isHoliday && !runsOnHolidays) return false
        if (isEveOfHoliday && !runsEveOfHoliday) return false
        return true
    }
}

/**
 * Bilingual train class backed by `classes`.
 */
data class TrainClass(
    val id: Long,
    val arabicName: String,
    val englishName: String,
)

/**
 * Train service header backed by `travels`.
 */
data class TrainService(
    val id: Long,
    val trainNumber: String,
    val classId: Long,
    val infoArabic: String,
    val infoEnglish: String,
    val sectionId: Long,
    val profileIds: List<Long>,
    val forumEnabled: Boolean,
    val operatingRules: OperatingRules,
)
