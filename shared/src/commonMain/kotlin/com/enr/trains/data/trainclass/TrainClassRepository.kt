package com.enr.trains.data.trainclass

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.enr.trains.data.db.CatalogFileProvider

interface TrainClassRepository {
    suspend fun getAllClasses(): List<TrainClass>
}

class BundledSqliteTrainClassRepository(
    private val openConnection: suspend () -> SQLiteConnection,
) : TrainClassRepository {

    constructor(catalogFileProvider: CatalogFileProvider) : this(
        openConnection = {
            val dbPath = catalogFileProvider.ensureCatalogDatabaseFile().path
            BundledSQLiteDriver().open(dbPath)
        },
    )

    override suspend fun getAllClasses(): List<TrainClass> {
        val connection = openConnection()
        return try {
            val stmt = connection.prepare(
                """
                SELECT id, ar_classname, en_classname
                FROM classes
                ORDER BY id ASC
                """.trimIndent(),
            )
            try {
                val results = mutableListOf<TrainClass>()
                while (stmt.step()) {
                    results += TrainClass(
                        id = stmt.getLong(0),
                        arName = stmt.getText(1),
                        enName = stmt.getText(2),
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
}
