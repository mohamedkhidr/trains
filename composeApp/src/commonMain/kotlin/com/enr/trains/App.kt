package com.enr.trains

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.enr.trains.feature.search.SearchPlaceholderScreen
import com.enr.trains.feature.splash.SplashScreen
import com.enr.trains.feature.splash.SplashSideEffect
import com.enr.trains.feature.splash.SplashViewModel
import com.enr.trains.navigation.AppRoute
import com.enr.trains.theme.NileRailTheme
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun App() {
    NileRailTheme {
        val navController = rememberNavController()

        NavHost(
            navController = navController,
            startDestination = AppRoute.Splash,
        ) {
            composable<AppRoute.Splash> {
                val viewModel = koinViewModel<SplashViewModel>()
                val state by viewModel.collectAsState()

                viewModel.collectSideEffect { sideEffect ->
                    when (sideEffect) {
                        SplashSideEffect.NavigateToSearch -> {
                            navController.navigate(AppRoute.Search) {
                                popUpTo<AppRoute.Splash> { inclusive = true }
                            }
                        }
                    }
                }

                SplashScreen(
                    state = state,
                    onRetry = viewModel::retry,
                )
            }

            composable<AppRoute.Search> {
                SearchPlaceholderScreen()
            }
        }
    }
}
