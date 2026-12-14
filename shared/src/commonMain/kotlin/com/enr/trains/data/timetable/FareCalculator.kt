package com.enr.trains.data.timetable

import kotlin.math.roundToInt

data class FareProfileMeta(
    val id: Long,
    val arName: String,
    val rounding: Double,
)

data class FareCoeffTier(
    val intervalDistanceKm: Double,
    val a: Double,
    val b: Double,
)

/**
 * Parses comma-separated `travels.profiles` strings (e.g. `"5,6"`, `"10"`, `"22,23"`) into IDs.
 */
fun parseProfileIds(rawProfiles: String): List<Long> =
    rawProfiles
        .split(',')
        .mapNotNull { token -> token.trim().toLongOrNull() }
        .distinct()

/**
 * Calculates cabin fares for a train between two stations:
 * 1. Uses verified `sure_price` when present for a profile ID.
 * 2. Falls back to piecewise linear distance tiers (`profiles_coeffs`: `price = a + b * km`)
 *    rounded to the nearest multiple of `profiles.rounding` (`>= rounding`).
 */
fun calculateCabinFares(
    profileIds: List<Long>,
    surePricesByProfile: Map<Long, Double>,
    distanceKm: Double?,
    profilesMeta: Map<Long, FareProfileMeta>,
    coeffsByProfile: Map<Long, List<FareCoeffTier>>,
): List<CabinFare> {
    val fares = mutableListOf<CabinFare>()

    for (profileId in profileIds) {
        val meta = profilesMeta[profileId]
        val profileName = meta?.arName?.ifBlank { null } ?: "تذكرة"

        val verified = surePricesByProfile[profileId]
        if (verified != null && verified > 0.0) {
            fares += CabinFare(
                profileId = profileId,
                profileArName = profileName,
                priceEgp = verified.roundToInt().coerceAtLeast(1),
                isVerified = true,
            )
            continue
        }

        if (distanceKm != null && distanceKm > 0.0) {
            val tiers = coeffsByProfile[profileId].orEmpty()
            val selectedTier = selectDistanceTier(tiers, distanceKm)
            if (selectedTier != null) {
                val rawPrice = selectedTier.a + selectedTier.b * distanceKm
                val roundingStep = (meta?.rounding ?: 5.0).takeIf { it > 0.0 } ?: 1.0
                val rounded = roundToStep(rawPrice, roundingStep)
                if (rounded > 0) {
                    fares += CabinFare(
                        profileId = profileId,
                        profileArName = profileName,
                        priceEgp = rounded,
                        isVerified = false,
                    )
                }
            }
        }
    }

    return fares.sortedBy { it.priceEgp }
}

internal fun selectDistanceTier(
    tiers: List<FareCoeffTier>,
    distanceKm: Double,
): FareCoeffTier? {
    if (tiers.isEmpty()) return null
    var cumulativeKm = 0.0
    for (tier in tiers) {
        cumulativeKm += tier.intervalDistanceKm
        if (distanceKm <= cumulativeKm) {
            return tier
        }
    }
    return tiers.last()
}

internal fun roundToStep(rawPrice: Double, step: Double): Int {
    val safeStep = if (step <= 0.0) 1.0 else step
    val units = (rawPrice / safeStep).roundToInt().coerceAtLeast(1)
    return (units * safeStep).roundToInt().coerceAtLeast(1)
}
