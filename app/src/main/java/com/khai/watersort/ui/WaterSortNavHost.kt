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
import com.khai.watersort.games.GameId
import com.khai.watersort.logic.Levels
import com.khai.watersort.ui.games.LightsScreen
import com.khai.watersort.ui.games.PipesScreen
import com.khai.watersort.ui.games.SlideScreen
import com.khai.watersort.ui.screens.HubScreen
import com.khai.watersort.ui.screens.JourneyScreen
import com.khai.watersort.ui.games.JourneyMiniLevelScreen
import com.khai.watersort.games.journey.Journey
import androidx.compose.ui.res.stringResource
import com.khai.watersort.R
import com.khai.watersort.ui.screens.GameScreen
import com.khai.watersort.ui.screens.HistoryScreen
import com.khai.watersort.ui.screens.HomeScreen
import com.khai.watersort.ui.screens.LevelsScreen
import com.khai.watersort.viewmodel.GameViewModel
import com.khai.watersort.viewmodel.ProgressViewModel
import kotlinx.serialization.Serializable

@Serializable
object HubRoute

@Serializable
object HomeRoute

@Serializable
data class PipesRoute(val level: Int)

@Serializable
data class SlideRoute(val level: Int)

@Serializable
data class LightsRoute(val level: Int)

@Serializable
object RandomRoute

@Serializable
object JourneyRoute

@Serializable
data class JourneyLevelRoute(val index: Int)

@Serializable
object LevelsRoute

@Serializable
data class GameRoute(val level: Int)

@Serializable
object HistoryRoute

/**
 * Root navigation graph: Hub (chọn game) -> Water Sort / Nối ống / Trượt số / Tắt đèn using type-safe Navigation Compose routes.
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
        startDestination = HubRoute,
        enterTransition = { fadeIn(animationSpec = tween(220)) },
        exitTransition = { fadeOut(animationSpec = tween(180)) },
    ) {
        composable<HubRoute> {
            HubScreen(
                progress = progress,
                onGameClick = { game ->
                    when (game) {
                        GameId.WATER_SORT -> navController.navigate(HomeRoute)
                        GameId.WATER_SORT_RANDOM -> navController.navigate(RandomRoute)
                        GameId.PIPES -> navController.navigate(PipesRoute(progress.unlockedLevel(game)))
                        GameId.SLIDE -> navController.navigate(SlideRoute(progress.unlockedLevel(game)))
                        GameId.LIGHTS -> navController.navigate(LightsRoute(progress.unlockedLevel(game)))
                    }
                },
                onHistoryClick = { navController.navigate(HistoryRoute) },
                onJourneyClick = { navController.navigate(JourneyRoute) },
            )
        }

        composable<JourneyRoute> {
            JourneyScreen(
                progress = progress,
                onBack = { navController.popBackStack() },
                onLevelClick = { index -> navController.navigate(JourneyLevelRoute(index)) },
            )
        }

        composable<JourneyLevelRoute> { backStackEntry ->
            val index = backStackEntry.toRoute<JourneyLevelRoute>().index
            val level = Journey.level(index)
            val nextIndex = index + 1
            val goNext: () -> Unit = {
                if (nextIndex < Journey.count && Journey.isLevelUnlocked(nextIndex, progressViewModel.progress.value.journeyStars)) {
                    navController.navigate(JourneyLevelRoute(nextIndex)) {
                        popUpTo<JourneyLevelRoute> { inclusive = true }
                    }
                } else {
                    navController.popBackStack(JourneyRoute, inclusive = false)
                }
            }
            val stage = level.stages.first()
            if (!level.isChain && stage.game == GameId.WATER_SORT) {
                val gameViewModel: GameViewModel = viewModel(
                    key = "journey_$index",
                    factory = GameViewModel.Factory(stage.difficulty, repository, journeyIndex = index),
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
                    onNextLevelClick = goNext,
                    onMenuClick = { navController.popBackStack(JourneyRoute, inclusive = false) },
                    titleOverride = stringResource(R.string.journey_level_label, level.chapter, level.slot + 1),
                    hasNextLevelOverride = nextIndex < Journey.count,
                    nextLabelOverride = stringResource(R.string.journey_next),
                )
            } else {
                JourneyMiniLevelScreen(
                    index = index,
                    onBack = { navController.popBackStack() },
                    onRecordStars = { i, stars -> progressViewModel.recordJourneyResult(i, stars) },
                    hasNext = nextIndex < Journey.count,
                    onNext = goNext,
                )
            }
        }

        composable<RandomRoute> {
            val gameViewModel: GameViewModel = viewModel(
                key = "random_hard",
                factory = GameViewModel.Factory(1, repository, randomMode = true),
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
                onNextLevelClick = gameViewModel::newRandomLevel,
                onMenuClick = { navController.popBackStack(HomeRoute, inclusive = false) },
            )
        }

        composable<PipesRoute> { backStackEntry ->
            PipesScreen(
                progress = progress,
                startLevel = backStackEntry.toRoute<PipesRoute>().level,
                onBack = { navController.popBackStack() },
                onRecordWin = { level, moves, onSaved ->
                    progressViewModel.recordMiniGameWin(GameId.PIPES, level, moves, onSaved)
                },
            )
        }

        composable<SlideRoute> { backStackEntry ->
            SlideScreen(
                progress = progress,
                startLevel = backStackEntry.toRoute<SlideRoute>().level,
                onBack = { navController.popBackStack() },
                onRecordWin = { level, moves, onSaved ->
                    progressViewModel.recordMiniGameWin(GameId.SLIDE, level, moves, onSaved)
                },
            )
        }

        composable<LightsRoute> { backStackEntry ->
            LightsScreen(
                progress = progress,
                startLevel = backStackEntry.toRoute<LightsRoute>().level,
                onBack = { navController.popBackStack() },
                onRecordWin = { level, moves, onSaved ->
                    progressViewModel.recordMiniGameWin(GameId.LIGHTS, level, moves, onSaved)
                },
            )
        }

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
                onBackClick = { navController.popBackStack() },
                onRandomClick = { navController.navigate(RandomRoute) },
                onResetProgress = progressViewModel::resetWaterSortProgress,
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
