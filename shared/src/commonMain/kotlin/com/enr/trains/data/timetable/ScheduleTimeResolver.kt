package com.enr.trains.data.timetable

import com.enr.trains.feature.search.MAX_MINUTE_OF_DAY

private const val MINUTES_PER_DAY = 1440
private val ARABIC_TIME_NOTE_REGEX = Regex("""(\d{1,2}):(\d{2})\s*([صم])""")

/**
 * Resolves a stop's minute-of-day (`0..1439`) from `travelsdata`.
 * Rows with `profile == 3` or `profile == 8` (93.2% of `tut`) store exact chronological minutes.
 * Other profiles occasionally embed the actual Arabic arrival clock inside `note` (`يصل HH:MM ص/م`).
 */
fun resolveStopMinute(
    profile: Int,
    schedule: Int,
    note: String,
): Int {
    if (profile == 3 || profile == 8) {
        return schedule.coerceIn(0, MAX_MINUTE_OF_DAY)
    }
    val parsedFromNote = parseArabicClockNote(note)
    return parsedFromNote ?: schedule.coerceIn(0, MAX_MINUTE_OF_DAY)
}

internal fun parseArabicClockNote(note: String): Int? {
    if (note.isBlank()) return null
    val match = ARABIC_TIME_NOTE_REGEX.find(note) ?: return null
    val rawHour = match.groupValues[1].toIntOrNull() ?: return null
    val minute = match.groupValues[2].toIntOrNull() ?: return null
    val meridiem = match.groupValues[3]
    if (rawHour !in 0..23 || minute !in 0..59) return null

    val hour24 = when (meridiem) {
        "ص" -> if (rawHour == 12) 0 else rawHour
        "م" -> if (rawHour in 1..11) rawHour + 12 else rawHour
        else -> return null
    }
    return (hour24 * 60 + minute).coerceIn(0, MAX_MINUTE_OF_DAY)
}

/**
 * Computes journey duration in minutes with safe overnight wrap-around past midnight.
 */
fun calculateDurationMinutes(
    departureMinute: Int,
    arrivalMinute: Int,
): Int {
    val dep = departureMinute.coerceIn(0, MAX_MINUTE_OF_DAY)
    val arr = arrivalMinute.coerceIn(0, MAX_MINUTE_OF_DAY)
    val diff = arr - dep
    return if (diff < 0) diff + MINUTES_PER_DAY else diff
}

/**
 * Compact Arabic duration formatter for timetable pills:
 * `8` -> `"8 د"`, `120` -> `"2 س"`, `150` -> `"2 س 30 د"`.
 */
fun formatArabicDuration(durationMinutes: Int): String {
    val safe = durationMinutes.coerceAtLeast(0)
    val hours = safe / 60
    val mins = safe % 60
    return when {
        hours == 0 -> "$mins د"
        mins == 0 -> "$hours س"
        else -> "$hours س $mins د"
    }
}

/**
 * Compact Arabic intermediate stop count formatter:
 * `0` -> `"مباشر"`, `1` -> `"محطة واحدة"`, `2` -> `"محطتان"`, `3..10` -> `"$n محطات"`, `11+` -> `"$n محطة"`.
 */
fun formatArabicStopCount(intermediateStops: Int): String {
    val count = intermediateStops.coerceAtLeast(0)
    return when {
        count == 0 -> "مباشر"
        count == 1 -> "محطة واحدة"
        count == 2 -> "محطتان"
        count in 3..10 -> "$count محطات"
        else -> "$count محطة"
    }
}

/**
 * Formats a minute-of-day into separate `(clockText, meridiem)` parts for Stitch tabular-time display.
 * Example: `540` -> `("09:00", "ص")`, `810` -> `("01:30", "م")`.
 */
fun formatClockParts(minuteOfDay: Int): Pair<String, String> {
    val clamped = minuteOfDay.coerceIn(0, MAX_MINUTE_OF_DAY)
    val hour24 = clamped / 60
    val minute = clamped % 60
    val meridiem = if (hour24 < 12) "ص" else "م"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val clock = "${hour12.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
    return clock to meridiem
}

/**
 * Extracts clean non-urgent route/service notes for expanded train cards,
 * skipping raw internal `يصل HH:MM` timestamps and duplicate entries.
 */
fun extractNonUrgentNotes(
    rawInfo: String,
    departureStopNote: String = "",
    arrivalStopNote: String = "",
): List<String> {
    val notes = linkedSetOf<String>()
    val trimmedInfo = rawInfo.trim()
    if (trimmedInfo.isNotEmpty() && !isPureHolidayRestriction(trimmedInfo)) {
        notes += trimmedInfo
    }
    for (stopNote in listOf(departureStopNote, arrivalStopNote)) {
        val cleaned = stopNote.trim()
        if (cleaned.isNotEmpty() && !cleaned.startsWith("يصل")) {
            notes += cleaned
        }
    }
    return notes.toList()
}

private fun isPureHolidayRestriction(text: String): Boolean {
    val compact = text.replace("أ", "ا").replace("إ", "ا").replace("ة", "ه")
    return compact == "لا يعمل الجمع والاجازات" ||
        compact == "لا يعمل ايام الجمع والاجازات" ||
        compact == "لا يعمل الجمع"
}
