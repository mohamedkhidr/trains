package com.enr.trains.feature.search

import com.enr.trains.data.station.Station
import com.enr.trains.data.station.normalizeArabic
import com.enr.trains.data.train.normalizeTrainNumberQuery

sealed interface ParsedVoiceQuery {
    data class TrainNumber(
        val normalizedNumber: String,
        val rawTranscript: String,
    ) : ParsedVoiceQuery

    data class StationRoute(
        val departure: Station,
        val arrival: Station,
        val rawTranscript: String,
    ) : ParsedVoiceQuery

    data class SingleStation(
        val station: Station,
        val rawTranscript: String,
    ) : ParsedVoiceQuery

    data class Unrecognized(
        val rawTranscript: String,
    ) : ParsedVoiceQuery
}

private val TRAIN_NUMBER_PATTERN = Regex("""\d{1,4}(?:[_\-/]\d{1,4})?""")

private val ROUTE_SPLIT_MARKERS = listOf(
    " الي ",
    " لحد ",
    " حتي ",
    " ل ",
    " to ",
)

private val LEADING_NOISE_WORDS = listOf(
    "قطارات ",
    "قطار ",
    "رحلة ",
    "رحله ",
    "محطة ",
    "محطه ",
    "من ",
    "الي ",
    "from ",
)

/**
 * Pure-Kotlin offline parser for Arabic/English voice search transcripts.
 * Supports:
 * 1. Spoken train numbers (`"قطار 989"`, `"رقم ٢٠٠٧"`, `"713_701"`, `"train 871"`)
 * 2. Spoken station-to-station routes (`"من القاهرة إلى الإسكندرية"`, `"من اسيوط لاسوان"`)
 * 3. Single station mentions (`"الإسكندرية"`, `"محطة طنطا"`)
 */
fun parseVoiceQuery(
    transcript: String,
    stations: List<Station>,
): ParsedVoiceQuery {
    val trimmed = transcript.trim()
    if (trimmed.isEmpty()) return ParsedVoiceQuery.Unrecognized(trimmed)

    // 1. Check for spoken train numbers (supporting Arabic-Indic digits)
    val asciiDigitsText = convertArabicDigitsToAscii(trimmed)
    val numberMatch = TRAIN_NUMBER_PATTERN.find(asciiDigitsText)
    if (numberMatch != null) {
        val normalized = normalizeTrainNumberQuery(numberMatch.value)
        if (normalized.isNotEmpty()) {
            return ParsedVoiceQuery.TrainNumber(
                normalizedNumber = normalized,
                rawTranscript = trimmed,
            )
        }
    }

    if (stations.isEmpty()) return ParsedVoiceQuery.Unrecognized(trimmed)

    val normalizedText = normalizeArabic(trimmed)

    // 2. Explicit route split (`من <A> إلى <B>` or `<A> to <B>`)
    for (marker in ROUTE_SPLIT_MARKERS) {
        val splitIndex = normalizedText.indexOf(marker)
        if (splitIndex > 0) {
            val leftPart = normalizedText.substring(0, splitIndex)
            val rightPart = normalizedText.substring(splitIndex + marker.length)
            val departure = matchStationInSegment(leftPart, stations)
            val arrival = matchStationInSegment(rightPart, stations)
            if (departure != null && arrival != null && departure.id != arrival.id) {
                return ParsedVoiceQuery.StationRoute(
                    departure = departure,
                    arrival = arrival,
                    rawTranscript = trimmed,
                )
            }
        }
    }

    // 3. Fallback scan for attached preposition `"من القاهره للاسكندريه"` or `"القاهره الاسكندريه"`
    val expandedText = expandColloquialArabicPrepositions(normalizedText)
    val mentions = findStationMentionsInOrder(expandedText, stations)
    return when {
        mentions.size >= 2 -> ParsedVoiceQuery.StationRoute(
            departure = mentions[0],
            arrival = mentions[1],
            rawTranscript = trimmed,
        )
        mentions.size == 1 -> ParsedVoiceQuery.SingleStation(
            station = mentions[0],
            rawTranscript = trimmed,
        )
        else -> ParsedVoiceQuery.Unrecognized(trimmed)
    }
}

private fun convertArabicDigitsToAscii(input: String): String {
    val builder = StringBuilder(input.length)
    for (ch in input) {
        val mapped = when (ch) {
            in '\u0660'..'\u0669' -> ('0'.code + (ch.code - '\u0660'.code)).toChar()
            in '\u06F0'..'\u06F9' -> ('0'.code + (ch.code - '\u06F0'.code)).toChar()
            else -> ch
        }
        builder.append(mapped)
    }
    return builder.toString()
}

private fun stripLeadingNoise(segment: String): String {
    var current = segment.trim()
    var changed = true
    while (changed) {
        changed = false
        for (prefix in LEADING_NOISE_WORDS) {
            if (current.startsWith(prefix)) {
                current = current.removePrefix(prefix).trim()
                changed = true
            }
        }
    }
    return current
}

private fun expandColloquialArabicPrepositions(normalizedText: String): String {
    return normalizedText
        .split(' ')
        .joinToString(" ") { token ->
            when {
                token.startsWith("لل") && token.length > 3 -> "ال" + token.substring(2)
                token.startsWith("ل") && token.length > 3 -> token.substring(1)
                else -> token
            }
        }
}

private fun matchStationInSegment(
    rawSegment: String,
    stations: List<Station>,
): Station? {
    val cleaned = stripLeadingNoise(rawSegment)
    if (cleaned.isEmpty()) return null
    val expanded = expandColloquialArabicPrepositions(cleaned)

    // Exact match first
    stations.firstOrNull { station ->
        val arNorm = station.arNormalized.ifBlank { normalizeArabic(station.arName) }
        val enNorm = station.enName.lowercase().trim()
        arNorm == cleaned || arNorm == expanded ||
            (enNorm.isNotEmpty() && (enNorm == cleaned || enNorm == expanded))
    }?.let { return it }

    // Longest contained station name match
    return findStationMentionsInOrder(expanded, stations).firstOrNull()
}

private fun findStationMentionsInOrder(
    normalizedText: String,
    stations: List<Station>,
): List<Station> {
    if (normalizedText.isBlank()) return emptyList()

    data class Candidate(
        val station: Station,
        val startIndex: Int,
        val length: Int,
    )

    val padded = " $normalizedText "
    val candidates = mutableListOf<Candidate>()

    for (station in stations) {
        val names = buildList {
            val arNorm = station.arNormalized.ifBlank { normalizeArabic(station.arName) }
            if (arNorm.length >= 2) add(arNorm)
            val enNorm = station.enName.lowercase().trim()
            if (enNorm.length >= 3) add(enNorm)
        }
        var bestMatch: Candidate? = null
        for (name in names) {
            val idx = padded.indexOf(" $name ")
            if (idx >= 0) {
                val candidate = Candidate(station = station, startIndex = idx, length = name.length)
                if (bestMatch == null || candidate.length > bestMatch.length) {
                    bestMatch = candidate
                }
            }
        }
        if (bestMatch != null) {
            candidates += bestMatch
        }
    }

    // Prefer longer matches when spans overlap, then order by appearance in transcript
    val chosen = mutableListOf<Candidate>()
    for (candidate in candidates.sortedByDescending { it.length }) {
        val candEnd = candidate.startIndex + candidate.length
        val overlaps = chosen.any { existing ->
            val existEnd = existing.startIndex + existing.length
            candidate.startIndex < existEnd && existing.startIndex < candEnd
        }
        if (!overlaps && chosen.none { it.station.id == candidate.station.id }) {
            chosen += candidate
        }
    }

    return chosen
        .sortedBy { it.startIndex }
        .map { it.station }
}
