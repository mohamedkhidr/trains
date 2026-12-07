package com.enr.trains

/**
 * Starter greeting service used to verify shared KMM wiring across Android and iOS.
 */
class Greeting {
    private val platform = getPlatform()

    fun greet(): String = "قطارات مصر • ${platform.name}"
}
