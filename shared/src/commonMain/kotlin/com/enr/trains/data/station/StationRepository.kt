package com.enr.trains.data.station

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.enr.trains.data.db.CatalogFileProvider

interface StationRepository {
    suspend fun getDisplayableStations(): List<Station>
    suspend fun getStationById(id: Long): Station?
}

class BundledSqliteStationRepository(
    private val openConnection: suspend () -> SQLiteConnection,
) : StationRepository {

    constructor(catalogFileProvider: CatalogFileProvider) : this(
        openConnection = {
            val dbPath = catalogFileProvider.ensureCatalogDatabaseFile().path
            BundledSQLiteDriver().open(dbPath)
        },
    )

    override suspend fun getDisplayableStations(): List<Station> {
        val connection = openConnection()
        return try {
            val stmt = connection.prepare(
                """
                SELECT id, ar_stationname, ar_normalized, en_stationname, lat, lng
                FROM stations
                WHERE disp = 1
                ORDER BY ar_stationname ASC
                """.trimIndent(),
            )
            try {
                val results = mutableListOf<Station>()
                while (stmt.step()) {
                    results += Station(
                        id = stmt.getLong(0),
                        arName = stmt.getText(1),
                        arNormalized = stmt.getText(2),
                        enName = stmt.getText(3),
                        lat = stmt.getDouble(4),
                        lng = stmt.getDouble(5),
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

    override suspend fun getStationById(id: Long): Station? {
        val connection = openConnection()
        return try {
            val stmt = connection.prepare(
                """
                SELECT id, ar_stationname, ar_normalized, en_stationname, lat, lng
                FROM stations
                WHERE id = ? AND disp = 1
                LIMIT 1
                """.trimIndent(),
            )
            try {
                stmt.bindLong(1, id)
                if (stmt.step()) {
                    Station(
                        id = stmt.getLong(0),
                        arName = stmt.getText(1),
                        arNormalized = stmt.getText(2),
                        enName = stmt.getText(3),
                        lat = stmt.getDouble(4),
                        lng = stmt.getDouble(5),
                    )
                } else {
                    null
                }
            } finally {
                stmt.close()
            }
        } finally {
            connection.close()
        }
    }
}
