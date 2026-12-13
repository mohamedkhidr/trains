package com.enr.trains.feature.splash

import kotlinx.coroutines.delay

object SplashCopy {
    const val STAGE_COPY = "جارِ تهيئة قاعدة بيانات المحطات..."
    const val STAGE_VERIFY = "جارِ تحميل مواعيد قطارات تالجو والروسي..."
    const val STAGE_PREPARE = "تجهيز محرك البحث السريع..."
    const val STAGE_READY = "جاهز للانطلاق"
    const val ERROR_INIT = "تعذر تهيئة قاعدة بيانات القطارات. يرجى المحاولة مرة أخرى."
}

data class SplashState(
    val progress: Int = 0,
    val statusText: String = SplashCopy.STAGE_COPY,
    val errorMessage: String? = null,
    val isRetrying: Boolean = false,
)

sealed interface SplashSideEffect {
    data object NavigateToSearch : SplashSideEffect
}

interface SplashDelayer {
    suspend fun delayMillis(ms: Long)
}

class DefaultSplashDelayer : SplashDelayer {
    override suspend fun delayMillis(ms: Long) {
        delay(ms)
    }
}
