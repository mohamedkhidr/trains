package com.enr.trains.data.trainclass

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BundledSqliteTrainClassRepositoryTest {

    private val seedClasses = listOf(
        TrainClass(11L, "تالجو", "Talgo"),
        TrainClass(3L, "مكيف", "Air Conditioned"),
        TrainClass(5L, "خدمه خاصه", "VIP"),
    )

    private class FakeClassStatement(
        private val sql: String,
        private val rows: List<TrainClass>,
    ) : SQLiteStatement {
        var closed = false
            private set
        private val orderedRows: List<TrainClass> = if (sql.contains("ORDER BY id ASC")) {
            rows.sortedBy { it.id }
        } else {
            rows
        }
        private var cursor = -1

        override fun step(): Boolean {
            cursor += 1
            return cursor < orderedRows.size
        }

        override fun getLong(index: Int): Long = when (index) {
            0 -> orderedRows[cursor].id
            else -> error("Unexpected long column $index")
        }

        override fun getText(index: Int): String = when (index) {
            1 -> orderedRows[cursor].arName
            2 -> orderedRows[cursor].enName
            else -> error("Unexpected text column $index")
        }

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
        override fun getColumnCount(): Int = 3
        override fun getColumnName(index: Int): String = ""
        override fun getColumnType(index: Int): Int = 0
        override fun getDouble(index: Int): Double = 0.0
        override fun isNull(index: Int): Boolean = false
        override fun reset() {
            cursor = -1
        }
    }

    private class FakeClassConnection(
        private val rows: List<TrainClass>,
    ) : SQLiteConnection {
        val preparedSqls = mutableListOf<String>()
        val statements = mutableListOf<FakeClassStatement>()
        var closed = false
            private set

        override fun prepare(sql: String): SQLiteStatement {
            preparedSqls += sql
            val stmt = FakeClassStatement(sql, rows)
            statements += stmt
            return stmt
        }

        override fun close() {
            closed = true
        }
    }

    @Test
    fun getAllClassesOrdersByIdAndClosesResources() = runTest {
        val connection = FakeClassConnection(seedClasses)
        val repository = BundledSqliteTrainClassRepository(openConnection = { connection })

        val classes = repository.getAllClasses()

        assertEquals(listOf(3L, 5L, 11L), classes.map { it.id })
        assertEquals(listOf("مكيف", "خدمه خاصه", "تالجو"), classes.map { it.arName })
        assertTrue(connection.preparedSqls.single().contains("FROM classes"))
        assertTrue(connection.preparedSqls.single().contains("ORDER BY id ASC"))
        assertTrue(connection.statements.all { it.closed })
        assertTrue(connection.closed)
    }
}
