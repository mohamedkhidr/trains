package com.enr.trains.data.station

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BundledSqliteStationRepositoryTest {

    private data class StationRow(
        val id: Long,
        val arName: String,
        val arNormalized: String,
        val enName: String,
        val lat: Double,
        val lng: Double,
        val disp: Int,
    )

    private val seedRows = listOf(
        StationRow(19100L, "القاهرة", "القاهره", "Cairo", 30.063, 31.247, disp = 1),
        StationRow(21100L, "الإسكندرية", "الاسكندريه", "Alexandria", 31.193, 29.906, disp = 1),
        StationRow(500L, "أسوان", "اسوان", "Aswan", 24.099, 32.902, disp = 1),
        StationRow(99999L, "محطة مخفية", "محطه مخفيه", "Hidden", 30.0, 31.0, disp = 0),
    )

    private class FakeStationStatement(
        private val sql: String,
        private val rows: List<StationRow>,
    ) : SQLiteStatement {
        var closed = false
            private set
        private val boundLongs = mutableMapOf<Int, Long>()
        private var evaluatedRows: List<StationRow>? = null
        private var cursor = -1

        private fun resolveRows(): List<StationRow> {
            evaluatedRows?.let { return it }
            var filtered = rows
            if (sql.contains("disp = 1")) {
                filtered = filtered.filter { it.disp == 1 }
            }
            if (sql.contains("id = ?")) {
                val targetId = boundLongs[1]
                filtered = filtered.filter { it.id == targetId }
            }
            if (sql.contains("ORDER BY ar_stationname ASC")) {
                filtered = filtered.sortedBy { it.arName }
            }
            if (sql.contains("LIMIT 1")) {
                filtered = filtered.take(1)
            }
            evaluatedRows = filtered
            return filtered
        }

        override fun step(): Boolean {
            val result = resolveRows()
            cursor += 1
            return cursor < result.size
        }

        override fun bindLong(index: Int, value: Long) {
            boundLongs[index] = value
        }

        override fun getLong(index: Int): Long = when (index) {
            0 -> resolveRows()[cursor].id
            else -> error("Unexpected long column $index")
        }

        override fun getText(index: Int): String = when (index) {
            1 -> resolveRows()[cursor].arName
            2 -> resolveRows()[cursor].arNormalized
            3 -> resolveRows()[cursor].enName
            else -> error("Unexpected text column $index")
        }

        override fun getDouble(index: Int): Double = when (index) {
            4 -> resolveRows()[cursor].lat
            5 -> resolveRows()[cursor].lng
            else -> error("Unexpected double column $index")
        }

        override fun close() {
            closed = true
        }

        override fun bindBlob(index: Int, value: ByteArray) = Unit
        override fun bindDouble(index: Int, value: Double) = Unit
        override fun bindNull(index: Int) = Unit
        override fun bindText(index: Int, value: String) = Unit
        override fun clearBindings() = boundLongs.clear()
        override fun getBlob(index: Int): ByteArray = ByteArray(0)
        override fun getColumnCount(): Int = 6
        override fun getColumnName(index: Int): String = ""
        override fun getColumnType(index: Int): Int = 0
        override fun isNull(index: Int): Boolean = false
        override fun reset() {
            cursor = -1
            evaluatedRows = null
        }
    }

    private class FakeStationConnection(
        private val rows: List<StationRow>,
    ) : SQLiteConnection {
        val preparedSqls = mutableListOf<String>()
        val statements = mutableListOf<FakeStationStatement>()
        var closed = false
            private set

        override fun prepare(sql: String): SQLiteStatement {
            preparedSqls += sql
            val stmt = FakeStationStatement(sql, rows)
            statements += stmt
            return stmt
        }

        override fun close() {
            closed = true
        }
    }

    @Test
    fun getDisplayableStationsFiltersDisp1SortsArabicAndClosesResources() = runTest {
        val connection = FakeStationConnection(seedRows)
        val repo = BundledSqliteStationRepository(openConnection = { connection })

        val stations = repo.getDisplayableStations()

        assertEquals(3, stations.size)
        assertEquals(listOf("أسوان", "الإسكندرية", "القاهرة"), stations.map { it.arName })
        assertEquals(listOf(500L, 21100L, 19100L), stations.map { it.id })
        assertTrue(connection.preparedSqls.single().contains("WHERE disp = 1"))
        assertTrue(connection.preparedSqls.single().contains("ORDER BY ar_stationname ASC"))
        assertTrue(connection.statements.all { it.closed })
        assertTrue(connection.closed)
    }

    @Test
    fun getStationByIdReturnsDisplayableStationAndHidesDisp0() = runTest {
        val connections = mutableListOf<FakeStationConnection>()
        val repo = BundledSqliteStationRepository(
            openConnection = {
                FakeStationConnection(seedRows).also { connections += it }
            },
        )

        val cairo = repo.getStationById(19100L)
        assertEquals("القاهرة", cairo?.arName)
        assertEquals("القاهره", cairo?.arNormalized)
        assertEquals("Cairo", cairo?.enName)

        assertNull(repo.getStationById(99999L))
        assertNull(repo.getStationById(12345L))
        assertTrue(connections.all { it.closed && it.statements.all { stmt -> stmt.closed } })
    }
}
