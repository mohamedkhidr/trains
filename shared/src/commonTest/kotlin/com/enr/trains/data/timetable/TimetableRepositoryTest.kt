package com.enr.trains.data.timetable

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import com.enr.trains.feature.search.TimeOfDayFilter
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TimetableRepositoryTest {

    private class FakeStatement(
        private val rows: List<List<Any>>,
    ) : SQLiteStatement {
        private var index = -1
        var closed = false
        val boundLongs = linkedMapOf<Int, Long>()

        override fun step(): Boolean {
            index++
            return index < rows.size
        }

        override fun getLong(index: Int): Long = (rows[this.index][index] as Number).toLong()
        override fun getDouble(index: Int): Double = (rows[this.index][index] as Number).toDouble()
        override fun getText(index: Int): String = rows[this.index][index] as String
        override fun bindLong(index: Int, value: Long) {
            boundLongs[index] = value
        }

        override fun close() {
            closed = true
        }

        override fun bindBlob(index: Int, value: ByteArray) = Unit
        override fun bindDouble(index: Int, value: Double) = Unit
        override fun bindNull(index: Int) = Unit
        override fun bindText(index: Int, value: String) = Unit
        override fun clearBindings() = Unit
        override fun getBlob(index: Int): ByteArray = ByteArray(0)
        override fun getColumnCount(): Int = rows.firstOrNull()?.size ?: 0
        override fun getColumnName(index: Int): String = ""
        override fun getColumnType(index: Int): Int = 0
        override fun isNull(index: Int): Boolean = false
        override fun reset() {
            index = -1
        }
    }

    private class FakeTimetableConnection : SQLiteConnection {
        val preparedSqls = mutableListOf<String>()
        val statements = mutableListOf<FakeStatement>()
        var closed = false

        override fun prepare(sql: String): SQLiteStatement {
            preparedSqls += sql
            val rows: List<List<Any>> = when {
                sql.contains("FROM travels t") -> listOf(
                    // Train 905 VIP: morning 09:00 -> 11:30, verified sure_price 115 / 145
                    listOf(
                        109L, "905", 5L, "خدمه خاصه", "5,6", 1L, "مباشر",
                        1L, 1L, 0L,
                        3L, 540L, "", 3L, 690L, "",
                        1L, "القاهرة", "الإسكندرية", 540L, 690L, 3L,
                    ),
                    // Train 17 AC Russian: evening 14:00 -> 17:00, no Fridays, distance fallback
                    listOf(
                        1151L, "17", 12L, "مكيف روسي", "12", 1L, "لا يعمل الجمع والاجازات",
                        0L, 0L, 0L,
                        3L, 840L, "", 3L, 1020L, "",
                        4L, "القاهرة", "الإسكندرية", 840L, 1020L, 6L,
                    ),
                )
                sql.contains("FROM sure_price") -> listOf(
                    listOf(5L, 115.0),
                    listOf(6L, 145.0),
                )
                sql.contains("FROM sections") -> listOf(
                    listOf(1L, 204.68),
                )
                sql.contains("FROM profiles_coeffs") -> listOf(
                    listOf(12L, 300.0, 20.0, 0.2),
                )
                sql.contains("FROM profiles") -> listOf(
                    listOf(5L, "ثانية–مكيفة خاص", "5"),
                    listOf(6L, "أولى–مكيفة خاص", "5"),
                    listOf(12L, "ثالثة مكيفة", "5"),
                )
                else -> emptyList()
            }
            val stmt = FakeStatement(rows)
            statements += stmt
            return stmt
        }

        override fun close() {
            closed = true
        }
    }

    @Test
    fun enforcesDirectionalQueryResolvesFaresAppliesFiltersAndClosesResources() = runTest {
        val connection = FakeTimetableConnection()
        val repository = BundledSqliteTimetableRepository(openConnection = { connection })

        val allTrains = repository.getTrainsForRoute(
            TimetableQuery(
                departureStationId = 19100L,
                departureStationName = "القاهرة",
                arrivalStationId = 21100L,
                arrivalStationName = "الإسكندرية",
            ),
        )

        assertEquals(2, allTrains.size)
        assertEquals("905", allTrains[0].trainNumber)
        assertEquals(115, allTrains[0].primaryFareEgp)
        assertEquals(2, allTrains[0].cabinFares.size)
        assertEquals(150, allTrains[0].durationMinutes)
        assertEquals(listOf("مباشر"), allTrains[0].nonUrgentNotes)

        assertEquals("17", allTrains[1].trainNumber)
        // Fallback: 20 + 0.2 * 204.68 = 60.936 -> rounded step 5 = 60
        assertEquals(60, allTrains[1].primaryFareEgp)
        assertTrue(allTrains[1].nonUrgentNotes.isEmpty())

        assertTrue(connection.preparedSqls.first().contains("WHERE td1.id < td2.id"))
        assertTrue(connection.statements.all { it.closed })
        assertTrue(connection.closed)

        // Filter by morning + class 5 + Friday/holiday only
        val filteredConnection = FakeTimetableConnection()
        val filteredRepo = BundledSqliteTimetableRepository(openConnection = { filteredConnection })
        val morningVip = filteredRepo.getTrainsForRoute(
            TimetableQuery(
                departureStationId = 19100L,
                departureStationName = "القاهرة",
                arrivalStationId = 21100L,
                arrivalStationName = "الإسكندرية",
                selectedClassIds = setOf(5L),
                timeOfDayFilter = TimeOfDayFilter.MORNING,
                holidayAndFridayOnly = true,
            ),
        )
        assertEquals(listOf("905"), morningVip.map { it.trainNumber })
    }
}
