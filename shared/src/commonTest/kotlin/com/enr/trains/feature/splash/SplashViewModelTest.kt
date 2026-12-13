package com.enr.trains.feature.splash

import com.enr.trains.data.db.CatalogCopyResult
import com.enr.trains.data.db.RailwayDatabaseInitializer
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.orbitmvi.orbit.test.test
import kotlin.test.Test

class SplashViewModelTest {

    private val instantDelayer = object : SplashDelayer {
        override suspend fun delayMillis(ms: Long) = Unit
    }

    @Test
    fun initializationProgressesAndNavigatesToSearch() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeInitializer = object : RailwayDatabaseInitializer {
            override suspend fun copyCatalogIfNeeded() =
                CatalogCopyResult(path = "/app/tut.db", copiedFresh = true)

            override suspend fun verifyCatalog(dbPath: String): Int = 678
            override suspend fun verifyUserDatabase() = Unit
        }

        val viewModel = SplashViewModel(
            databaseInitializer = fakeInitializer,
            delayer = instantDelayer,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = SplashState()) {
            runOnCreate()
            expectState { copy(progress = 25, statusText = SplashCopy.STAGE_COPY) }
            expectState { copy(progress = 65, statusText = SplashCopy.STAGE_VERIFY) }
            expectState { copy(progress = 90, statusText = SplashCopy.STAGE_PREPARE) }
            expectState { copy(progress = 100, statusText = SplashCopy.STAGE_READY, isRetrying = false) }
            expectSideEffect(SplashSideEffect.NavigateToSearch)
        }
    }

    @Test
    fun initializationFailureShowsErrorAndRetryRecovers() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        var shouldFail = true
        val flakyInitializer = object : RailwayDatabaseInitializer {
            override suspend fun copyCatalogIfNeeded(): CatalogCopyResult {
                if (shouldFail) error("IO failure")
                return CatalogCopyResult(path = "/app/tut.db", copiedFresh = false)
            }

            override suspend fun verifyCatalog(dbPath: String): Int = 678
            override suspend fun verifyUserDatabase() = Unit
        }

        val viewModel = SplashViewModel(
            databaseInitializer = flakyInitializer,
            delayer = instantDelayer,
            ioDispatcher = dispatcher,
        )

        viewModel.test(this, initialState = SplashState()) {
            runOnCreate()
            expectState { copy(progress = 25, statusText = SplashCopy.STAGE_COPY) }
            expectState { copy(errorMessage = SplashCopy.ERROR_INIT, isRetrying = false) }

            shouldFail = false
            containerHost.retry()
            expectState {
                SplashState(
                    progress = 0,
                    statusText = SplashCopy.STAGE_COPY,
                    errorMessage = null,
                    isRetrying = true,
                )
            }
            expectState { copy(progress = 25, statusText = SplashCopy.STAGE_COPY, errorMessage = null) }
            expectState { copy(progress = 65, statusText = SplashCopy.STAGE_VERIFY) }
            expectState { copy(progress = 90, statusText = SplashCopy.STAGE_PREPARE) }
            expectState { copy(progress = 100, statusText = SplashCopy.STAGE_READY, isRetrying = false) }
            expectSideEffect(SplashSideEffect.NavigateToSearch)
        }
    }
}
