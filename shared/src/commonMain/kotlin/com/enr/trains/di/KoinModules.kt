package com.enr.trains.di

import com.enr.trains.data.db.BundledSqliteQueryRunner
import com.enr.trains.data.db.CatalogFileProvider
import com.enr.trains.data.db.DefaultRailwayDatabaseInitializer
import com.enr.trains.data.db.RailwayDatabaseInitializer
import com.enr.trains.data.db.SqliteQueryRunner
import com.enr.trains.data.local.EnrUserDatabase
import com.enr.trains.data.local.UserDatabaseBuilder
import com.enr.trains.data.station.BundledSqliteStationRepository
import com.enr.trains.data.station.RoomSearchPreferencesStore
import com.enr.trains.data.station.SearchPreferencesStore
import com.enr.trains.data.station.StationRepository
import com.enr.trains.data.timetable.BundledSqliteTimetableRepository
import com.enr.trains.data.timetable.TimetableRepository
import com.enr.trains.data.train.BundledSqliteTrainLookupRepository
import com.enr.trains.data.train.TrainLookupRepository
import com.enr.trains.data.trainclass.BundledSqliteTrainClassRepository
import com.enr.trains.data.trainclass.TrainClassRepository
import com.enr.trains.feature.search.SearchDateProvider
import com.enr.trains.feature.search.SearchViewModel
import com.enr.trains.feature.search.SystemSearchDateProvider
import com.enr.trains.feature.splash.DefaultSplashDelayer
import com.enr.trains.feature.splash.SplashDelayer
import com.enr.trains.feature.splash.SplashViewModel
import com.enr.trains.feature.timetable.SystemTimetableClockProvider
import com.enr.trains.feature.timetable.TimetableClockProvider
import com.enr.trains.feature.timetable.TimetableViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

expect fun platformModule(): Module

val sharedModule: Module = module {
    single<SqliteQueryRunner> { BundledSqliteQueryRunner() }
    single<EnrUserDatabase> { get<UserDatabaseBuilder>().build() }
    single<RailwayDatabaseInitializer> {
        val fileProvider = get<CatalogFileProvider>()
        val userDatabase = get<EnrUserDatabase>()
        DefaultRailwayDatabaseInitializer(
            copyCatalog = { fileProvider.ensureCatalogDatabaseFile() },
            queryRunner = get(),
            verifyUserDb = {
                userDatabase.preferenceDao().get("db_initialized")
            },
        )
    }
    single<StationRepository> { BundledSqliteStationRepository(catalogFileProvider = get()) }
    single<TrainClassRepository> { BundledSqliteTrainClassRepository(catalogFileProvider = get()) }
    single<TrainLookupRepository> { BundledSqliteTrainLookupRepository(catalogFileProvider = get()) }
    single<TimetableRepository> { BundledSqliteTimetableRepository(catalogFileProvider = get()) }
    single<SearchPreferencesStore> {
        RoomSearchPreferencesStore(preferenceDao = get<EnrUserDatabase>().preferenceDao())
    }
    single<SearchDateProvider> { SystemSearchDateProvider() }
    single<TimetableClockProvider> { SystemTimetableClockProvider() }
    single<SplashDelayer> { DefaultSplashDelayer() }
    viewModel {
        SplashViewModel(
            databaseInitializer = get(),
            delayer = get(),
            ioDispatcher = Dispatchers.IO,
        )
    }
    viewModel {
        SearchViewModel(
            stationRepository = get(),
            trainClassRepository = get(),
            trainLookupRepository = get(),
            preferencesStore = get(),
            locationProvider = get(),
            dateProvider = get(),
            ioDispatcher = Dispatchers.IO,
        )
    }
    viewModel {
        TimetableViewModel(
            timetableRepository = get(),
            clockProvider = get(),
            ioDispatcher = Dispatchers.IO,
        )
    }
}

fun initKoin(appDeclaration: KoinAppDeclaration = {}) {
    if (KoinPlatformTools.defaultContext().getOrNull() != null) return
    startKoin {
        appDeclaration()
        modules(platformModule(), sharedModule)
    }
}
