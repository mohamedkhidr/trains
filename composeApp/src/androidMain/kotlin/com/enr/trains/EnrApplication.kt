package com.enr.trains

import android.app.Application
import com.enr.trains.di.initKoin
import org.koin.android.ext.koin.androidContext

class EnrApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@EnrApplication)
        }
    }
}
