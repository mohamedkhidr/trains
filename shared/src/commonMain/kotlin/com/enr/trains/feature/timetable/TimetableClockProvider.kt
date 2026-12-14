package com.enr.trains.feature.timetable

import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

interface TimetableClockProvider {
    fun nowDate(): LocalDate
    fun nowMinuteOfDay(): Int
}

class SystemTimetableClockProvider : TimetableClockProvider {
    override fun nowDate(): LocalDate =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

    override fun nowMinuteOfDay(): Int {
        val dt = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        return dt.hour * 60 + dt.minute
    }
}
