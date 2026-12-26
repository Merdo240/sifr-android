package com.sifr.app.presentation.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sifr.app.presentation.screens.add_record.AddRecordScreen
import com.sifr.app.presentation.screens.backup.BackupScreen
import com.sifr.app.presentation.screens.dashboard.DashboardScreen
import com.sifr.app.presentation.screens.edit_record.EditRecordScreen
import com.sifr.app.presentation.screens.pairing.PairingScreen
import com.sifr.app.presentation.screens.settings.SettingsScreen
import com.sifr.app.presentation.screens.splash.SplashScreen
import com.sifr.app.presentation.screens.synchronization.SyncScreen

@Composable
fun SifrNavHost() {
    val navController = rememberNavController()
    val transitionDuration = 260

    NavHost(
        navController = navController,
        startDestination = SifrRoute.Splash.route,
        enterTransition = {
            fadeIn(animationSpec = tween(transitionDuration)) +
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(transitionDuration)
                )
        },
        exitTransition = {
            fadeOut(animationSpec = tween(transitionDuration))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(transitionDuration))
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(transitionDuration)) +
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(transitionDuration)
                )
        }
    ) {
        composable(
            route = SifrRoute.Splash.route,
            enterTransition = { fadeIn(tween(200)) },
            exitTransition = { fadeOut(tween(300)) }
        ) {
            SplashScreen(
                onNavigateToDashboard = {
                    navController.navigate(SifrRoute.Dashboard.route) {
                        popUpTo(SifrRoute.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(SifrRoute.Dashboard.route) {
            DashboardScreen(
                onAddRecordClick = { navController.navigate(SifrRoute.AddRecord.route) },
                onEditRecordClick = { id ->
                    navController.navigate(SifrRoute.EditRecord.createRoute(id))
                },
                onPairingClick = { navController.navigate(SifrRoute.Pairing.route) },
                onSyncClick = { navController.navigate(SifrRoute.Synchronization.route) },
                onBackupClick = { navController.navigate(SifrRoute.Backup.route) },
                onSettingsClick = { navController.navigate(SifrRoute.Settings.route) }
            )
        }

        composable(SifrRoute.AddRecord.route) {
            AddRecordScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = SifrRoute.EditRecord.route,
            arguments = listOf(navArgument("recordId") { type = NavType.StringType })
        ) {
            EditRecordScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(SifrRoute.Pairing.route) {
            PairingScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToSync = { navController.navigate(SifrRoute.Synchronization.route) }
            )
        }

        composable(SifrRoute.Synchronization.route) {
            SyncScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToPairing = { navController.navigate(SifrRoute.Pairing.route) }
            )
        }

        composable(SifrRoute.Backup.route) {
            BackupScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(SifrRoute.Settings.route) {
            SettingsScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateToPairing = { navController.navigate(SifrRoute.Pairing.route) },
                onNavigateToBackup = { navController.navigate(SifrRoute.Backup.route) }
            )
        }
    }
}
