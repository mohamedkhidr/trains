package com.enr.trains.di

import com.enr.trains.data.db.CatalogFileProvider
import com.enr.trains.data.local.UserDatabaseBuilder
import com.enr.trains.platform.location.LocationProvider
import com.enr.trains.platform.location.PlatformLocationProvider
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single { CatalogFileProvider() }
    single { UserDatabaseBuilder() }
    single<LocationProvider> { PlatformLocationProvider() }
}
