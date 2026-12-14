package com.enr.trains.data.timetable

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.enr.trains.data.db.CatalogFileProvider
import com.enr.trains.feature.search.matchesHolidayCheckboxFilter
import com.enr.trains.feature.search.matchesTimeWindow
import kotlin.math.abs

interface TimetableRepository {
    suspend fun getTrainsForRoute(query: TimetableQuery): List<TimetableTrainItem>
}

class BundledSqliteTimetableRepository(
    private val openConnection: suspend () -> SQLiteConnection,
) : TimetableRepository {

    constructor(catalogFileProvider: CatalogFileProvider) : this(
        openConnection = {
            val dbPath = catalogFileProvider.ensureCatalogDatabaseFile().path
            BundledSQLiteDriver().open(dbPath)
        },
    )

    override suspend fun getTrainsForRoute(query: TimetableQuery): List<TimetableTrainItem> {
        val connection = openConnection()
        return try {
            val rawRows = queryDirectionalTrains(
                connection = connection,
                departureStationId = query.departureStationId,
                arrivalStationId = query.arrivalStationId,
            )
            if (rawRows.isEmpty()) return emptyList()

            val surePrices = querySurePrices(
                connection = connection,
                departureStationId = query.departureStationId,
                arrivalStationId = query.arrivalStationId,
            )
            val distancesBySection = querySectionDistances(
                connection = connection,
                departureStationId = query.departureStationId,
                arrivalStationId = query.arrivalStationId,
            )
            val fallbackDistance = distancesBySection.values.minOrNull()
            val profilesMeta = queryProfilesMeta(connection)
            val coeffsByProfile = queryProfileCoeffs(connection)

            rawRows
                .map { row ->
                    val depMinute = resolveStopMinute(row.depProfile, row.depSchedule, row.depNote)
                    val arrMinute = resolveStopMinute(row.arrProfile, row.arrSchedule, row.arrNote)
                    val duration = calculateDurationMinutes(depMinute, arrMinute)
                    val profileIds = parseProfileIds(row.rawProfiles)
                    val sectionDistance = distancesBySection[row.sectionId] ?: fallbackDistance
                    val cabinFares = calculateCabinFares(
                        profileIds = profileIds,
                        surePricesByProfile = surePrices,
                        distanceKm = sectionDistance,
                        profilesMeta = profilesMeta,
                        coeffsByProfile = coeffsByProfile,
                    )
                    TimetableTrainItem(
                        trainId = row.trainId,
                        trainNumber = row.trainNumber,
                        classId = row.classId,
                        classArName = row.classArName,
                        departureMinute = depMinute,
                        arrivalMinute = arrMinute,
                        durationMinutes = duration,
                        intermediateStopCount = row.intermediateStopCount,
                        fullOriginStationName = row.fullOriginStationName,
                        fullDestinationStationName = row.fullDestinationStationName,
                        fullDepartureMinute = row.fullDepartureMinute,
                        fullArrivalMinute = row.fullArrivalMinute,
                        totalStopCount = row.totalStopCount,
                        primaryFareEgp = cabinFares.minOfOrNull { it.priceEgp },
                        cabinFares = cabinFares,
                        nonUrgentNotes = extractNonUrgentNotes(
                            rawInfo = row.rawInfo,
                            departureStopNote = row.depNote,
                            arrivalStopNote = row.arrNote,
                        ),
                        rawInfo = row.rawInfo,
                        runsOnFridays = row.runsOnFridays,
                        runsOnHolidays = row.runsOnHolidays,
                        onlyFridaysHolidays = row.onlyFridaysHolidays,
                    )
                }
                .filter { item ->
                    val classOk = query.selectedClassIds.isEmpty() || item.classId in query.selectedClassIds
                    val timeOk = matchesTimeWindow(
                        departureMinute = item.departureMinute,
                        filter = query.timeOfDayFilter,
                        customStartMinute = query.customStartMinute,
                        customEndMinute = query.customEndMinute,
                    )
                    val holidayOk = matchesHolidayCheckboxFilter(
                        holidayAndFridayOnly = query.holidayAndFridayOnly,
                        runsOnFridays = item.runsOnFridays,
                        runsOnHolidays = item.runsOnHolidays,
                        onlyFridaysHolidays = item.onlyFridaysHolidays,
                    )
                    classOk && timeOk && holidayOk
                }
                .sortedWith(
                    compareBy<TimetableTrainItem> { it.departureMinute }
                        .thenBy { it.durationMinutes }
                        .thenBy { it.trainNumber },
                )
        } finally {
            connection.close()
        }
    }

    private fun queryDirectionalTrains(
        connection: SQLiteConnection,
        departureStationId: Long,
        arrivalStationId: Long,
    ): List<RawDirectionalTrainRow> {
        val stmt = connection.prepare(DIRECTIONAL_TRAINS_QUERY)
        return try {
            stmt.bindLong(1, departureStationId)
            stmt.bindLong(2, arrivalStationId)
            val rows = mutableListOf<RawDirectionalTrainRow>()
            while (stmt.step()) {
                rows += RawDirectionalTrainRow(
                    trainId = stmt.getLong(0),
                    trainNumber = stmt.getText(1),
                    classId = stmt.getLong(2),
                    classArName = stmt.getText(3),
                    rawProfiles = stmt.getText(4),
                    sectionId = stmt.getLong(5),
                    rawInfo = stmt.getText(6),
                    runsOnFridays = stmt.getLong(7) != 0L,
                    runsOnHolidays = stmt.getLong(8) != 0L,
                    onlyFridaysHolidays = stmt.getLong(9) != 0L,
                    depProfile = stmt.getLong(10).toInt(),
                    depSchedule = stmt.getLong(11).toInt(),
                    depNote = stmt.getText(12),
                    arrProfile = stmt.getLong(13).toInt(),
                    arrSchedule = stmt.getLong(14).toInt(),
                    arrNote = stmt.getText(15),
                    intermediateStopCount = stmt.getLong(16).toInt(),
                    fullOriginStationName = stmt.getText(17),
                    fullDestinationStationName = stmt.getText(18),
                    fullDepartureMinute = stmt.getLong(19).toInt(),
                    fullArrivalMinute = stmt.getLong(20).toInt(),
                    totalStopCount = stmt.getLong(21).toInt(),
                )
            }
            rows
        } finally {
            stmt.close()
        }
    }

    private fun querySurePrices(
        connection: SQLiteConnection,
        departureStationId: Long,
        arrivalStationId: Long,
    ): Map<Long, Double> {
        val stmt = connection.prepare(SURE_PRICES_QUERY)
        return try {
            stmt.bindLong(1, departureStationId)
            stmt.bindLong(2, arrivalStationId)
            stmt.bindLong(3, arrivalStationId)
            stmt.bindLong(4, departureStationId)
            val map = linkedMapOf<Long, Double>()
            while (stmt.step()) {
                val profileId = stmt.getLong(0)
                val price = stmt.getDouble(1)
                if (profileId !in map && price > 0.0) {
                    map[profileId] = price
                }
            }
            map
        } finally {
            stmt.close()
        }
    }

    private fun querySectionDistances(
        connection: SQLiteConnection,
        departureStationId: Long,
        arrivalStationId: Long,
    ): Map<Long, Double> {
        val stmt = connection.prepare(SECTION_DISTANCES_QUERY)
        return try {
            stmt.bindLong(1, departureStationId)
            stmt.bindLong(2, arrivalStationId)
            val map = linkedMapOf<Long, Double>()
            while (stmt.step()) {
                val sectionId = stmt.getLong(0)
                val dist = abs(stmt.getDouble(1))
                if (dist > 0.0) {
                    map[sectionId] = dist
                }
            }
            map
        } finally {
            stmt.close()
        }
    }

    private fun queryProfilesMeta(connection: SQLiteConnection): Map<Long, FareProfileMeta> {
        val stmt = connection.prepare(PROFILES_META_QUERY)
        return try {
            val map = linkedMapOf<Long, FareProfileMeta>()
            while (stmt.step()) {
                val id = stmt.getLong(0)
                val name = stmt.getText(1)
                val rounding = stmt.getText(2).toDoubleOrNull() ?: 5.0
                map[id] = FareProfileMeta(id = id, arName = name, rounding = rounding)
            }
            map
        } finally {
            stmt.close()
        }
    }

    private fun queryProfileCoeffs(connection: SQLiteConnection): Map<Long, List<FareCoeffTier>> {
        val stmt = connection.prepare(PROFILE_COEFFS_QUERY)
        return try {
            val map = linkedMapOf<Long, MutableList<FareCoeffTier>>()
            while (stmt.step()) {
                val profileId = stmt.getLong(0)
                val tier = FareCoeffTier(
                    intervalDistanceKm = stmt.getDouble(1),
                    a = stmt.getDouble(2),
                    b = stmt.getDouble(3),
                )
                map.getOrPut(profileId) { mutableListOf() } += tier
            }
            map
        } finally {
            stmt.close()
        }
    }

    private data class RawDirectionalTrainRow(
        val trainId: Long,
        val trainNumber: String,
        val classId: Long,
        val classArName: String,
        val rawProfiles: String,
        val sectionId: Long,
        val rawInfo: String,
        val runsOnFridays: Boolean,
        val runsOnHolidays: Boolean,
        val onlyFridaysHolidays: Boolean,
        val depProfile: Int,
        val depSchedule: Int,
        val depNote: String,
        val arrProfile: Int,
        val arrSchedule: Int,
        val arrNote: String,
        val intermediateStopCount: Int,
        val fullOriginStationName: String,
        val fullDestinationStationName: String,
        val fullDepartureMinute: Int,
        val fullArrivalMinute: Int,
        val totalStopCount: Int,
    )

    companion object {
        val DIRECTIONAL_TRAINS_QUERY: String = """
            SELECT
                t.id,
                t.travelname,
                t.classid,
                c.ar_classname,
                t.profiles,
                t.sectionid,
                t.info,
                t.runs_on_fridays,
                t.runs_on_holidays,
                t.only_fridays_holidays,
                td1.profile,
                td1.schedule,
                td1.note,
                td2.profile,
                td2.schedule,
                td2.note,
                (
                    SELECT COUNT(*)
                    FROM travelsdata td_mid
                    WHERE td_mid.travelid = t.id AND td_mid.id > td1.id AND td_mid.id < td2.id
                ) AS inter_stops,
                s_origin.ar_stationname,
                s_dest.ar_stationname,
                td_first.schedule,
                td_last.schedule,
                agg.total_stops
            FROM travels t
            JOIN classes c ON c.id = t.classid
            JOIN travelsdata td1 ON td1.travelid = t.id AND td1.stationid = ?
            JOIN travelsdata td2 ON td2.travelid = t.id AND td2.stationid = ?
            JOIN (
                SELECT travelid, MIN(id) AS first_id, MAX(id) AS last_id, COUNT(id) AS total_stops
                FROM travelsdata
                GROUP BY travelid
            ) agg ON agg.travelid = t.id
            JOIN travelsdata td_first ON td_first.id = agg.first_id
            JOIN stations s_origin ON s_origin.id = td_first.stationid
            JOIN travelsdata td_last ON td_last.id = agg.last_id
            JOIN stations s_dest ON s_dest.id = td_last.stationid
            WHERE td1.id < td2.id
        """.trimIndent()

        val SURE_PRICES_QUERY: String = """
            SELECT profileid, price
            FROM sure_price
            WHERE (fromid = ? AND toid = ?) OR (fromid = ? AND toid = ?)
        """.trimIndent()

        val SECTION_DISTANCES_QUERY: String = """
            SELECT s1.sectionid, ABS(s1.dist - s2.dist)
            FROM sections s1
            JOIN sections s2 ON s1.sectionid = s2.sectionid
            WHERE s1.stationid = ? AND s2.stationid = ?
        """.trimIndent()

        val PROFILES_META_QUERY: String = """
            SELECT id, profilename, rounding
            FROM profiles
        """.trimIndent()

        val PROFILE_COEFFS_QUERY: String = """
            SELECT profileid, intervaldistance, a, b
            FROM profiles_coeffs
            ORDER BY id ASC
        """.trimIndent()
    }
}
