package com.enr.trains.feature.search

import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

const val DEFAULT_CUSTOM_START_MINUTE = 6 * 60   // 06:00
const val DEFAULT_CUSTOM_END_MINUTE = 18 * 60    // 18:00
const val MAX_MINUTE_OF_DAY = 23 * 60 + 59       // 23:59

enum class TimeOfDayFilter(val arLabel: String) {
    ALL("الكل"),
    MORNING("صباحاً"),
    EVENING("مساءً"),
    CUSTOM("محدد"),
}

interface SearchDateProvider {
    fun today(): LocalDate
}

class SystemSearchDateProvider : SearchDateProvider {
    override fun today(): LocalDate =
        Clock.System.todayIn(TimeZone.currentSystemDefault())
}

fun arabicMonthName(month: Month): String = when (month) {
    Month.JANUARY -> "يناير"
    Month.FEBRUARY -> "فبراير"
    Month.MARCH -> "مارس"
    Month.APRIL -> "أبريل"
    Month.MAY -> "مايو"
    Month.JUNE -> "يونيو"
    Month.JULY -> "يوليو"
    Month.AUGUST -> "أغسطس"
    Month.SEPTEMBER -> "سبتمبر"
    Month.OCTOBER -> "أكتوبر"
    Month.NOVEMBER -> "نوفمبر"
    Month.DECEMBER -> "ديسمبر"
    else -> month.name
}

fun arabicWeekdayName(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.SATURDAY -> "السبت"
    DayOfWeek.SUNDAY -> "الأحد"
    DayOfWeek.MONDAY -> "الاثنين"
    DayOfWeek.TUESDAY -> "الثلاثاء"
    DayOfWeek.WEDNESDAY -> "الأربعاء"
    DayOfWeek.THURSDAY -> "الخميس"
    DayOfWeek.FRIDAY -> "الجمعة"
    else -> dayOfWeek.name
}

fun formatArabicTravelDate(date: LocalDate, today: LocalDate): String {
    val dayAndMonth = "${date.dayOfMonth} ${arabicMonthName(date.month)}"
    return when (date) {
        today -> "اليوم • $dayAndMonth"
        today.plus(DatePeriod(days = 1)) -> "غداً • $dayAndMonth"
        else -> "${arabicWeekdayName(date.dayOfWeek)} • $dayAndMonth"
    }
}

fun formatArabicMinute(minuteOfDay: Int): String {
    val clamped = minuteOfDay.coerceIn(0, MAX_MINUTE_OF_DAY)
    val hour24 = clamped / 60
    val minute = clamped % 60
    val suffix = if (hour24 < 12) "ص" else "م"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val hh = hour12.toString().padStart(2, '0')
    val mm = minute.toString().padStart(2, '0')
    return "$hh:$mm $suffix"
}

fun matchesTimeWindow(
    departureMinute: Int,
    filter: TimeOfDayFilter,
    customStartMinute: Int = DEFAULT_CUSTOM_START_MINUTE,
    customEndMinute: Int = DEFAULT_CUSTOM_END_MINUTE,
): Boolean {
    val minute = departureMinute.coerceIn(0, MAX_MINUTE_OF_DAY)
    return when (filter) {
        TimeOfDayFilter.ALL -> true
        TimeOfDayFilter.MORNING -> minute in 0..719
        TimeOfDayFilter.EVENING -> minute in 720..MAX_MINUTE_OF_DAY
        TimeOfDayFilter.CUSTOM -> {
            if (customEndMinute < customStartMinute) {
                false
            } else {
                minute in customStartMinute..customEndMinute
            }
        }
    }
}

fun matchesHolidayCheckboxFilter(
    holidayAndFridayOnly: Boolean,
    runsOnFridays: Boolean,
    runsOnHolidays: Boolean,
    onlyFridaysHolidays: Boolean,
): Boolean {
    if (!holidayAndFridayOnly) return true
    return onlyFridaysHolidays || (runsOnFridays && runsOnHolidays)
}
