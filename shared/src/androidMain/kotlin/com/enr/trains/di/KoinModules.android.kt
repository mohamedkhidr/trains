package com.enr.trains.di

import com.enr.trains.data.db.CatalogFileProvider
import com.enr.trains.data.local.UserDatabaseBuilder
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single { CatalogFileProvider(androidContext()) }
    single { UserDatabaseBuilder(androidContext()) }
}
