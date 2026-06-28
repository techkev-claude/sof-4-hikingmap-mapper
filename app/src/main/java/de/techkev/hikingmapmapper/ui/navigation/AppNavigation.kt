package de.techkev.hikingmapmapper.ui.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import de.techkev.hikingmapmapper.ui.screens.calibration.CalibrationScreen
import de.techkev.hikingmapmapper.ui.screens.camera.CameraScreen
import de.techkev.hikingmapmapper.ui.screens.export.ExportScreen
import de.techkev.hikingmapmapper.ui.screens.home.HomeScreen
import de.techkev.hikingmapmapper.ui.screens.tracking.TrackingScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "home") {

        composable("home") {
            HomeScreen(
                onNewCalibration = { navController.navigate("camera") },
                onTrackCalibration = { id -> navController.navigate("tracking/$id") },
                onEditCalibration = { id -> navController.navigate("calibration/edit/$id") },
                onExportCalibration = { id -> navController.navigate("export/$id") }
            )
        }

        composable("camera") {
            CameraScreen(
                onPhotoTaken = { uri ->
                    val encoded = Uri.encode(uri.toString())
                    navController.navigate("calibration/new/$encoded")
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "calibration/new/{photoUri}",
            arguments = listOf(navArgument("photoUri") { type = NavType.StringType })
        ) { back ->
            val raw = back.arguments?.getString("photoUri") ?: ""
            CalibrationScreen(
                photoUri = Uri.parse(Uri.decode(raw)),
                calibrationId = null,
                onSaved = {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "calibration/edit/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { back ->
            val id = back.arguments?.getLong("id") ?: return@composable
            CalibrationScreen(
                photoUri = null,
                calibrationId = id,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "tracking/{calibrationId}",
            arguments = listOf(navArgument("calibrationId") { type = NavType.LongType })
        ) { back ->
            val id = back.arguments?.getLong("calibrationId") ?: return@composable
            TrackingScreen(
                calibrationId = id,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = "export/{calibrationId}",
            arguments = listOf(navArgument("calibrationId") { type = NavType.LongType })
        ) { back ->
            val id = back.arguments?.getLong("calibrationId") ?: return@composable
            ExportScreen(
                calibrationId = id,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
