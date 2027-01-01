package com.example.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.CompletedActivity
import com.example.data.local.DailyActivity
import com.example.data.local.GoalAchievement
import com.example.data.local.MealLog
import com.example.data.local.SavedRoute
import com.example.data.local.StepLog
import com.example.data.local.UserProfile
import com.example.data.model.AchievementEngine
import com.example.data.model.LevelInfo
import com.example.data.model.StreakInfo
import com.example.data.sensor.SensorFusionDiagnostics
import com.example.ui.components.LocalSceneSpec
import com.example.ui.components.SceneBackground
import com.example.ui.components.ScreenScenes
import com.example.ui.components.BottomNavBar
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CalorieCalculatorScreen
import com.example.ui.screens.FitnessTwinScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HealthScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.MotionDnaScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import android.content.Context


/** v1.3.0: each destination enters with its own 3D-feel transition. */
private fun enterFor(route: String): EnterTransition = when (route) {
    Screen.Home.route -> fadeIn(tween(420)) + scaleIn(tween(420), initialScale = 0.88f) // zoom-orbit in
    Screen.Activity.route -> slideInHorizontally(tween(340)) { it } + fadeIn(tween(340)) // energy rush from right
    Screen.Map.route -> slideInVertically(tween(460)) { it / 2 } + fadeIn(tween(460)) + scaleIn(tween(460), initialScale = 0.94f) // route rise
    Screen.AiCoach.route -> fadeIn(tween(520)) + scaleIn(tween(520), initialScale = 1.12f) // sparkle zoom-out settle
    Screen.Analytics.route -> slideInVertically(tween(420)) { it } + fadeIn(tween(420)) // bars grow up
    Screen.Health.route -> slideInHorizontally(tween(440)) { -it / 2 } + fadeIn(tween(440)) + scaleIn(tween(440), initialScale = 0.95f)
    Screen.CalorieCalculator.route -> slideInHorizontally(tween(440)) { it / 2 } + fadeIn(tween(440)) + scaleIn(tween(440), initialScale = 0.95f)
    Screen.Goals.route, Screen.Achievements.route -> slideInVertically(tween(480)) { it } + fadeIn(tween(480)) + scaleIn(tween(480), initialScale = 0.9f) // trophy rise
    Screen.MotionDna.route, Screen.FitnessTwin.route -> fadeIn(tween(500)) + scaleIn(tween(500), initialScale = 0.82f) // helix zoom
    Screen.Profile.route -> slideInHorizontally(tween(420)) { -it } + fadeIn(tween(420)) // layered slide
    Screen.Settings.route -> fadeIn(tween(380)) + slideInVertically(tween(380)) { -it / 4 } // calm drop
    else -> fadeIn(tween(380)) + scaleIn(tween(380), initialScale = 0.92f)
}

private fun exitFor(route: String): ExitTransition = when (route) {
    Screen.Activity.route -> slideOutHorizontally(tween(300)) { -it / 2 } + fadeOut(tween(300))
    Screen.Analytics.route, Screen.Goals.route, Screen.Achievements.route -> slideOutVertically(tween(320)) { it / 3 } + fadeOut(tween(320)) + scaleOut(tween(320), targetScale = 0.94f)
    Screen.AiCoach.route, Screen.MotionDna.route, Screen.FitnessTwin.route -> fadeOut(tween(340)) + scaleOut(tween(340), targetScale = 1.1f)
    Screen.Profile.route -> slideOutHorizontally(tween(320)) { it / 2 } + fadeOut(tween(320))
    Screen.Settings.route -> fadeOut(tween(300)) + slideOutVertically(tween(300)) { -it / 5 }
    else -> slideOutHorizontally(tween(340)) { -it / 4 } + fadeOut(tween(340)) + scaleOut(tween(340), targetScale = 1.04f)
}

@Composable
fun NavGraph(
    navController: NavHostController = rememberNavController(),
    todayActivity: DailyActivity?,
    todayMeals: List<MealLog> = emptyList(),
    userProfile: UserProfile,
    allActivities: List<DailyActivity>,
    completedActivities: List<CompletedActivity> = emptyList(),
    allStepLogs: List<StepLog> = emptyList(),
    savedRoutes: List<SavedRoute> = emptyList(),
    achievements: List<GoalAchievement>,
    totalXp: Int = 0,
    levelInfo: LevelInfo = AchievementEngine.calculateLevelInfo(0),
    streakInfo: StreakInfo = StreakInfo(0, 0, false),
    liveSteps: Int,
    activityState: String,
    sensorStatus: String,
    isTracking: Boolean,
    isPaused: Boolean = false,
    sessionSeconds: Long = 0L,
    sessionSteps: Int = 0,
    sessionDistanceMeters: Double = 0.0,
    sessionCalories: Double = 0.0,
    liveIntensity: Float,
    isDarkMode: Boolean,
    formatDistance: (Double, Boolean) -> String,
    formatHeight: (Double, Boolean) -> String,
    formatWeight: (Double, Boolean) -> String,
    calculateBmi: (Double, Double) -> Double,
    getBmiCategory: (Double) -> Pair<String, String>,
    calculateBmr: (Double, Double, Int, String) -> Int = { _, _, _, _ -> 1600 },
    calculateDailyCaloriesNeeded: (Double, Double, Int, String, String) -> Int = { _, _, _, _, _ -> 2200 },
    onStartTracking: () -> Unit = {},
    onStopTracking: () -> Unit = {},
    onStartTrackingSession: (Context) -> Unit = {},
    onPauseTrackingSession: (Context) -> Unit = {},
    onResumeTrackingSession: (Context) -> Unit = {},
    onStopTrackingSession: (Context) -> Unit = {},
    onSetManualActivity: (String?) -> Unit = {},
    onSaveCompletedActivity: (CompletedActivity) -> Unit = {},
    onDeleteCompletedActivity: (CompletedActivity) -> Unit = {},
    onDeleteSavedRoute: (SavedRoute) -> Unit = {},
    onResetSteps: () -> Unit,
    onAddWater: (Int) -> Unit,
    onAddMealLog: (MealLog) -> Unit = {},
    onDeleteMealLog: (MealLog) -> Unit = {},
    onClearMeals: () -> Unit = {},
    onUpdateProfile: (UserProfile) -> Unit,
    onUpdateStepGoal: (Int) -> Unit,
    onUpdateWaterGoal: (Int) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleUnitSystem: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onResetData: () -> Unit,
    onSignOut: () -> Unit = {},
    fusionDiagnostics: SensorFusionDiagnostics = SensorFusionDiagnostics(),
    onAchievementClick: (GoalAchievement) -> Unit = {},
    onLevelCardClick: (LevelInfo) -> Unit = {}
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val hideBottomBarRoutes = listOf(Screen.Splash.route, Screen.Settings.route, Screen.Achievements.route, Screen.MotionDna.route)
    val showBottomBar = currentRoute !in hideBottomBarRoutes

    val sceneSpec = ScreenScenes.forRoute(currentRoute)
    CompositionLocalProvider(LocalSceneSpec provides sceneSpec) {
    Box(modifier = Modifier.fillMaxSize()) {
    // Each screen crossfades into its own animated 3D scene.
    Crossfade(targetState = sceneSpec, animationSpec = tween(550), label = "sceneCrossfade") { spec ->
        SceneBackground(spec)
    }
    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        bottomBar = {
            if (showBottomBar) {
                BottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { screen ->
                        if (currentRoute != screen.route) {
                            navController.navigate(screen.route) {
                                popUpTo(Screen.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                slideInHorizontally(tween(380)) { it / 3 } + fadeIn(tween(380)) + scaleIn(tween(380), initialScale = 0.92f)
            },
            exitTransition = {
                slideOutHorizontally(tween(380)) { -it / 4 } + fadeOut(tween(380)) + scaleOut(tween(380), targetScale = 1.05f)
            },
            popEnterTransition = {
                slideInHorizontally(tween(380)) { -it / 3 } + fadeIn(tween(380)) + scaleIn(tween(380), initialScale = 1.05f)
            },
            popExitTransition = {
                slideOutHorizontally(tween(380)) { it / 4 } + fadeOut(tween(380)) + scaleOut(tween(380), targetScale = 0.92f)
            }
        ) {
                composable(
                    route = Screen.Home.route,
                    enterTransition = { enterFor(Screen.Home.route) },
                    exitTransition = { exitFor(Screen.Home.route) },
                    popEnterTransition = { enterFor(Screen.Home.route) },
                    popExitTransition = { exitFor(Screen.Home.route) }
                ) {
                    HomeDashboardScreen(
                        todayActivity = todayActivity,
                        userProfile = userProfile,
                        allActivities = allActivities,
                        totalXp = totalXp,
                        levelInfo = levelInfo,
                        streakInfo = streakInfo,
                        liveSteps = liveSteps,
                        activityState = activityState,
                        sensorStatus = sensorStatus,
                        formatDistance = formatDistance,
                        onNavigateToActivity = { navController.navigate(Screen.Activity.route) },
                        onNavigateToGoals = { navController.navigate(Screen.Goals.route) },
                        onNavigateToAchievements = { navController.navigate(Screen.Achievements.route) },
                        onNavigateToMap = { navController.navigate(Screen.Map.route) },
                        onNavigateToMotionDna = { navController.navigate(Screen.MotionDna.route) },
                        onAddWater = onAddWater
                    )
                }

                composable(
                    route = Screen.Activity.route,
                    enterTransition = { enterFor(Screen.Activity.route) },
                    exitTransition = { exitFor(Screen.Activity.route) },
                    popEnterTransition = { enterFor(Screen.Activity.route) },
                    popExitTransition = { exitFor(Screen.Activity.route) }
                ) {
                    ActivityScreen(
                        liveSteps = liveSteps,
                        activityState = activityState,
                        sensorStatus = sensorStatus,
                        isTracking = isTracking,
                        isPaused = isPaused,
                        sessionSeconds = sessionSeconds,
                        sessionSteps = sessionSteps,
                        sessionDistanceMeters = sessionDistanceMeters,
                        sessionCalories = sessionCalories,
                        liveIntensity = liveIntensity,
                        userProfile = userProfile,
                        todayActivity = todayActivity,
                        completedActivities = completedActivities,
                        formatDistance = formatDistance,
                        onStartTracking = onStartTracking,
                        onStopTracking = onStopTracking,
                        onStartTrackingSession = onStartTrackingSession,
                        onPauseTrackingSession = onPauseTrackingSession,
                        onResumeTrackingSession = onResumeTrackingSession,
                        onStopTrackingSession = onStopTrackingSession,
                        onSetManualActivity = onSetManualActivity,
                        onSaveCompletedActivity = onSaveCompletedActivity,
                        onDeleteCompletedActivity = onDeleteCompletedActivity,
                        onResetSteps = onResetSteps
                    )
                }

                composable(
                    route = Screen.Map.route,
                    enterTransition = { enterFor(Screen.Map.route) },
                    exitTransition = { exitFor(Screen.Map.route) },
                    popEnterTransition = { enterFor(Screen.Map.route) },
                    popExitTransition = { exitFor(Screen.Map.route) }
                ) {
                    MapScreen(
                        userProfile = userProfile,
                        savedRoutes = savedRoutes,
                        isTracking = isTracking,
                        isPaused = isPaused,
                        sessionSeconds = sessionSeconds,
                        sessionSteps = sessionSteps,
                        formatDistance = formatDistance,
                        onStartTrackingSession = onStartTrackingSession,
                        onPauseTrackingSession = onPauseTrackingSession,
                        onResumeTrackingSession = onResumeTrackingSession,
                        onStopTrackingSession = onStopTrackingSession,
                        onDeleteSavedRoute = onDeleteSavedRoute
                    )
                }

                composable(
                    route = Screen.AiCoach.route,
                    enterTransition = { enterFor(Screen.AiCoach.route) },
                    exitTransition = { exitFor(Screen.AiCoach.route) },
                    popEnterTransition = { enterFor(Screen.AiCoach.route) },
                    popExitTransition = { exitFor(Screen.AiCoach.route) }
                ) {
                    AiCoachScreen(
                        todayActivity = todayActivity,
                        todayMeals = todayMeals,
                        userProfile = userProfile,
                        allActivities = allActivities,
                        liveSteps = liveSteps,
                        activityState = activityState,
                        achievements = achievements,
                        totalXp = totalXp,
                        levelInfo = levelInfo,
                        streakInfo = streakInfo,
                        formatDistance = formatDistance,
                        calculateBmi = calculateBmi,
                        getBmiCategory = getBmiCategory,
                        onAddWater = onAddWater,
                        onNavigateToActivity = { navController.navigate(Screen.Activity.route) }
                    )
                }

                composable(
                    route = Screen.Analytics.route,
                    enterTransition = { enterFor(Screen.Analytics.route) },
                    exitTransition = { exitFor(Screen.Analytics.route) },
                    popEnterTransition = { enterFor(Screen.Analytics.route) },
                    popExitTransition = { exitFor(Screen.Analytics.route) }
                ) {
                    AnalyticsScreen(
                        todayActivity = todayActivity,
                        allActivities = allActivities,
                        completedActivities = completedActivities,
                        savedRoutes = savedRoutes,
                        userProfile = userProfile,
                        formatDistance = formatDistance,
                        fusionDiagnostics = fusionDiagnostics,
                        liveSteps = liveSteps,
                        onNavigateToMotionDna = { navController.navigate(Screen.MotionDna.route) },
                        onDeleteCompletedActivity = onDeleteCompletedActivity
                    )
                }

                composable(
                    route = Screen.Goals.route,
                    enterTransition = { enterFor(Screen.Goals.route) },
                    exitTransition = { exitFor(Screen.Goals.route) },
                    popEnterTransition = { enterFor(Screen.Goals.route) },
                    popExitTransition = { exitFor(Screen.Goals.route) }
                ) {
                    GoalsScreen(
                        userProfile = userProfile,
                        achievements = achievements,
                        onUpdateStepGoal = onUpdateStepGoal,
                        onUpdateWaterGoal = onUpdateWaterGoal,
                        onNavigateToAchievements = { navController.navigate(Screen.Achievements.route) }
                    )
                }

                composable(
                    route = Screen.Achievements.route,
                    enterTransition = { enterFor(Screen.Achievements.route) },
                    exitTransition = { exitFor(Screen.Achievements.route) },
                    popEnterTransition = { enterFor(Screen.Achievements.route) },
                    popExitTransition = { exitFor(Screen.Achievements.route) }
                ) {
                    AchievementsScreen(
                        achievements = achievements,
                        totalXp = totalXp,
                        levelInfo = levelInfo,
                        streakInfo = streakInfo,
                        userProfile = userProfile,
                        allActivities = allActivities,
                        completedActivities = completedActivities,
                        onNavigateBack = { navController.popBackStack() },
                        onAchievementClick = onAchievementClick,
                        onLevelCardClick = onLevelCardClick
                    )
                }

                composable(
                    route = Screen.Health.route,
                    enterTransition = { enterFor(Screen.Health.route) },
                    exitTransition = { exitFor(Screen.Health.route) },
                    popEnterTransition = { enterFor(Screen.Health.route) },
                    popExitTransition = { exitFor(Screen.Health.route) }
                ) {
                    HealthScreen(
                        userProfile = userProfile,
                        todayActivity = todayActivity,
                        todayMeals = todayMeals,
                        liveSteps = liveSteps,
                        formatDistance = formatDistance,
                        calculateBmi = calculateBmi,
                        getBmiCategory = getBmiCategory,
                        calculateBmr = calculateBmr,
                        calculateDailyCaloriesNeeded = calculateDailyCaloriesNeeded,
                        onAddWater = onAddWater,
                        onAddMealLog = onAddMealLog,
                        onDeleteMealLog = onDeleteMealLog,
                        onClearMeals = onClearMeals,
                        onUpdateProfile = onUpdateProfile
                    )
                }

                composable(
                    route = Screen.Profile.route,
                    enterTransition = { enterFor(Screen.Profile.route) },
                    exitTransition = { exitFor(Screen.Profile.route) },
                    popEnterTransition = { enterFor(Screen.Profile.route) },
                    popExitTransition = { exitFor(Screen.Profile.route) }
                ) {
                    ProfileScreen(
                        userProfile = userProfile,
                        allActivities = allActivities,
                        formatHeight = formatHeight,
                        formatWeight = formatWeight,
                        onUpdateProfile = onUpdateProfile,
                        onUpdateStepGoal = onUpdateStepGoal,
                        onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                        onSignOut = onSignOut
                    )
                }

                composable(
                    route = Screen.CalorieCalculator.route,
                    enterTransition = { enterFor(Screen.CalorieCalculator.route) },
                    exitTransition = { exitFor(Screen.CalorieCalculator.route) },
                    popEnterTransition = { enterFor(Screen.CalorieCalculator.route) },
                    popExitTransition = { exitFor(Screen.CalorieCalculator.route) }
                ) {
                    CalorieCalculatorScreen(
                        userProfile = userProfile,
                        todayActivity = todayActivity,
                        onUpdateProfile = onUpdateProfile,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.MotionDna.route,
                    enterTransition = { enterFor(Screen.MotionDna.route) },
                    exitTransition = { exitFor(Screen.MotionDna.route) },
                    popEnterTransition = { enterFor(Screen.MotionDna.route) },
                    popExitTransition = { exitFor(Screen.MotionDna.route) }
                ) {
                    MotionDnaScreen(
                        todayActivity = todayActivity,
                        allActivities = allActivities,
                        completedActivities = completedActivities,
                        stepLogs = allStepLogs,
                        userProfile = userProfile,
                        streakInfo = streakInfo,
                        liveSteps = liveSteps,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.FitnessTwin.route,
                    enterTransition = { enterFor(Screen.FitnessTwin.route) },
                    exitTransition = { exitFor(Screen.FitnessTwin.route) },
                    popEnterTransition = { enterFor(Screen.FitnessTwin.route) },
                    popExitTransition = { exitFor(Screen.FitnessTwin.route) }
                ) {
                    FitnessTwinScreen(
                        todayActivity = todayActivity,
                        allActivities = allActivities,
                        completedActivities = completedActivities,
                        stepLogs = allStepLogs,
                        userProfile = userProfile,
                        streakInfo = streakInfo,
                        liveSteps = liveSteps,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.Settings.route,
                    enterTransition = { enterFor(Screen.Settings.route) },
                    exitTransition = { exitFor(Screen.Settings.route) },
                    popEnterTransition = { enterFor(Screen.Settings.route) },
                    popExitTransition = { exitFor(Screen.Settings.route) }
                ) {
                    SettingsScreen(
                        userProfile = userProfile,
                        isDarkMode = isDarkMode,
                        onToggleDarkMode = onToggleDarkMode,
                        onToggleUnitSystem = onToggleUnitSystem,
                        onToggleNotifications = onToggleNotifications,
                        onUpdateStrideLength = { newStride -> onUpdateProfile(userProfile.copy(strideLengthMeters = newStride)) },
                        onUpdateProfile = onUpdateProfile,
                        onUpdateStepGoal = onUpdateStepGoal,
                        onResetData = onResetData,
                        onSignOut = onSignOut,
                        fusionDiagnostics = fusionDiagnostics,
                        onResetSteps = onResetSteps
                    )
                }
            }
        }
}
}
}
