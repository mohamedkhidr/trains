package com.enr.trains.data.db

import android.content.Context
import java.io.File

actual class CatalogFileProvider(
    private val context: Context,
) {
    actual fun ensureCatalogDatabaseFile(): CatalogCopyResult {
        val dbFile = context.getDatabasePath(CatalogDatabaseConfig.ASSET_FILE_NAME)
        val parentDir = dbFile.parentFile
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs()
        }

        val versionFile = File(parentDir, CatalogDatabaseConfig.VERSION_MARKER_NAME)
        val installedVersion = if (versionFile.exists()) {
            versionFile.readText().trim().toIntOrNull()
        } else {
            null
        }

        if (dbFile.exists() && dbFile.length() > 0L && installedVersion == CatalogDatabaseConfig.EXPECTED_VERSION) {
            return CatalogCopyResult(path = dbFile.absolutePath, copiedFresh = false)
        }

        val tempFile = File(parentDir, "${CatalogDatabaseConfig.ASSET_FILE_NAME}.tmp")
        context.assets.open(CatalogDatabaseConfig.ASSET_FILE_NAME).use { input ->
            tempFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        if (dbFile.exists()) {
            dbFile.delete()
        }
        if (!tempFile.renameTo(dbFile)) {
            tempFile.copyTo(dbFile, overwrite = true)
            tempFile.delete()
        }
        versionFile.writeText(CatalogDatabaseConfig.EXPECTED_VERSION.toString())

        return CatalogCopyResult(path = dbFile.absolutePath, copiedFresh = true)
    }
}
