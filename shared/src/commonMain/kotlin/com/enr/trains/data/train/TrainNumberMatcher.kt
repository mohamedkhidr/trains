package com.enr.trains.data.train

/**
 * Normalizes a train-number query by converting Arabic-Indic (`٠`..`٩`) and Extended Arabic-Indic
 * (`۰`..`۹`) digits to ASCII `0`..`9`, stripping spaces/punctuation except `_`, and uppercasing.
 */
fun normalizeTrainNumberQuery(raw: String): String {
    if (raw.isBlank()) return ""
    val builder = StringBuilder(raw.length)
    for (ch in raw.trim()) {
        val mapped = when (ch) {
            in '\u0660'..'\u0669' -> ('0'.code + (ch.code - '\u0660'.code)).toChar()
            in '\u06F0'..'\u06F9' -> ('0'.code + (ch.code - '\u06F0'.code)).toChar()
            '-', '/' -> '_'
            else -> ch
        }
        if (mapped.isDigit() || mapped in 'a'..'z' || mapped in 'A'..'Z' || mapped == '_') {
            builder.append(mapped.uppercaseChar())
        }
    }
    return builder.toString().trim('_')
}

/**
 * Filters and ranks trains offline by train number:
 * 1. Exact `trainNumber` match (`"989"` == `"989"`)
 * 2. Exact compound-segment match (`"713"` matches `"713_701"`)
 * 3. Prefix match (`"98"` matches `"981"`, `"989"`)
 * 4. Substring match (`"07"` matches `"2007"`)
 */
fun filterTrainsByNumber(
    trains: List<TrainSummary>,
    rawQuery: String,
    limit: Int = 20,
): List<TrainSummary> {
    val query = normalizeTrainNumberQuery(rawQuery)
    if (query.isEmpty()) return emptyList()

    val ranked = mutableListOf<Pair<Int, TrainSummary>>()
    for (train in trains) {
        val normalizedNumber = normalizeTrainNumberQuery(train.trainNumber)
        val segments = normalizedNumber.split('_')
        val rank = when {
            normalizedNumber == query -> 0
            segments.any { it == query } -> 1
            normalizedNumber.startsWith(query) || segments.any { it.startsWith(query) } -> 2
            normalizedNumber.contains(query) -> 3
            else -> -1
        }
        if (rank >= 0) {
            ranked += rank to train
        }
    }

    return ranked
        .sortedWith(
            compareBy<Pair<Int, TrainSummary>> { it.first }
                .thenBy { it.second.trainNumber.length }
                .thenBy { it.second.trainNumber },
        )
        .take(limit)
        .map { it.second }
}
