package com.enr.trains.data.local

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual class UserDatabaseBuilder {
    @OptIn(ExperimentalForeignApi::class)
    actual fun build(): EnrUserDatabase {
        val docsUrl = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        ) ?: error("Unable to resolve iOS Documents directory")
        val dbPath = "${requireNotNull(docsUrl.path)}/enr_user.db"
        return Room.databaseBuilder<EnrUserDatabase>(
            name = dbPath,
        )
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }
}
