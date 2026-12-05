package com.dopaminebridge.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dopaminebridge.app.ui.dashboard.DashboardScreen
import com.dopaminebridge.app.ui.focus.FocusLockScreen
import com.dopaminebridge.app.ui.games.EchoGridScreen
import com.dopaminebridge.app.ui.games.FogClearScreen
import com.dopaminebridge.app.ui.games.PulseShiftScreen
import com.dopaminebridge.app.ui.reactor.NeuroReactorScreen
import com.dopaminebridge.app.viewmodel.DopamineViewModel

object Routes {
    const val DASHBOARD = "dashboard"
    const val FOG_CLEAR = "fog_clear"
    const val PULSE_SHIFT = "pulse_shift"
    const val ECHO_GRID = "echo_grid"
    const val FOCUS_LOCK = "focus_lock"
    const val NEURO_REACTOR = "neuro_reactor"
}

@Composable
fun AppNavigation(viewModel: DopamineViewModel) {
    val navController: NavHostController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.DASHBOARD) {
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) }
            )
        }
        composable(Routes.FOG_CLEAR) {
            FogClearScreen(
                viewModel = viewModel,
                onComplete = { loopMode ->
                    if (loopMode) {
                        viewModel.advanceLoop()
                        navController.navigate(Routes.PULSE_SHIFT) {
                            popUpTo(Routes.DASHBOARD)
                        }
                    } else {
                        navController.popBackStack()
                    }
                }
            )
        }
        composable(Routes.PULSE_SHIFT) {
            PulseShiftScreen(
                viewModel = viewModel,
                onComplete = { loopMode ->
                    if (loopMode) {
                        viewModel.advanceLoop()
                        navController.navigate(Routes.FOCUS_LOCK) {
                            popUpTo(Routes.DASHBOARD)
                        }
                    } else {
                        navController.popBackStack()
                    }
                }
            )
        }
        composable(Routes.ECHO_GRID) {
            EchoGridScreen(
                viewModel = viewModel,
                onComplete = { navController.popBackStack() }
            )
        }
        composable(Routes.FOCUS_LOCK) {
            FocusLockScreen(
                viewModel = viewModel,
                onDone = {
                    viewModel.endLoop()
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.DASHBOARD) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.NEURO_REACTOR) {
            NeuroReactorScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
