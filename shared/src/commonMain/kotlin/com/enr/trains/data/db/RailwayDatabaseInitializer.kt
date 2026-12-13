package com.enr.trains.data.db

import androidx.sqlite.driver.bundled.BundledSQLiteDriver

object CatalogDatabaseConfig {
    const val ASSET_FILE_NAME = "tut.db"
    const val VERSION_MARKER_NAME = "tut.db.version"
    const val EXPECTED_VERSION = 301
}

data class CatalogCopyResult(
    val path: String,
    val copiedFresh: Boolean,
)

expect class CatalogFileProvider {
    fun ensureCatalogDatabaseFile(): CatalogCopyResult
}

interface SqliteQueryRunner {
    fun verifyCatalogStationCount(dbPath: String): Int
}

class BundledSqliteQueryRunner : SqliteQueryRunner {
    override fun verifyCatalogStationCount(dbPath: String): Int {
        val connection = BundledSQLiteDriver().open(dbPath)
        return try {
            val stationStmt = connection.prepare("SELECT COUNT(*) FROM stations")
            val stationCount = try {
                if (stationStmt.step()) stationStmt.getInt(0) else 0
            } finally {
                stationStmt.close()
            }

            val travelStmt = connection.prepare("SELECT COUNT(*) FROM travels")
            val travelCount = try {
                if (travelStmt.step()) travelStmt.getInt(0) else 0
            } finally {
                travelStmt.close()
            }

            if (stationCount <= 0 || travelCount <= 0) {
                error("Catalog database is empty (stations=$stationCount, travels=$travelCount)")
            }
            stationCount
        } finally {
            connection.close()
        }
    }
}

interface RailwayDatabaseInitializer {
    suspend fun copyCatalogIfNeeded(): CatalogCopyResult
    suspend fun verifyCatalog(dbPath: String): Int
    suspend fun verifyUserDatabase()
}

class DefaultRailwayDatabaseInitializer(
    private val copyCatalog: suspend () -> CatalogCopyResult,
    private val queryRunner: SqliteQueryRunner,
    private val verifyUserDb: suspend () -> Unit,
) : RailwayDatabaseInitializer {
    override suspend fun copyCatalogIfNeeded(): CatalogCopyResult = copyCatalog()

    override suspend fun verifyCatalog(dbPath: String): Int {
        val count = queryRunner.verifyCatalogStationCount(dbPath)
        if (count <= 0) {
            error("Catalog database returned invalid station count: $count")
        }
        return count
    }

    override suspend fun verifyUserDatabase() {
        verifyUserDb()
    }
}
