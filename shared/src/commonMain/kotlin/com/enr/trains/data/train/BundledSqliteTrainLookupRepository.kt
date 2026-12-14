package com.enr.trains.data.train

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.enr.trains.data.db.CatalogFileProvider

interface TrainLookupRepository {
    suspend fun getAllTrains(): List<TrainSummary>
}

class BundledSqliteTrainLookupRepository(
    private val openConnection: suspend () -> SQLiteConnection,
) : TrainLookupRepository {

    constructor(catalogFileProvider: CatalogFileProvider) : this(
        openConnection = {
            val dbPath = catalogFileProvider.ensureCatalogDatabaseFile().path
            BundledSQLiteDriver().open(dbPath)
        },
    )

    override suspend fun getAllTrains(): List<TrainSummary> {
        val connection = openConnection()
        return try {
            val stmt = connection.prepare(ALL_TRAINS_QUERY)
            try {
                val results = mutableListOf<TrainSummary>()
                while (stmt.step()) {
                    results += TrainSummary(
                        id = stmt.getLong(0),
                        trainNumber = stmt.getText(1),
                        classId = stmt.getLong(2),
                        classArName = stmt.getText(3),
                        originStationName = stmt.getText(4),
                        destinationStationName = stmt.getText(5),
                        departureMinute = stmt.getLong(6).toInt(),
                        arrivalMinute = stmt.getLong(7).toInt(),
                        stopCount = stmt.getLong(8).toInt(),
                        info = stmt.getText(9),
                        runsOnFridays = stmt.getLong(10) != 0L,
                        runsOnHolidays = stmt.getLong(11) != 0L,
                        onlyFridaysHolidays = stmt.getLong(12) != 0L,
                    )
                }
                results
            } finally {
                stmt.close()
            }
        } finally {
            connection.close()
        }
    }

    companion object {
        val ALL_TRAINS_QUERY: String = """
            SELECT
                t.id,
                t.travelname,
                t.classid,
                c.ar_classname,
                s_start.ar_stationname,
                s_end.ar_stationname,
                td_start.schedule,
                td_end.schedule,
                agg.stop_count,
                t.info,
                t.runs_on_fridays,
                t.runs_on_holidays,
                t.only_fridays_holidays
            FROM travels t
            JOIN classes c ON c.id = t.classid
            JOIN (
                SELECT travelid, MIN(id) AS first_id, MAX(id) AS last_id, COUNT(id) AS stop_count
                FROM travelsdata
                GROUP BY travelid
            ) agg ON agg.travelid = t.id
            JOIN travelsdata td_start ON td_start.id = agg.first_id
            JOIN stations s_start ON s_start.id = td_start.stationid
            JOIN travelsdata td_end ON td_end.id = agg.last_id
            JOIN stations s_end ON s_end.id = td_end.stationid
            ORDER BY CAST(t.travelname AS INTEGER) ASC, t.travelname ASC
        """.trimIndent()
    }
}
