package com.enr.trains.data.station

/**
 * Normalizes Arabic and Latin text for offline station search matching `stations.ar_normalized`.
 * - Replaces alef variants (`أ`, `إ`, `آ`) with `ا`
 * - Replaces taa marbuta (`ة`) with `ه`
 * - Replaces alef maqsura (`ى`) with `ي`
 * - Strips Arabic diacritics/harakat (`\u064B`..`\u065F`, `\u0670`) and tatweel (`\u0640`)
 * - Lowercases and collapses repeated whitespace
 */
fun normalizeArabic(input: String): String {
    if (input.isBlank()) return ""
    val builder = StringBuilder(input.length)
    var previousWasSpace = true

    for (rawChar in input.lowercase()) {
        when {
            rawChar.isWhitespace() -> {
                if (!previousWasSpace) {
                    builder.append(' ')
                    previousWasSpace = true
                }
            }
            rawChar in '\u064B'..'\u065F' || rawChar == '\u0670' || rawChar == '\u0640' -> {
                // Skip diacritics and tatweel
            }
            else -> {
                val normalized = when (rawChar) {
                    'أ', 'إ', 'آ' -> 'ا'
                    'ة' -> 'ه'
                    'ى' -> 'ي'
                    else -> rawChar
                }
                builder.append(normalized)
                previousWasSpace = false
            }
        }
    }

    if (builder.isNotEmpty() && builder[builder.length - 1] == ' ') {
        builder.deleteAt(builder.length - 1)
    }
    return builder.toString()
}
