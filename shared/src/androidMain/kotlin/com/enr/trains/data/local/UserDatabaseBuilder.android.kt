package com.enr.trains.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

actual class UserDatabaseBuilder(
    private val context: Context,
) {
    actual fun build(): EnrUserDatabase {
        val appContext = context.applicationContext
        val dbFile = appContext.getDatabasePath("enr_user.db")
        return Room.databaseBuilder<EnrUserDatabase>(
            context = appContext,
            name = dbFile.absolutePath,
        )
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }
}
