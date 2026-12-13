package com.enr.trains.data.db

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSBundle
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeToFile

actual class CatalogFileProvider {
    @OptIn(ExperimentalForeignApi::class)
    actual fun ensureCatalogDatabaseFile(): CatalogCopyResult {
        val fileManager = NSFileManager.defaultManager
        val docsUrl = fileManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        ) ?: error("Unable to resolve iOS Documents directory")

        val docsPath = requireNotNull(docsUrl.path) { "iOS Documents directory path is null" }
        val targetPath = "$docsPath/${CatalogDatabaseConfig.ASSET_FILE_NAME}"
        val versionPath = "$docsPath/${CatalogDatabaseConfig.VERSION_MARKER_NAME}"

        val installedVersion = if (fileManager.fileExistsAtPath(versionPath)) {
            NSString.stringWithContentsOfFile(versionPath, NSUTF8StringEncoding, null)
                ?.trim()
                ?.toIntOrNull()
        } else {
            null
        }

        if (fileManager.fileExistsAtPath(targetPath) && installedVersion == CatalogDatabaseConfig.EXPECTED_VERSION) {
            return CatalogCopyResult(path = targetPath, copiedFresh = false)
        }

        val bundlePath = NSBundle.mainBundle.pathForResource(name = "tut", ofType = "db")
            ?: error("Bundled tut.db not found in iOS app bundle")

        if (fileManager.fileExistsAtPath(targetPath)) {
            fileManager.removeItemAtPath(targetPath, error = null)
        }

        val copied = fileManager.copyItemAtPath(bundlePath, toPath = targetPath, error = null)
        if (!copied) {
            error("Failed to copy tut.db into iOS Documents directory")
        }

        @Suppress("CAST_NEVER_SUCCEEDS")
        (CatalogDatabaseConfig.EXPECTED_VERSION.toString() as NSString).writeToFile(
            path = versionPath,
            atomically = true,
            encoding = NSUTF8StringEncoding,
            error = null,
        )

        return CatalogCopyResult(path = targetPath, copiedFresh = true)
    }
}
