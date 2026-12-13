package com.enr.trains.data.db

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RailwayDatabaseInitializerTest {

    @Test
    fun freshCopyAndVerifyReturnsStationCount() = runTest {
        var userDbVerified = false
        val initializer = DefaultRailwayDatabaseInitializer(
            copyCatalog = { CatalogCopyResult(path = "/app/tut.db", copiedFresh = true) },
            queryRunner = object : SqliteQueryRunner {
                override fun verifyCatalogStationCount(dbPath: String): Int {
                    assertEquals("/app/tut.db", dbPath)
                    return 678
                }
            },
            verifyUserDb = { userDbVerified = true },
        )

        val copyResult = initializer.copyCatalogIfNeeded()
        assertTrue(copyResult.copiedFresh)
        assertEquals(678, initializer.verifyCatalog(copyResult.path))
        initializer.verifyUserDatabase()
        assertTrue(userDbVerified)
    }

    @Test
    fun alreadyCopiedCatalogSkipsFreshCopy() = runTest {
        val initializer = DefaultRailwayDatabaseInitializer(
            copyCatalog = { CatalogCopyResult(path = "/app/tut.db", copiedFresh = false) },
            queryRunner = object : SqliteQueryRunner {
                override fun verifyCatalogStationCount(dbPath: String): Int = 678
            },
            verifyUserDb = {},
        )

        val copyResult = initializer.copyCatalogIfNeeded()
        assertFalse(copyResult.copiedFresh)
        assertEquals(678, initializer.verifyCatalog(copyResult.path))
    }

    @Test
    fun copyFailurePropagatesError() = runTest {
        val initializer = DefaultRailwayDatabaseInitializer(
            copyCatalog = { throw IllegalStateException("Disk full") },
            queryRunner = object : SqliteQueryRunner {
                override fun verifyCatalogStationCount(dbPath: String): Int = 678
            },
            verifyUserDb = {},
        )

        assertFailsWith<IllegalStateException> {
            initializer.copyCatalogIfNeeded()
        }
    }

    @Test
    fun emptyStationCountThrowsError() = runTest {
        val initializer = DefaultRailwayDatabaseInitializer(
            copyCatalog = { CatalogCopyResult(path = "/app/tut.db", copiedFresh = true) },
            queryRunner = object : SqliteQueryRunner {
                override fun verifyCatalogStationCount(dbPath: String): Int = 0
            },
            verifyUserDb = {},
        )

        assertFailsWith<IllegalStateException> {
            initializer.verifyCatalog("/app/tut.db")
        }
    }
}
