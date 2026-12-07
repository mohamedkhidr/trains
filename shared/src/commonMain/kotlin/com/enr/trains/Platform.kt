package com.enr.trains

/**
 * Platform metadata provider for Android and iOS targets.
 */
interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
