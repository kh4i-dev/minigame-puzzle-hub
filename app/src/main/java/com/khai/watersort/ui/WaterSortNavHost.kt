package com.khai.watersort.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.khai.watersort.data.ProgressRepository
import com.khai.watersort.logic.Levels
import com.khai.watersort.ui.screens.GameScreen
import com.khai.watersort.ui.screens.HistoryScreen
import com.khai.watersort.ui.screens.HomeScreen
import com.khai.watersort.ui.screens.LevelsScreen
import com.khai.watersort.viewmodel.GameViewModel
import com.khai.watersort.viewmodel.ProgressViewModel
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object LevelsRoute

@Serializable
data class GameRoute(val level: Int)

@Serializable
object HistoryRoute

/**
 * Root navigation graph for Water Sort 3D using type-safe Navigation Compose routes.
 */
@Composable
fun WaterSortApp() {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) { ProgressRepository(context) }
    val progressViewModel: ProgressViewModel = viewModel(
        factory = ProgressViewModel.Factory(repository)
    )
    val progress by progressViewModel.progress.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        enterTransition = { fadeIn(animationSpec = tween(220)) },
        exitTransition = { fadeOut(animationSpec = tween(180)) },
    ) {
        composable<HomeRoute> {
            HomeScreen(
                highestUnlockedLevel = progress.highestUnlockedLevel,
                onPlayClick = {
                    navController.navigate(GameRoute(progress.highestUnlockedLevel))
                },
                onLevelsClick = {
                    navController.navigate(LevelsRoute)
                },
                onHistoryClick = {
                    navController.navigate(HistoryRoute)
                },
            )
        }

        composable<LevelsRoute> {
            LevelsScreen(
                progress = progress,
                onBackClick = { navController.popBackStack() },
                onLevelSelected = { level ->
                    navController.navigate(GameRoute(level))
                },
            )
        }

        composable<GameRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<GameRoute>()
            val gameViewModel: GameViewModel = viewModel(
                key = "game_level_${route.level}",
                factory = GameViewModel.Factory(route.level, repository),
            )
            val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()

            GameScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onTubeClick = gameViewModel::onTubeTapped,
                onPourFinished = gameViewModel::onPourAnimationFinished,
                onShakeFinished = gameViewModel::onShakeAnimationFinished,
                onUndoClick = gameViewModel::undo,
                onRestartClick = gameViewModel::restart,
                onAddTubeClick = gameViewModel::addExtraTube,
                onNextLevelClick = {
                    val next = (uiState.level + 1).coerceAtMost(Levels.count)
                    navController.navigate(GameRoute(next)) {
                        popUpTo<GameRoute> { inclusive = true }
                    }
                },
                onMenuClick = {
                    navController.popBackStack(HomeRoute, inclusive = false)
                },
            )
        }

        composable<HistoryRoute> {
            HistoryScreen(
                progress = progress,
                onBackClick = { navController.popBackStack() },
                onClearHistory = progressViewModel::clearHistory,
            )
        }
    }
}
