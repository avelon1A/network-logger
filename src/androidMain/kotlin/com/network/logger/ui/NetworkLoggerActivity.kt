package com.network.logger.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import com.network.logger.storage.LogRepositoryProvider
import com.network.logger.ui.rememberNetworkLoggerViewModel
import com.network.logger.ui.screens.LogListScreen
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.network.logger.ui.screens.LogDetailScreen
import com.network.logger.ui.screens.MetricsScreen
import androidx.navigation.NavType
import androidx.navigation.navArgument

/**
 * Standalone Activity for the Network Logger — Chucker-style.
 * Launched via Intent so it is completely separate from the main app nav graph.
 */
class NetworkLoggerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                val navController = rememberNavController()
                val repository = LogRepositoryProvider.instance
                val viewModel = rememberNetworkLoggerViewModel(repository)

                NavHost(navController = navController, startDestination = "list") {
                    composable("list") {
                        LogListScreen(
                            viewModel = viewModel,
                            onNavigateBack = { finish() },
                            onLogClick = { logId ->
                                navController.navigate("detail/$logId")
                            },
                            onNavigateToMetrics = {
                                navController.navigate("metrics")
                            },
                            onShareLogs = {
                                // TODO: share
                            }
                        )
                    }
                    composable(
                        route = "detail/{logId}",
                        arguments = listOf(navArgument("logId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val logId = backStackEntry.arguments?.getString("logId") ?: return@composable
                        LogDetailScreen(
                            logId = logId,
                            repository = repository,
                            onNavigateBack = { navController.popBackStack() },
                            onDelete = { navController.popBackStack() },
                            onShare = { /* TODO */ }
                        )
                    }
                    composable("metrics") {
                        MetricsScreen(
                            viewModel = viewModel,
                            onNavigateBack = { navController.navigateUp() }
                        )
                    }
                }
            }
        }
    }
}
