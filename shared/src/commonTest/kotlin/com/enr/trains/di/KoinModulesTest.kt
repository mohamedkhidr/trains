package com.enr.trains.di

import com.enr.trains.data.db.CatalogCopyResult
import com.enr.trains.data.db.RailwayDatabaseInitializer
import com.enr.trains.feature.splash.SplashDelayer
import com.enr.trains.feature.splash.SplashViewModel
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertNotNull

class KoinModulesTest {

    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun sharedModuleResolvesSplashViewModelWithFakeInitializer() {
        val fakePlatformAndDbModule = module {
            single<RailwayDatabaseInitializer> {
                object : RailwayDatabaseInitializer {
                    override suspend fun copyCatalogIfNeeded() =
                        CatalogCopyResult(path = "/fake/tut.db", copiedFresh = false)

                    override suspend fun verifyCatalog(dbPath: String): Int = 678
                    override suspend fun verifyUserDatabase() = Unit
                }
            }
        }

        val koinApp = startKoin {
            allowOverride(true)
            modules(sharedModule, fakePlatformAndDbModule)
        }

        val delayer = koinApp.koin.get<SplashDelayer>()
        val viewModel = koinApp.koin.get<SplashViewModel>()

        assertNotNull(delayer)
        assertNotNull(viewModel)
    }
}
