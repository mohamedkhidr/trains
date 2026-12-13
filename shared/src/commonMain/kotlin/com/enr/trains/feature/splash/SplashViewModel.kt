package com.enr.trains.feature.splash

import androidx.lifecycle.ViewModel
import com.enr.trains.data.db.RailwayDatabaseInitializer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.viewmodel.container

class SplashViewModel(
    private val databaseInitializer: RailwayDatabaseInitializer,
    private val delayer: SplashDelayer = DefaultSplashDelayer(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel(), ContainerHost<SplashState, SplashSideEffect> {

    private var hasCompleted: Boolean = false

    override val container: Container<SplashState, SplashSideEffect> =
        container(
            initialState = SplashState(),
            onCreate = { startInitialization() },
        )

    fun startInitialization() = intent {
        if (hasCompleted) return@intent
        runInitialization()
    }

    fun retry() = intent {
        if (hasCompleted) return@intent
        reduce {
            SplashState(
                progress = 0,
                statusText = SplashCopy.STAGE_COPY,
                errorMessage = null,
                isRetrying = true,
            )
        }
        runInitialization()
    }

    private suspend fun org.orbitmvi.orbit.syntax.Syntax<SplashState, SplashSideEffect>.runInitialization() {
        try {
            reduce {
                state.copy(
                    progress = 25,
                    statusText = SplashCopy.STAGE_COPY,
                    errorMessage = null,
                )
            }
            val copyResult = withContext(ioDispatcher) {
                databaseInitializer.copyCatalogIfNeeded()
            }

            reduce {
                state.copy(
                    progress = 65,
                    statusText = SplashCopy.STAGE_VERIFY,
                )
            }
            withContext(ioDispatcher) {
                databaseInitializer.verifyCatalog(copyResult.path)
            }

            reduce {
                state.copy(
                    progress = 90,
                    statusText = SplashCopy.STAGE_PREPARE,
                )
            }
            withContext(ioDispatcher) {
                databaseInitializer.verifyUserDatabase()
            }

            reduce {
                state.copy(
                    progress = 100,
                    statusText = SplashCopy.STAGE_READY,
                    isRetrying = false,
                )
            }
            delayer.delayMillis(300L)
            hasCompleted = true
            postSideEffect(SplashSideEffect.NavigateToSearch)
        } catch (_: Throwable) {
            reduce {
                state.copy(
                    errorMessage = SplashCopy.ERROR_INIT,
                    isRetrying = false,
                )
            }
        }
    }
}
