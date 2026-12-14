package com.enr.trains.feature.timetable

import com.enr.trains.data.timetable.TimetableTrainItem
import com.enr.trains.data.timetable.formatArabicDuration
import kotlinx.datetime.LocalDate

enum class TrainAlertKind {
    NONE,
    DEPARTING_SOON,
    HOLIDAY_RESTRICTION,
}

data class TrainCardAlert(
    val kind: TrainAlertKind,
    val compactBannerText: String? = null,
    val secondaryRestrictionText: String? = null,
    val expandedTimeStatusText: String? = null,
    val isDeparted: Boolean = false,
    val remainingMinutes: Int? = null,
)

/**
 * Evaluates urgent compact-card alerts and expanded non-urgent departure status offline
 * using the local device clock and the train's operating-day flags from `tut`.
 */
fun evaluateTrainAlert(
    train: TimetableTrainItem,
    travelDateIso: String,
    nowDate: LocalDate?,
    nowMinuteOfDay: Int?,
): TrainCardAlert {
    val parsedTravelDate = travelDateIso
        .takeIf { it.isNotBlank() }
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    val isToday = nowDate != null && (parsedTravelDate == null || parsedTravelDate == nowDate)
    val remainingMinutes = if (isToday && nowMinuteOfDay != null) {
        train.departureMinute - nowMinuteOfDay
    } else {
        null
    }

    val holidayRestrictionText = when {
        !train.runsOnFridays && !train.runsOnHolidays -> "لا يعمل الجمع والأجازات"
        !train.runsOnFridays -> "لا يعمل يوم الجمعة"
        !train.runsOnHolidays -> "لا يعمل في الأجازات"
        else -> null
    }

    val isDepartingSoon = remainingMinutes != null && remainingMinutes in 0..59

    val kind: TrainAlertKind
    val compactBannerText: String?
    val secondaryRestrictionText: String?

    when {
        isDepartingSoon -> {
            kind = TrainAlertKind.DEPARTING_SOON
            compactBannerText = formatDepartingSoonBanner(remainingMinutes!!)
            secondaryRestrictionText = holidayRestrictionText
        }
        holidayRestrictionText != null -> {
            kind = TrainAlertKind.HOLIDAY_RESTRICTION
            compactBannerText = holidayRestrictionText
            secondaryRestrictionText = null
        }
        else -> {
            kind = TrainAlertKind.NONE
            compactBannerText = null
            secondaryRestrictionText = null
        }
    }

    val isDeparted = remainingMinutes != null && remainingMinutes < 0
    val expandedTimeStatusText = when {
        remainingMinutes == null -> null
        remainingMinutes < 0 -> "غادر بالفعل"
        remainingMinutes >= 60 -> "ينطلق بعد ${formatArabicDuration(remainingMinutes)}"
        else -> null // Already merged in the compact green banner for 0..59 minutes
    }

    return TrainCardAlert(
        kind = kind,
        compactBannerText = compactBannerText,
        secondaryRestrictionText = secondaryRestrictionText,
        expandedTimeStatusText = expandedTimeStatusText,
        isDeparted = isDeparted,
        remainingMinutes = remainingMinutes,
    )
}

fun formatDepartingSoonBanner(minutesRemaining: Int): String = when (minutesRemaining) {
    0 -> "مغادرة الآن"
    1 -> "مغادرة قريباً (ينطلق بعد دقيقة واحدة)"
    2 -> "مغادرة قريباً (ينطلق بعد دقيقتين)"
    in 3..10 -> "مغادرة قريباً (ينطلق بعد $minutesRemaining دقائق)"
    else -> "مغادرة قريباً (ينطلق بعد $minutesRemaining دقيقة)"
}
