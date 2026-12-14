package com.enr.trains.data.train

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TrainLookupRepositoryTest {

    private class FakeTrainStatement(
        private val rows: List<List<Any>>,
    ) : SQLiteStatement {
        private var index = -1
        var closed = false

        override fun step(): Boolean {
            index++
            return index < rows.size
        }

        override fun getLong(index: Int): Long = (rows[this.index][index] as Number).toLong()
        override fun getText(index: Int): String = rows[this.index][index] as String
        override fun close() {
            closed = true
        }

        override fun bindBlob(index: Int, value: ByteArray) = Unit
        override fun bindDouble(index: Int, value: Double) = Unit
        override fun bindLong(index: Int, value: Long) = Unit
        override fun bindNull(index: Int) = Unit
        override fun bindText(index: Int, value: String) = Unit
        override fun clearBindings() = Unit
        override fun getBlob(index: Int): ByteArray = ByteArray(0)
        override fun getColumnCount(): Int = 13
        override fun getColumnName(index: Int): String = ""
        override fun getColumnType(index: Int): Int = 0
        override fun getDouble(index: Int): Double = 0.0
        override fun isNull(index: Int): Boolean = false
        override fun reset() {
            index = -1
        }
    }

    private class FakeTrainConnection(
        private val rows: List<List<Any>>,
    ) : SQLiteConnection {
        var preparedSql: String? = null
        var closed = false
        lateinit var lastStatement: FakeTrainStatement

        override fun prepare(sql: String): SQLiteStatement {
            preparedSql = sql
            lastStatement = FakeTrainStatement(rows)
            return lastStatement
        }

        override fun close() {
            closed = true
        }
    }

    @Test
    fun mapsAllTrainColumnsFromCatalogAndClosesResources() = runTest {
        val fakeConnection = FakeTrainConnection(
            rows = listOf(
                listOf(5L, "989", 12L, "اسباني مطور", "أسوان", "القاهرة", 1380L, 695L, 15L, "", 1L, 1L, 0L),
                listOf(149L, "713_701", 6L, "محسن", "المنصورة", "طنطا", 420L, 510L, 9L, "لا يعمل الجمع", 0L, 0L, 0L),
            ),
        )
        val repository = BundledSqliteTrainLookupRepository(openConnection = { fakeConnection })

        val trains = repository.getAllTrains()

        assertEquals(2, trains.size)
        assertEquals("989", trains[0].trainNumber)
        assertEquals("اسباني مطور", trains[0].classArName)
        assertEquals("أسوان", trains[0].originStationName)
        assertEquals("القاهرة", trains[0].destinationStationName)
        assertEquals(15, trains[0].stopCount)
        assertTrue(trains[0].runsOnFridays)
        assertFalse(trains[0].onlyFridaysHolidays)

        assertEquals("713_701", trains[1].trainNumber)
        assertFalse(trains[1].runsOnFridays)
        assertFalse(trains[1].runsOnHolidays)

        val sql = fakeConnection.preparedSql.orEmpty()
        assertTrue(sql.contains("FROM travels t"))
        assertTrue(sql.contains("MIN(id) AS first_id"))
        assertTrue(sql.contains("MAX(id) AS last_id"))
        assertTrue(fakeConnection.lastStatement.closed)
        assertTrue(fakeConnection.closed)
    }
}
