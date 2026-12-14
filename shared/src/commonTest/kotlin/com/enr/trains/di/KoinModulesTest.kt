package com.enr.trains.di

import com.enr.trains.data.db.CatalogCopyResult
import com.enr.trains.data.db.RailwayDatabaseInitializer
import com.enr.trains.data.station.SavedStationSelection
import com.enr.trains.data.station.SearchPreferencesStore
import com.enr.trains.data.station.Station
import com.enr.trains.data.station.StationRepository
import com.enr.trains.data.timetable.TimetableQuery
import com.enr.trains.data.timetable.TimetableRepository
import com.enr.trains.data.timetable.TimetableTrainItem
import com.enr.trains.data.train.TrainLookupRepository
import com.enr.trains.data.train.TrainSummary
import com.enr.trains.data.trainclass.TrainClass
import com.enr.trains.data.trainclass.TrainClassRepository
import com.enr.trains.feature.search.SearchViewModel
import com.enr.trains.feature.splash.SplashDelayer
import com.enr.trains.feature.splash.SplashViewModel
import com.enr.trains.feature.timetable.TimetableViewModel
import com.enr.trains.platform.location.LocationProvider
import com.enr.trains.platform.location.LocationResult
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
    fun sharedModuleResolvesSplashAndSearchViewModels() {
        val fakePlatformAndDbModule = module {
            single<RailwayDatabaseInitializer> {
                object : RailwayDatabaseInitializer {
                    override suspend fun copyCatalogIfNeeded() =
                        CatalogCopyResult(path = "/fake/tut.db", copiedFresh = false)

                    override suspend fun verifyCatalog(dbPath: String): Int = 678
                    override suspend fun verifyUserDatabase() = Unit
                }
            }
            single<StationRepository> {
                object : StationRepository {
                    override suspend fun getDisplayableStations(): List<Station> = emptyList()
                    override suspend fun getStationById(id: Long): Station? = null
                }
            }
            single<TrainClassRepository> {
                object : TrainClassRepository {
                    override suspend fun getAllClasses(): List<TrainClass> = emptyList()
                }
            }
            single<TrainLookupRepository> {
                object : TrainLookupRepository {
                    override suspend fun getAllTrains(): List<TrainSummary> = emptyList()
                }
            }
            single<TimetableRepository> {
                object : TimetableRepository {
                    override suspend fun getTrainsForRoute(query: TimetableQuery): List<TimetableTrainItem> = emptyList()
                }
            }
            single<SearchPreferencesStore> {
                object : SearchPreferencesStore {
                    override suspend fun loadSelection() = SavedStationSelection()
                    override suspend fun saveSelection(departureStationId: Long?, arrivalStationId: Long?) = Unit
                }
            }
            single<LocationProvider> {
                object : LocationProvider {
                    override suspend fun getCurrentLocation(): LocationResult = LocationResult.Unavailable
                }
            }
        }

        val koinApp = startKoin {
            allowOverride(true)
            modules(sharedModule, fakePlatformAndDbModule)
        }

        val delayer = koinApp.koin.get<SplashDelayer>()
        val splashViewModel = koinApp.koin.get<SplashViewModel>()
        val searchViewModel = koinApp.koin.get<SearchViewModel>()
        val timetableViewModel = koinApp.koin.get<TimetableViewModel>()

        assertNotNull(delayer)
        assertNotNull(splashViewModel)
        assertNotNull(searchViewModel)
        assertNotNull(timetableViewModel)
    }
}
